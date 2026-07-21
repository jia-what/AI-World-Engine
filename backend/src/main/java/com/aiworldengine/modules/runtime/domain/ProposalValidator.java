package com.aiworldengine.modules.runtime.domain;

import com.aiworldengine.modules.runtime.domain.model.Proposal;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

@Component
public class ProposalValidator {
    private final JsonSupport jsonSupport;

    public ProposalValidator(JsonSupport jsonSupport) {
        this.jsonSupport = jsonSupport;
    }

    public ValidatedEffects validate(Proposal proposal, String currentTaskProgressJson, String currentFactsJson) {
        JsonNode effects;
        if (proposal == null || proposal.presentationText() == null || proposal.presentationText().isBlank()) {
            throw new BusinessException("PROPOSAL_REJECTED", "\u63d0\u6848\u7f3a\u5c11\u5c55\u793a\u6587\u672c");
        }
        if (proposal.candidateEffectsJson() == null || proposal.candidateEffectsJson().isBlank()) {
            throw new BusinessException("PROPOSAL_REJECTED", "\u63d0\u6848\u7f3a\u5c11\u5019\u9009\u6548\u679c");
        }
        try {
            effects = this.jsonSupport.readTree(proposal.candidateEffectsJson());
        }
        catch (IllegalArgumentException ex) {
            throw new BusinessException("PROPOSAL_REJECTED", "\u5019\u9009\u6548\u679c\u4e0d\u662f\u5408\u6cd5 JSON");
        }
        if (!effects.isObject()) {
            throw new BusinessException("PROPOSAL_REJECTED", "\u5019\u9009\u6548\u679c\u5fc5\u987b\u662f\u5bf9\u8c61");
        }
        ObjectNode taskProgress = (ObjectNode)this.jsonSupport.readTree(currentTaskProgressJson);
        ObjectNode facts = (ObjectNode)this.jsonSupport.readTree(currentFactsJson);
        String completionStatus = "in_progress";
        if (effects.has("taskProgress") && effects.get("taskProgress").isObject()) {
            effects.get("taskProgress").fields().forEachRemaining(entry -> {
                if (!taskProgress.has((String)entry.getKey())) {
                    throw new BusinessException("PROPOSAL_REJECTED", "\u975e\u6cd5\u4efb\u52a1\u8fdb\u5ea6\u5b57\u6bb5: " + (String)entry.getKey());
                }
                if (!((JsonNode)entry.getValue()).isBoolean() && !((JsonNode)entry.getValue()).isIntegralNumber()) {
                    throw new BusinessException("PROPOSAL_REJECTED", "\u4efb\u52a1\u8fdb\u5ea6\u503c\u5fc5\u987b\u662f\u5e03\u5c14\u7c7b\u578b: " + (String)entry.getKey());
                }
                boolean flag = ((JsonNode)entry.getValue()).isBoolean() ? ((JsonNode)entry.getValue()).asBoolean() : ((JsonNode)entry.getValue()).asInt() != 0;
                taskProgress.put((String)entry.getKey(), flag);
            });
        }
        if (effects.has("facts") && effects.get("facts").isObject()) {
            effects.get("facts").fields().forEachRemaining(entry -> facts.set((String)entry.getKey(), (JsonNode)entry.getValue()));
        }
        if (effects.hasNonNull("completionStatus") && !(completionStatus = effects.get("completionStatus").asText()).equals("in_progress") && !completionStatus.equals("ready_to_complete") && !completionStatus.equals("completed")) {
            throw new BusinessException("PROPOSAL_REJECTED", "\u975e\u6cd5\u5b8c\u6210\u72b6\u6001");
        }
        ObjectNode accepted = this.jsonSupport.objectNode();
        accepted.set("taskProgress", (JsonNode)taskProgress);
        accepted.set("facts", (JsonNode)facts);
        accepted.put("completionStatus", completionStatus);
        return new ValidatedEffects(proposal.presentationText().trim(), this.jsonSupport.write(taskProgress), this.jsonSupport.write(facts), completionStatus, this.jsonSupport.write(accepted), proposal.lightweightHintsJson());
    }

    public record ValidatedEffects(String presentationText, String taskProgressJson, String factsJson, String completionStatus, String acceptedEffectsJson, String lightweightHintsJson) {
    }
}

