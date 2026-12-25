package com.aiworldengine.modules.correction.api;

import com.aiworldengine.modules.correction.application.SentenceCorrectionService;
import com.aiworldengine.modules.correction.domain.SentenceCorrection;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/corrections")
public class SentenceCorrectionController {
    private final SentenceCorrectionService service;

    public SentenceCorrectionController(SentenceCorrectionService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<SentenceCorrection> submit(@Valid @RequestBody CorrectionRequest body, HttpServletRequest request) {
        SentenceCorrection result = service.submit(
                SecurityUtils.currentUser().getUserId(), body.clientRequestId(), body.text());
        return ApiResponse.ok(result, (String) request.getAttribute("requestId"));
    }

    @GetMapping
    public ApiResponse<SentenceCorrectionService.HistoryPage> history(
            @RequestParam(required = false) String beforeId, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.list(SecurityUtils.currentUser().getUserId(), parseCursor(beforeId)),
                (String) request.getAttribute("requestId"));
    }

    @PostMapping("/{id}/review")
    public ApiResponse<Void> addToReview(@PathVariable Long id, HttpServletRequest request) {
        service.addToReview(SecurityUtils.currentUser().getUserId(), id);
        return ApiResponse.ok(null, (String) request.getAttribute("requestId"));
    }

    @DeleteMapping("/{id}/review")
    public ApiResponse<Void> removeFromReview(@PathVariable Long id, HttpServletRequest request) {
        service.removeFromReview(SecurityUtils.currentUser().getUserId(), id);
        return ApiResponse.ok(null, (String) request.getAttribute("requestId"));
    }

    private static Long parseCursor(String beforeId) {
        if (beforeId == null) {
            return null;
        }
        try {
            return Long.parseLong(beforeId);
        } catch (NumberFormatException ex) {
            throw new BusinessException("VALIDATION_ERROR", "历史记录游标无效");
        }
    }

    public record CorrectionRequest(
            @NotBlank @Pattern(regexp = "[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}")
            String clientRequestId,
            @NotBlank @Size(max = 500)
            String text
    ) {
    }
}
