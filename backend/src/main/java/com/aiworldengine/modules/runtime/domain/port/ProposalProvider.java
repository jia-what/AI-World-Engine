package com.aiworldengine.modules.runtime.domain.port;

import com.aiworldengine.modules.runtime.domain.DialogueLevel;
import com.aiworldengine.modules.runtime.domain.model.Proposal;

public interface ProposalProvider {
    public Proposal propose(ProposalContext var1);

    public record ProposalContext(Long instanceId, String scenarioRulesJson, String currentStateJson, String recentEventsJson, String inputText,
                                  DialogueLevel level) {
    }
}

