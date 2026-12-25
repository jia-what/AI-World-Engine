package com.aiworldengine.modules.instance.api;

import com.aiworldengine.modules.instance.application.InstanceApplicationService;
import com.aiworldengine.modules.instance.domain.LearningStatistics;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value={"/api/v1/instances"})
public class InstanceController {
    private final InstanceApplicationService instanceApplicationService;

    public InstanceController(InstanceApplicationService instanceApplicationService) {
        this.instanceApplicationService = instanceApplicationService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody CreateInstanceRequest body, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.create(body.scenarioId()), this.requestId(request));
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") String page, HttpServletRequest request) {
        int pageNumber;
        try {
            pageNumber = Integer.parseInt(page);
        } catch (NumberFormatException ex) {
            throw new BusinessException("VALIDATION_ERROR", "页码必须为正整数");
        }
        return ApiResponse.ok(this.instanceApplicationService.list(status, pageNumber), this.requestId(request));
    }

    @GetMapping("/stats")
    public ApiResponse<LearningStatistics> statistics(HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.statistics(), this.requestId(request));
    }

    @GetMapping(value={"/{instanceId}"})
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.getDetail(instanceId), this.requestId(request));
    }

    @PostMapping(value={"/{instanceId}/pause"})
    public ApiResponse<Map<String, Object>> pause(@PathVariable Long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.pause(instanceId), this.requestId(request));
    }

    @PostMapping(value={"/{instanceId}/resume"})
    public ApiResponse<Map<String, Object>> resume(@PathVariable Long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.resume(instanceId), this.requestId(request));
    }

    @PostMapping("/{instanceId}/abandon")
    public ApiResponse<Map<String, Object>> abandon(@PathVariable Long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.abandon(instanceId), this.requestId(request));
    }

    @PostMapping(value={"/{instanceId}/complete"})
    public ApiResponse<Map<String, Object>> complete(@PathVariable Long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.complete(instanceId), this.requestId(request));
    }

    @GetMapping(value={"/{instanceId}/events"})
    public ApiResponse<Map<String, Object>> events(@PathVariable Long instanceId, @RequestParam(required=false) Integer limit,
            @RequestParam(required=false) Integer beforeSequenceNo, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.listEvents(instanceId, limit, beforeSequenceNo), this.requestId(request));
    }

    @GetMapping(value={"/{instanceId}/feedback"})
    public ApiResponse<Map<String, Object>> feedback(@PathVariable Long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.getFeedback(instanceId), this.requestId(request));
    }

    @PostMapping("/{instanceId}/feedback/retry")
    public ApiResponse<Map<String, Object>> retryFeedback(@PathVariable Long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.retryFeedback(instanceId), this.requestId(request));
    }

    private String requestId(HttpServletRequest request) {
        Object value = request.getAttribute("requestId");
        return value == null ? null : value.toString();
    }

    public record CreateInstanceRequest(@NotNull(message="scenarioId \u4e0d\u80fd\u4e3a\u7a7a") @NotNull(message="scenarioId \u4e0d\u80fd\u4e3a\u7a7a") Long scenarioId) {
    }
}

