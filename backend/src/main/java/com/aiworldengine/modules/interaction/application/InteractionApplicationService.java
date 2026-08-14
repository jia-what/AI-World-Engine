package com.aiworldengine.modules.interaction.application;

import com.aiworldengine.modules.runtime.domain.WorldRuntime;
import com.aiworldengine.modules.runtime.domain.model.TurnCommand;
import com.aiworldengine.modules.runtime.domain.model.TurnResult;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.SecurityUtils;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class InteractionApplicationService {
    private final WorldRuntime worldRuntime;
    private final JsonSupport jsonSupport;

    public InteractionApplicationService(WorldRuntime worldRuntime, JsonSupport jsonSupport) {
        this.worldRuntime = worldRuntime;
        this.jsonSupport = jsonSupport;
    }

    public Map<String, Object> submitTurn(Long instanceId, String clientTurnKey, String inputText) {
        Long userId = SecurityUtils.currentUser().getUserId();
        TurnResult result = this.worldRuntime.handleTurn(new TurnCommand(instanceId, userId, clientTurnKey, inputText));
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("turnId", result.turnId());
        data.put("status", result.status());
        data.put("stateVersion", result.stateVersion());
        data.put("presentationText", result.presentationText());
        data.put("taskProgress", this.jsonSupport.toMap(result.taskProgressJson()));
        data.put("facts", this.jsonSupport.toMap(result.factsJson()));
        data.put("completionStatus", result.completionStatus());
        data.put("extraTurnsRemaining", result.extraTurnsRemaining());
        data.put("canContinue", result.canContinue());
        data.put("lightweightHints", this.jsonSupport.toList(result.lightweightHintsJson() == null ? "[]" : result.lightweightHintsJson()));
        return data;
    }
}

