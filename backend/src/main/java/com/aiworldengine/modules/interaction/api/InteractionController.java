package com.aiworldengine.modules.interaction.api;

import com.aiworldengine.modules.interaction.application.InteractionApplicationService;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value={"/api/v1/instances/{instanceId}/turns"})
public class InteractionController {
    private final InteractionApplicationService interactionApplicationService;

    public InteractionController(InteractionApplicationService interactionApplicationService) {
        this.interactionApplicationService = interactionApplicationService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> submitTurn(@PathVariable Long instanceId, @Valid @RequestBody SubmitTurnRequest request, HttpServletRequest httpRequest) {
        Map<String, Object> data = this.interactionApplicationService.submitTurn(instanceId, request.clientTurnKey(), request.inputText());
        return ApiResponse.ok(data, this.requestId(httpRequest));
    }

    private String requestId(HttpServletRequest request) {
        Object value = request.getAttribute("requestId");
        return value == null ? null : value.toString();
    }

    public record SubmitTurnRequest(@NotBlank(message="clientTurnKey \u4e0d\u80fd\u4e3a\u7a7a") @NotBlank(message="clientTurnKey \u4e0d\u80fd\u4e3a\u7a7a") String clientTurnKey, @NotBlank(message="inputText \u4e0d\u80fd\u4e3a\u7a7a") @Size(max=1000, message="\u8f93\u5165\u8fc7\u957f") @NotBlank(message="inputText \u4e0d\u80fd\u4e3a\u7a7a") @Size(max=1000, message="\u8f93\u5165\u8fc7\u957f") String inputText) {
    }
}

