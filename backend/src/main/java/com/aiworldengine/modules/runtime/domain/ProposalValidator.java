package com.aiworldengine.modules.runtime.domain;

import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

@Component
public class ProposalValidator {
    public static final int DEFAULT_MAX_EXTRA_TURNS = 2;

    private final JsonSupport jsonSupport;

    public ProposalValidator(JsonSupport jsonSupport) {
        this.jsonSupport = jsonSupport;
    }

    public ValidatedEffects validate(
            Proposal proposal,
            String currentTaskProgressJson,
            String currentFactsJson,
            String completionRulesJson
    ) {
        JsonNode effects;
        if (proposal == null || proposal.presentationText() == null || proposal.presentationText().isBlank()) {
            throw new BusinessException("PROPOSAL_REJECTED", "提案缺少展示文本");
        }
        if (proposal.candidateEffectsJson() == null || proposal.candidateEffectsJson().isBlank()) {
            throw new BusinessException("PROPOSAL_REJECTED", "提案缺少候选效果");
        }
        try {
            effects = this.jsonSupport.readTree(proposal.candidateEffectsJson());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("PROPOSAL_REJECTED", "候选效果不是合法 JSON");
        }
        if (!effects.isObject()) {
            throw new BusinessException("PROPOSAL_REJECTED", "候选效果必须是对象");
        }
        ObjectNode taskProgress = (ObjectNode) this.jsonSupport.readTree(currentTaskProgressJson);
        ObjectNode facts = (ObjectNode) this.jsonSupport.readTree(currentFactsJson);
        if (effects.has("taskProgress") && effects.get("taskProgress").isObject()) {
            effects.get("taskProgress").fields().forEachRemaining(entry -> {
                if (!taskProgress.has(entry.getKey())) {
                    throw new BusinessException("PROPOSAL_REJECTED", "非法任务进度字段: " + entry.getKey());
                }
                JsonNode value = entry.getValue();
                if (!value.isBoolean() && !value.isIntegralNumber()) {
                    throw new BusinessException("PROPOSAL_REJECTED", "任务进度值必须是布尔类型: " + entry.getKey());
                }
                boolean flag = value.isBoolean() ? value.asBoolean() : value.asInt() != 0;
                taskProgress.put(entry.getKey(), flag);
            });
        }
        if (effects.has("facts") && effects.get("facts").isObject()) {
            effects.get("facts").fields().forEachRemaining(entry -> facts.set(entry.getKey(), entry.getValue()));
        }
        String proposedStatus = effects.hasNonNull("completionStatus")
                ? effects.get("completionStatus").asText()
                : "in_progress";
        String completionStatus = resolveCompletionStatus(proposedStatus, taskProgress, completionRulesJson);
        ObjectNode accepted = this.jsonSupport.objectNode();
        accepted.set("taskProgress", taskProgress);
        accepted.set("facts", facts);
        accepted.put("completionStatus", completionStatus);
        return new ValidatedEffects(
                proposal.presentationText().trim(),
                this.jsonSupport.write(taskProgress),
                this.jsonSupport.write(facts),
                completionStatus,
                this.jsonSupport.write(accepted),
                proposal.lightweightHintsJson()
        );
    }

    /**
     * Runtime owns completion: requiredFlags in the scenario version decide ready_to_complete.
     * AI may propose a status; it cannot complete the instance, and cannot skip the rule check.
     */
    public String resolveCompletionStatus(String proposed, ObjectNode taskProgress, String completionRulesJson) {
        String status = proposed == null || proposed.isBlank() ? "in_progress" : proposed.trim();
        if ("completed".equals(status)) {
            status = "ready_to_complete";
        }
        if (!"in_progress".equals(status) && !"ready_to_complete".equals(status)) {
            throw new BusinessException("PROPOSAL_REJECTED", "非法完成状态");
        }
        if (requiredFlagsSatisfied(taskProgress, completionRulesJson)) {
            return "ready_to_complete";
        }
        return "in_progress";
    }

    public boolean requiredFlagsSatisfied(String taskProgressJson, String completionRulesJson) {
        JsonNode progress = this.jsonSupport.readTree(taskProgressJson);
        if (!progress.isObject()) {
            return false;
        }
        return requiredFlagsSatisfied((ObjectNode) progress, completionRulesJson);
    }

    public boolean requiredFlagsSatisfied(ObjectNode taskProgress, String completionRulesJson) {
        JsonNode rules = this.jsonSupport.readTree(completionRulesJson);
        JsonNode flags = rules.path("requiredFlags");
        if (!flags.isArray() || flags.isEmpty()) {
            return false;
        }
        for (JsonNode flag : flags) {
            String key = flag.asText();
            if (key == null || key.isBlank() || !taskProgress.path(key).asBoolean(false)) {
                return false;
            }
        }
        return true;
    }

    public int maxExtraTurns(String completionRulesJson) {
        JsonNode value = this.jsonSupport.readTree(completionRulesJson).path("maxExtraTurns");
        if (value.isIntegralNumber()) {
            return Math.max(0, value.asInt());
        }
        return DEFAULT_MAX_EXTRA_TURNS;
    }

    public int extraTurnsUsed(Iterable<String> acceptedEffectsJsonList, String completionRulesJson) {
        int readyTurns = 0;
        if (acceptedEffectsJsonList != null) {
            for (String json : acceptedEffectsJsonList) {
                if (acceptedEffectsIndicateReady(json, completionRulesJson)) {
                    readyTurns++;
                }
            }
        }
        return Math.max(0, readyTurns - 1);
    }

    public EpilogueLimit evaluateEpilogue(
            boolean goalReached,
            Iterable<String> acceptedEffectsJsonList,
            String completionRulesJson
    ) {
        int max = maxExtraTurns(completionRulesJson);
        if (!goalReached) {
            return new EpilogueLimit(max, 0, max, false, true);
        }
        int used = extraTurnsUsed(acceptedEffectsJsonList, completionRulesJson);
        int remaining = Math.max(0, max - used);
        return new EpilogueLimit(max, used, remaining, true, used < max);
    }

    public boolean acceptedEffectsIndicateReady(String acceptedEffectsJson, String completionRulesJson) {
        JsonNode accepted = this.jsonSupport.readTree(acceptedEffectsJson);
        if (!accepted.isObject() || accepted.isEmpty()) {
            return false;
        }
        JsonNode progress = accepted.get("taskProgress");
        if (progress != null && progress.isObject()) {
            return requiredFlagsSatisfied((ObjectNode) progress, completionRulesJson);
        }
        String status = accepted.path("completionStatus").asText("");
        return "ready_to_complete".equals(status) || "completed".equals(status);
    }

    public record EpilogueLimit(
            int maxExtraTurns,
            int extraTurnsUsed,
            int extraTurnsRemaining,
            boolean goalReached,
            boolean canContinue
    ) {
    }

    public record ValidatedEffects(
            String presentationText,
            String taskProgressJson,
            String factsJson,
            String completionStatus,
            String acceptedEffectsJson,
            String lightweightHintsJson
    ) {
    }
}
