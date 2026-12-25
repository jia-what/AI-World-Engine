package com.aiworldengine.modules.study.api;

import com.aiworldengine.modules.study.application.StudyService;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class StudyController {
    private final StudyService service;
    private final HttpServletRequest request;

    public StudyController(StudyService service, HttpServletRequest request) {
        this.service = service;
        this.request = request;
    }

    private <T> ApiResponse<T> ok(T result) {
        return ApiResponse.ok(result, (String) request.getAttribute("requestId"));
    }

    @GetMapping("/checkins")
    public ApiResponse<StudyService.CalendarView> calendar() {
        return ok(service.attendance(false));
    }

    @PostMapping("/checkins")
    public ApiResponse<StudyService.CalendarView> checkIn() {
        return ok(service.attendance(true));
    }

    @GetMapping("/study-paths")
    public ApiResponse<List<StudyService.PathView>> paths() {
        return ok(service.paths(false, null));
    }

    @PostMapping("/study-paths/{id}/steps/{scenarioId}")
    public ApiResponse<Long> enter(@PathVariable String id, @PathVariable long scenarioId) {
        return ok(service.enter(id, scenarioId));
    }

    @GetMapping("/admin/study-paths")
    public ApiResponse<List<StudyService.PathView>> manage() {
        return ok(service.paths(true, null));
    }

    @PostMapping("/admin/study-paths")
    public ApiResponse<String> create(@Valid @RequestBody StudyService.Draft draft) {
        return ok(service.save(null, draft));
    }

    @PutMapping("/admin/study-paths/{id}")
    public ApiResponse<String> update(@PathVariable String id, @Valid @RequestBody StudyService.Draft draft) {
        return ok(service.save(id, draft));
    }
}
