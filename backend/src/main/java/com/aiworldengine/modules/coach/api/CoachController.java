package com.aiworldengine.modules.coach.api;

import com.aiworldengine.modules.coach.application.CoachService;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/instances/{instanceId}")
public class CoachController {
    private final CoachService service;

    public CoachController(CoachService service) {
        this.service = service;
    }

    @GetMapping("/coaching")
    public ApiResponse<CoachService.Overview> overview(@PathVariable long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(service.overview(user(), instanceId), requestId(request));
    }

    @PostMapping("/hints")
    public ApiResponse<CoachService.Hint> hint(@PathVariable long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(service.hint(user(), instanceId), requestId(request));
    }

    /** Shows the full model answer. It counts towards the limit for passing the level. */
    @PostMapping("/hints/example")
    public ApiResponse<CoachService.Hint> example(@PathVariable long instanceId, HttpServletRequest request) {
        return ApiResponse.ok(service.example(user(), instanceId), requestId(request));
    }

    @PostMapping("/events/{sequenceNo}/comment")
    public ApiResponse<CoachService.Comment> comment(
            @PathVariable long instanceId, @PathVariable int sequenceNo, HttpServletRequest request) {
        return ApiResponse.ok(service.comment(user(), instanceId, sequenceNo), requestId(request));
    }

    private static long user() {
        return SecurityUtils.currentUser().getUserId();
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
