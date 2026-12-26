package com.aiworldengine.modules.admin.api;

import com.aiworldengine.modules.admin.application.AdminLogs;
import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.user.application.CodeMailer;
import com.aiworldengine.shared.web.ApiResponse;
import com.aiworldengine.shared.web.Paging;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private static final int LOGS_PER_PAGE = 20;
    private final AdminLogs logs;
    private final SystemSettings settings;
    private final AiProperties ai;
    private final CodeMailer mailer;

    public AdminController(AdminLogs logs, SystemSettings settings, AiProperties ai, CodeMailer mailer) {
        this.logs = logs;
        this.settings = settings;
        this.ai = ai;
        this.mailer = mailer;
    }

    /**
     * @param aiModel   name of the model, null in demo mode
     * @param mailReady false while codes only go to the log of the backend
     */
    public record SettingsPage(SystemSettings.Settings settings, String aiModel, boolean mailReady) {
    }

    @GetMapping("/logs")
    public ApiResponse<AdminLogs.Page> logs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) @Pattern(regexp = "scenario|map|question|notice|user|settings", message = "筛选条件无效") String filter,
            @RequestParam(required = false) @Size(max = 64, message = "搜索内容过长") String keyword, HttpServletRequest request) {
        return ApiResponse.ok(logs.list(new Paging(page, LOGS_PER_PAGE), filter, keyword), requestId(request));
    }

    @GetMapping("/settings")
    public ApiResponse<SettingsPage> settings(HttpServletRequest request) {
        return ApiResponse.ok(page(settings.current()), requestId(request));
    }

    @PutMapping("/settings")
    public ApiResponse<SettingsPage> save(@Valid @RequestBody SystemSettings.Settings body, HttpServletRequest request) {
        return ApiResponse.ok(page(settings.save(body)), requestId(request));
    }

    /** Whether a service is set up, never its key or address. */
    private SettingsPage page(SystemSettings.Settings current) {
        return new SettingsPage(current, "llm".equals(ai.getProvider()) ? ai.getModel() : null, mailer.ready());
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }
}
