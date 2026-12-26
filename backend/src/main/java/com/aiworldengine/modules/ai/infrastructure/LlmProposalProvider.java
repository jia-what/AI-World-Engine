package com.aiworldengine.modules.ai.infrastructure;

import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.modules.runtime.domain.port.ProposalProvider;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@ConditionalOnProperty(name={"app.ai.provider"}, havingValue="llm")
public class LlmProposalProvider
implements ProposalProvider {
    private static final Logger log = LoggerFactory.getLogger(LlmProposalProvider.class);
    private final AiProperties aiProperties;
    private final RestClient aiRestClient;
    private final JsonSupport jsonSupport;

    public LlmProposalProvider(AiProperties aiProperties, @Qualifier(value="aiRestClient") RestClient aiRestClient, JsonSupport jsonSupport) {
        this.aiProperties = aiProperties;
        this.aiRestClient = aiRestClient;
        this.jsonSupport = jsonSupport;
    }

    @Override
    public Proposal propose(ProposalProvider.ProposalContext context) {
        if (this.aiProperties.getApiKey() == null || this.aiProperties.getApiKey().isBlank()) {
            throw new BusinessException("AI_UNAVAILABLE", "\u672a\u914d\u7f6e AI API Key\uff08AI_API_KEY / app.ai.api-key\uff09");
        }
        ArrayNode messages = this.jsonSupport.objectNode().putArray("messages");
        messages.addObject().put("role", "system").put("content", this.buildSystemPrompt(context.level()));
        messages.addObject().put("role", "user").put("content", this.buildUserPrompt(context));
        long started = System.currentTimeMillis();
        String content = this.complete(messages);
        Proposal proposal = this.parseProposal(content);
        boolean timeLeft = System.currentTimeMillis() - started < this.aiProperties.getTimeoutMs() / 2;
        return context.level().tooHard(proposal.presentationText()) && timeLeft
                ? this.simpler(proposal, content, messages, context) : proposal;
    }

    /** A prompt alone does not keep a model at a level, so a reply that is too long gets one second chance. */
    private Proposal simpler(Proposal first, String content, ArrayNode messages, ProposalProvider.ProposalContext context) {
        DialogueLevel level = context.level();
        messages.addObject().put("role", "assistant").put("content", content);
        messages.addObject().put("role", "user").put("content", "Your presentationText is too hard for CEFR level " + level
                + ". " + level.limits() + " Say the same in simpler and shorter sentences. Return the same JSON object with"
                + " only presentationText changed.");
        int before = level.excess(first.presentationText());
        try {
            String text = this.parseProposal(this.complete(messages)).presentationText();
            int after = level.excess(text);
            log.info("Reply shortened instanceId={} level={} wordsOver={} -> {}", context.instanceId(), level, before, after);
            // Only the wording is taken over: what the learner achieved was decided by the first answer.
            return after < before ? new Proposal(text, first.candidateEffectsJson(), first.lightweightHintsJson()) : first;
        } catch (BusinessException ex) {
            log.warn("Reply stays too hard instanceId={} level={} wordsOver={}", context.instanceId(), level, before);
            return first;
        }
    }

    private String complete(ArrayNode messages) {
        String content;
        ObjectNode body = this.jsonSupport.objectNode();
        body.put("model", this.aiProperties.getModel());
        body.put("temperature", this.aiProperties.getTemperature());
        body.set("messages", messages);
        body.putObject("response_format").put("type", "json_object");
        String baseUrl = LlmProposalProvider.trimTrailingSlash(this.aiProperties.getBaseUrl());
        try {
            JsonNode response = (JsonNode)((RestClient.RequestBodySpec)((RestClient.RequestBodySpec)this.aiRestClient.post().uri(baseUrl + "/chat/completions", new Object[0])).contentType(MediaType.APPLICATION_JSON).header("Authorization", new String[]{"Bearer " + this.aiProperties.getApiKey()})).body((Object)body).retrieve().body(JsonNode.class);
            if (response == null) {
                throw new BusinessException("AI_UNAVAILABLE", "\u6a21\u578b\u8fd4\u56de\u4e3a\u7a7a");
            }
            content = response.path("choices").path(0).path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                throw new BusinessException("AI_UNAVAILABLE", "\u6a21\u578b\u672a\u8fd4\u56de\u5185\u5bb9");
            }
        }
        catch (BusinessException ex) {
            throw ex;
        }
        catch (RestClientResponseException ex) {
            log.warn("LLM HTTP error status={} body={}", (Object)ex.getStatusCode().value(), (Object)LlmProposalProvider.safeSnippet(ex.getResponseBodyAsString()));
            throw new BusinessException("AI_UNAVAILABLE", "\u6a21\u578b\u670d\u52a1\u8c03\u7528\u5931\u8d25\uff08HTTP " + ex.getStatusCode().value() + "\uff09");
        }
        catch (RestClientException ex) {
            log.warn("LLM call failed: {}", (Object)ex.getMessage());
            throw new BusinessException("AI_UNAVAILABLE", "\u6a21\u578b\u670d\u52a1\u6682\u65f6\u4e0d\u53ef\u7528\uff0c\u8bf7\u91cd\u8bd5");
        }
        return content;
    }

    private Proposal parseProposal(String rawContent) {
        JsonNode root;
        String json = LlmProposalProvider.extractJson(rawContent);
        try {
            root = this.jsonSupport.readTree(json);
        }
        catch (IllegalArgumentException ex) {
            throw new BusinessException("PROPOSAL_REJECTED", "\u6a21\u578b\u8f93\u51fa\u4e0d\u662f\u5408\u6cd5 JSON");
        }
        String presentation = root.path("presentationText").isTextual()
                ? root.path("presentationText").asText() : null;
        JsonNode effectsNode = root.get("candidateEffects");
        if (effectsNode == null || effectsNode.isNull()) {
            effectsNode = root.get("candidate_effects");
        }
        if (presentation == null || presentation.isBlank() || effectsNode == null || !effectsNode.isObject()) {
            throw new BusinessException("PROPOSAL_REJECTED", "\u6a21\u578b\u8f93\u51fa\u7f3a\u5c11 presentationText \u6216 candidateEffects");
        }
        String hintsJson = "[]";
        if (root.has("lightweightHints")) {
            hintsJson = this.jsonSupport.write(root.get("lightweightHints"));
        }
        return new Proposal(presentation.trim(), this.jsonSupport.write(effectsNode), hintsJson);
    }

    static String extractJson(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNl = trimmed.indexOf(10);
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl && (trimmed = trimmed.substring(firstNl + 1, lastFence).trim()).startsWith("json")) {
                trimmed = trimmed.substring(4).trim();
            }
        }
        int start = trimmed.indexOf(123);
        int end = trimmed.lastIndexOf(125);
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private String buildSystemPrompt(DialogueLevel level) {
        return "You are the AI role inside an English learning role-play scenario.\nFollow the scenario rules strictly and never leave your role.\n"
                + "The field boundary, when present, says what you may talk about. When the learner leaves it, react in one short sentence in your role and lead back to the situation.\n"
                + "The field surprise, when present, is the one incident of this conversation and replaces any other complication. Bring it up once, after the first task is done, unless recentEvents show that it already happened.\n"
                + level.rules() + "You MUST output a single JSON object only (no markdown, no commentary) with this shape:\n{\n  \"presentationText\": \"string - your in-character reply\",\n  \"candidateEffects\": {\n    \"taskProgress\": { \"existingKey\": true },\n    \"facts\": { \"existingFactKey\": \"value\" },\n    \"completionStatus\": \"in_progress | ready_to_complete\"\n  },\n  \"lightweightHints\": [\n    { \"original\": \"learner phrase\", \"suggestion\": \"more natural alternative\" }\n  ]\n}\nRules for candidateEffects:\n- taskProgress keys MUST already exist in current state; only set keys you intentionally advance; values must be boolean.\n- Set completionStatus to ready_to_complete when the communication goal is essentially achieved.\n- Never set completionStatus to completed; the learner completes the instance.\n- Do not invent taskProgress keys or revert true flags to false.\n- facts keys MUST exist in current state. Preserve their types; null slots accept non-empty strings only. Never change location or clear an existing fact. Text facts must be at most 256 characters.\n- Only taskProgress, facts and completionStatus are allowed in candidateEffects.\n- lightweightHints must be an array of objects containing only original and suggestion, both non-empty strings; use [] when there is no useful hint.\n";
    }

    private String buildUserPrompt(ProposalProvider.ProposalContext context) {
        return "scenarioRulesJson:\n%s\n\ncurrentStateJson:\n%s\n\nrecentEventsJson:\n%s\n\nlearnerInput:\n%s\n\nSpeak at CEFR level %s. %s\n".formatted(this.rulesForModel(context.scenarioRulesJson()), LlmProposalProvider.nullToEmpty(context.currentStateJson()), LlmProposalProvider.nullToEmpty(context.recentEventsJson()), LlmProposalProvider.nullToEmpty(context.inputText()),
                context.level(), context.level().limits());
    }

    /** Demo keywords drive the offline provider only. A real model should judge the meaning instead. */
    private String rulesForModel(String rulesJson) {
        if (rulesJson == null || !rulesJson.contains("demoKeywords")) {
            return LlmProposalProvider.nullToEmpty(rulesJson);
        }
        JsonNode rules = this.jsonSupport.readTree(rulesJson);
        if (rules instanceof ObjectNode object) {
            object.remove("demoKeywords");
        }
        return this.jsonSupport.write(rules);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String trimTrailingSlash(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "https://api.openai.com/v1";
        }
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    private static String safeSnippet(String body) {
        if (body == null) {
            return "";
        }
        return body.length() > 200 ? body.substring(0, 200) : body;
    }
}

