package com.aiworldengine.modules.ai.infrastructure;

import com.aiworldengine.modules.ai.application.TokenCount;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class OpenAiCompatibleChatClient {
    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleChatClient.class);
    private final AiProperties aiProperties;
    private final RestClient aiRestClient;
    private final RestClient aiLongRestClient;
    private final JsonSupport jsonSupport;

    public OpenAiCompatibleChatClient(
            AiProperties aiProperties,
            @Qualifier("aiRestClient") RestClient aiRestClient,
            @Qualifier("aiLongRestClient") RestClient aiLongRestClient,
            JsonSupport jsonSupport
    ) {
        this.aiProperties = aiProperties;
        this.aiRestClient = aiRestClient;
        this.aiLongRestClient = aiLongRestClient;
        this.jsonSupport = jsonSupport;
    }

    public String completeJson(String systemPrompt, String userPrompt) {
        return this.complete(this.aiRestClient, systemPrompt, userPrompt);
    }

    /** For answers of a page or more, which may take longer than a conversation turn is allowed to. */
    public String completeLongJson(String systemPrompt, String userPrompt) {
        return this.complete(this.aiLongRestClient, systemPrompt, userPrompt);
    }

    private String complete(RestClient client, String systemPrompt, String userPrompt) {
        ArrayNode messages = this.jsonSupport.objectNode().putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);
        return this.complete(client, messages, Math.min(this.aiProperties.getTemperature(), 0.4));
    }

    /** One turn of a conversation, with everything that was said before it. */
    String completeJson(ArrayNode messages) {
        return this.complete(this.aiRestClient, messages, this.aiProperties.getTemperature());
    }

    private String complete(RestClient client, ArrayNode messages, double temperature) {
        if (this.aiProperties.getApiKey() == null || this.aiProperties.getApiKey().isBlank()) {
            throw new BusinessException("AI_UNAVAILABLE", "未配置 AI API Key（AI_API_KEY / app.ai.api-key）");
        }
        ObjectNode body = this.jsonSupport.objectNode();
        body.put("model", this.aiProperties.getModel());
        body.put("temperature", temperature);
        body.set("messages", messages);
        body.putObject("response_format").put("type", "json_object");
        String baseUrl = trimTrailingSlash(this.aiProperties.getBaseUrl());
        try {
            JsonNode response = client.post()
                    .uri(baseUrl + "/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + this.aiProperties.getApiKey())
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                throw new BusinessException("AI_UNAVAILABLE", "模型返回为空");
            }
            JsonNode usage = response.path("usage");
            if (usage.isObject()) {
                TokenCount.add(usage.path("prompt_tokens").asInt(), usage.path("completion_tokens").asInt());
            }
            String content = response.path("choices").path(0).path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                throw new BusinessException("AI_UNAVAILABLE", "模型未返回内容");
            }
            return content;
        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            log.warn("LLM HTTP error status={} body={}", ex.getStatusCode().value(), safeSnippet(ex.getResponseBodyAsString()));
            throw new BusinessException("AI_UNAVAILABLE", "模型服务调用失败（HTTP " + ex.getStatusCode().value() + "）");
        } catch (RestClientException ex) {
            log.warn("LLM call failed: {}", ex.getMessage());
            throw new BusinessException("AI_UNAVAILABLE", "模型服务暂时不可用，请重试");
        }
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
