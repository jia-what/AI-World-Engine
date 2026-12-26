package com.aiworldengine.modules.study.api;

import com.aiworldengine.modules.study.application.RecommendationService;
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
    private final RecommendationService recommendations;
    private final HttpServletRequest request;

    public StudyController(StudyService service, RecommendationService recommendations, HttpServletRequest request) {
        this.service = service;
        this.recommendations = recommendations;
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

    @GetMapping("/study-map")
    public ApiResponse<List<StudyService.Chapter>> map() {
        return ok(service.chapters());
    }

    /** @param except the scenario that was just finished */
    @GetMapping("/study-map/next")
    public ApiResponse<RecommendationService.Recommendation> next(@RequestParam(required = false) Long except) {
        return ok(recommendations.next(except));
    }

    @PostMapping("/study-map/{scenarioId}")
    public ApiResponse<Long> enter(@PathVariable long scenarioId,
                                   @Valid @RequestBody(required = false) StudyService.Entry entry) {
        return ok(service.enter(scenarioId, entry == null ? null : entry.level()));
    }

    @GetMapping("/admin/study-map")
    public ApiResponse<StudyService.WholeMap> wholeMap() {
        return ok(service.wholeMap());
    }

    @PutMapping("/admin/study-map")
    public ApiResponse<StudyService.WholeMap> save(@Valid @RequestBody StudyService.MapDraft draft) {
        return ok(service.save(draft));
    }
}
