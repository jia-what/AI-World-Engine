package com.aiworldengine.modules.review.api;

import com.aiworldengine.modules.review.application.ReviewService;
import com.aiworldengine.modules.review.infrastructure.ReviewMapper;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {
    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    /** An empty answer means the learner could not recall it. */
    public record AnswerRequest(@NotNull(message = "请提交答案") @Size(max = 1000, message = "答案过长") String answer) {
    }

    public record RatingRequest(
            @NotNull(message = "请提交答案") @Size(max = 1000, message = "答案过长") String answer,
            @NotNull(message = "请选择记忆程度")
            @Pattern(regexp = "again|hard|good|easy", message = "记忆程度无效") String rating,
            @PositiveOrZero(message = "复习次数无效") int reviewCount
    ) {
    }

    @GetMapping("/today")
    public ApiResponse<ReviewService.Today> today(
            @RequestParam(required = false) String type, HttpServletRequest request) {
        return ApiResponse.ok(service.today(user(), type), requestId(request));
    }

    @GetMapping("/summary")
    public ApiResponse<ReviewMapper.Summary> summary(HttpServletRequest request) {
        return ApiResponse.ok(service.summary(user()), requestId(request));
    }

    @PostMapping("/{cardId}/check")
    public ApiResponse<ReviewService.Checked> check(
            @PathVariable long cardId, @Valid @RequestBody AnswerRequest body, HttpServletRequest request) {
        return ApiResponse.ok(service.check(user(), cardId, body.answer()), requestId(request));
    }

    @PostMapping("/{cardId}/rating")
    public ApiResponse<ReviewService.Rated> rate(
            @PathVariable long cardId, @Valid @RequestBody RatingRequest body, HttpServletRequest request) {
        return ApiResponse.ok(service.rate(user(), cardId, body.reviewCount(), body.rating(), body.answer()),
                requestId(request));
    }

    private static long user() {
        return SecurityUtils.currentUser().getUserId();
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
