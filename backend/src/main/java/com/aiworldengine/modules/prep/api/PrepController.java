package com.aiworldengine.modules.prep.api;

import com.aiworldengine.modules.prep.application.PrepService;
import com.aiworldengine.modules.prep.application.PrepService.Item;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PrepController {
    private final PrepService service;

    public PrepController(PrepService service) {
        this.service = service;
    }

    /** The service checks each item, because the rules depend on its kind. */
    public record PrepRequest(
            @PositiveOrZero(message = "素材版本无效") int revision,
            @NotNull(message = "请提交素材列表") @Size(max = 60, message = "素材过多")
            List<@NotNull(message = "素材不能为空") @Valid Item> items
    ) {
    }

    @GetMapping("/scenarios/{id}/prep")
    public ApiResponse<PrepService.LearnerView> read(
            @PathVariable long id,
            @RequestParam(required = false) @Pattern(regexp = "A1|A2|B1|B2|C1", message = "难度无效") String level,
            HttpServletRequest request) {
        return ApiResponse.ok(service.forLearner(SecurityUtils.currentUser().getUserId(), id, level), requestId(request));
    }

    @GetMapping("/admin/scenarios/{id}/prep")
    public ApiResponse<PrepService.AdminView> manage(@PathVariable long id, HttpServletRequest request) {
        return ApiResponse.ok(service.forAdmin(id), requestId(request));
    }

    @PutMapping("/admin/scenarios/{id}/prep")
    public ApiResponse<PrepService.AdminView> save(
            @PathVariable long id, @Valid @RequestBody PrepRequest body, HttpServletRequest request) {
        return ApiResponse.ok(service.save(id, body.revision(), body.items()), requestId(request));
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
