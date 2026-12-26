package com.aiworldengine.modules.analytics.api;

import com.aiworldengine.modules.analytics.application.AnalyticsService;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnalyticsController {
    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/analytics")
    public ApiResponse<AnalyticsService.LearnerReport> learner(
            @RequestParam(defaultValue = "30") int days, HttpServletRequest request) {
        return ApiResponse.ok(service.learner(SecurityUtils.currentUser().getUserId(), days), requestId(request));
    }

    @GetMapping("/api/v1/analytics/today")
    public ApiResponse<AnalyticsMapper.Today> today(HttpServletRequest request) {
        return ApiResponse.ok(service.today(SecurityUtils.currentUser().getUserId()), requestId(request));
    }

    @GetMapping("/api/v1/admin/analytics")
    public ApiResponse<AnalyticsService.SiteReport> site(
            @RequestParam(defaultValue = "30") int days, HttpServletRequest request) {
        return ApiResponse.ok(service.site(days), requestId(request));
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
