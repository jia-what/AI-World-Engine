package com.aiworldengine.modules.instance.api;

import com.aiworldengine.modules.instance.application.InstanceApplicationService;
import com.aiworldengine.modules.instance.domain.LearningStatistics;
import com.aiworldengine.modules.study.application.StudyService;
import com.aiworldengine.shared.web.ApiResponse;
import com.aiworldengine.shared.web.Paging;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
    private final StudyService studyService;

    public InstanceController(InstanceApplicationService instanceApplicationService, StudyService studyService) {
        this.instanceApplicationService = instanceApplicationService;
        this.studyService = studyService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody CreateInstanceRequest body, HttpServletRequest request) {
        return ApiResponse.ok(this.studyService.practise(body.scenarioId(), body.level()), this.requestId(request));
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return ApiResponse.ok(this.instanceApplicationService.list(status, new Paging(page, size)), this.requestId(request));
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

    /** level: A1 to C1. Without it the practice takes the difficulty the scenario suggests. */
    public record CreateInstanceRequest(@NotNull(message="scenarioId \u4e0d\u80fd\u4e3a\u7a7a") Long scenarioId,
            @Pattern(regexp="A1|A2|B1|B2|C1", message="难度只能是 A1 到 C1") String level) {
    }
}

