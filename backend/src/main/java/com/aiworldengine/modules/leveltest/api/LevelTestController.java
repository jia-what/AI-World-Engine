package com.aiworldengine.modules.leveltest.api;

import com.aiworldengine.modules.leveltest.application.LevelTestService;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/level-tests")
public class LevelTestController {
    private final LevelTestService service;

    public LevelTestController(LevelTestService service) {
        this.service = service;
    }

    @GetMapping("/latest")
    public ApiResponse<LevelTestService.Overview> overview(HttpServletRequest request) {
        return ApiResponse.ok(service.overview(user()), requestId(request));
    }

    @PostMapping
    public ApiResponse<LevelTestService.Paper> start(HttpServletRequest request) {
        return ApiResponse.ok(service.start(user()), requestId(request));
    }

    @DeleteMapping("/unfinished")
    public ApiResponse<Void> abandon(HttpServletRequest request) {
        service.abandon(user());
        return ApiResponse.ok(null, requestId(request));
    }

    /** Hands in one stage and returns the next one, or the result after the last. */
    @PostMapping("/{id}/stages/{stage}")
    public ApiResponse<LevelTestService.Step> submit(@PathVariable long id, @PathVariable int stage,
                                                     @Valid @RequestBody Submission body, HttpServletRequest request) {
        return ApiResponse.ok(service.submit(user(), id, stage, body.answers(), body.listening()), requestId(request));
    }

    public record Submission(@NotNull(message = "请提交答案") @Size(max = 100, message = "答案数量无效") List<Integer> answers,
                             @NotNull(message = "请说明能否听到声音") Boolean listening) {
    }


    private static long user() {
        return SecurityUtils.currentUser().getUserId();
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
