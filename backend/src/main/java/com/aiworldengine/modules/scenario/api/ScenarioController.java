package com.aiworldengine.modules.scenario.api;

import com.aiworldengine.modules.scenario.application.ScenarioApplicationService;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value={"/api/v1/scenarios"})
public class ScenarioController {
    private final ScenarioApplicationService scenarioApplicationService;

    public ScenarioController(ScenarioApplicationService scenarioApplicationService) {
        this.scenarioApplicationService = scenarioApplicationService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(HttpServletRequest request) {
        return ApiResponse.ok(this.scenarioApplicationService.listPublished(), this.requestId(request));
    }

    @GetMapping(value={"/{scenarioId}"})
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long scenarioId, HttpServletRequest request) {
        return ApiResponse.ok(this.scenarioApplicationService.getPublishedDetail(scenarioId), this.requestId(request));
    }

    private String requestId(HttpServletRequest request) {
        Object value = request.getAttribute("requestId");
        return value == null ? null : value.toString();
    }
}

