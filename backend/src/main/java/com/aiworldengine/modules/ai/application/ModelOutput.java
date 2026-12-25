package com.aiworldengine.modules.ai.application;

import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;

/** Reads model answers strictly. Anything unexpected becomes AI_UNAVAILABLE, so the caller can retry or fall back. */
public final class ModelOutput {
    private ModelOutput() {
    }

    public static JsonNode object(JsonSupport json, String response) {
        try {
            JsonNode result = json.mapper().reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(response);
            if (result != null && result.isObject()) {
                return result;
            }
        } catch (JsonProcessingException | IllegalArgumentException ex) {
            // Reported below in the same way as any other unusable answer.
        }
        throw invalid();
    }

    public static String text(JsonNode parent, String field, int maxLength) {
        JsonNode node = parent.path(field);
        String value = node.isTextual() ? node.textValue().strip() : "";
        if (value.isEmpty() || value.length() > maxLength) {
            throw invalid();
        }
        return value;
    }

    public static BusinessException invalid() {
        return new BusinessException("AI_UNAVAILABLE", "模型返回的结果无效，请重试");
    }
}
