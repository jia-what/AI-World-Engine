package com.aiworldengine.modules.user.api;

import com.aiworldengine.modules.user.application.CodeMailer;
import com.aiworldengine.modules.user.application.UserAccountService;
import com.aiworldengine.modules.user.infrastructure.UserMapper;
import com.aiworldengine.shared.web.ApiResponse;
import com.aiworldengine.shared.web.ExcelFile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserAccountController {
    private final UserAccountService service;
    private final CodeMailer mailer;

    public UserAccountController(UserAccountService service, CodeMailer mailer) {
        this.service = service;
        this.mailer = mailer;
    }

    @GetMapping("/api/v1/users/me")
    public ApiResponse<UserMapper.Profile> profile(HttpServletRequest request) {
        return ApiResponse.ok(service.profile(), (String) request.getAttribute("requestId"));
    }

    @PutMapping("/api/v1/users/me")
    public ApiResponse<UserMapper.Profile> updateProfile(@Valid @RequestBody ProfileUpdate body, HttpServletRequest request) {
        return ApiResponse.ok(service.updateProfile(body.stamp(), body.dailyTurns(), body.dailyReviews()),
                (String) request.getAttribute("requestId"));
    }

    @PutMapping("/api/v1/users/me/tour")
    public ApiResponse<Void> finishTour(@Valid @RequestBody TourEnd body, HttpServletRequest request) {
        service.finishTour(body.level());
        return ApiResponse.ok(null, (String) request.getAttribute("requestId"));
    }

    @PostMapping("/api/v1/users/me/email-code")
    public ApiResponse<AuthController.Sent> sendEmailCode(@Valid @RequestBody EmailAddress body, HttpServletRequest request) {
        service.sendEmailCode(body.email());
        return ApiResponse.ok(new AuthController.Sent(mailer.ready()), (String) request.getAttribute("requestId"));
    }

    @PutMapping("/api/v1/users/me/email")
    public ApiResponse<UserMapper.Profile> changeEmail(@Valid @RequestBody EmailChange body, HttpServletRequest request) {
        return ApiResponse.ok(service.changeEmail(body.email(), body.code(), body.password()),
                (String) request.getAttribute("requestId"));
    }

    @PutMapping("/api/v1/users/me/password")
    public ApiResponse<UserAccountService.Renewed> changePassword(
            @Valid @RequestBody PasswordChange body, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.changePassword(body.currentPassword(), body.newPassword()),
                (String) request.getAttribute("requestId"));
    }

    @GetMapping("/api/v1/admin/users")
    public ApiResponse<UserAccountService.AccountsPage> listAccounts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) @Pattern(regexp = "learner|admin|disabled", message = "筛选条件无效") String filter,
            @RequestParam(required = false) @Size(max = 64, message = "搜索内容过长") String keyword, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.accounts(page, filter, keyword), (String) request.getAttribute("requestId"));
    }

    @GetMapping("/api/v1/admin/users/export")
    public ResponseEntity<byte[]> exportAccounts(
            @RequestParam(required = false) @Pattern(regexp = "learner|admin|disabled", message = "筛选条件无效") String filter,
            @RequestParam(required = false) @Size(max = 64, message = "搜索内容过长") String keyword
    ) {
        DateTimeFormatter day = DateTimeFormatter.ISO_LOCAL_DATE;
        List<List<String>> rows = service.exportAccounts(filter, keyword).stream().map(account -> List.of(account.username(),
                "admin".equals(account.role()) ? "管理员" : "学习者", "active".equals(account.status()) ? "正常" : "已停用",
                String.valueOf(account.practices()), account.lastStudy() == null ? "还没学习过" : day.format(account.lastStudy()),
                account.createdAt() == null ? "" : day.format(account.createdAt()))).toList();
        return ExcelFile.download("用户名单-" + LocalDate.now() + ".xlsx", ExcelFile.write("用户",
                List.of("用户名", "角色", "状态", "练习次数", "最近学习", "注册日期"), new int[]{26, 10, 10, 10, 14, 14}, rows));
    }

    @PutMapping("/api/v1/admin/users/{id}/status")
    public ApiResponse<Void> changeStatus(
            @PathVariable Long id, @Valid @RequestBody StatusUpdate body, HttpServletRequest request
    ) {
        service.changeStatus(id, body.status());
        return ApiResponse.ok(null, (String) request.getAttribute("requestId"));
    }

    public record TourEnd(@Pattern(regexp = "A1|A2|B1|B2|C1", message = "难度只能是 A1 到 C1") String level) {
    }

    public record StatusUpdate(
            @NotNull(message = "请选择账号状态") @Pattern(regexp = "active|disabled", message = "账号状态无效") String status
    ) {
    }

    public record ProfileUpdate(
            @NotNull(message = "请选择邮票")
            @Pattern(regexp = "sail|light|bike|tent|scope|palm|castle|case", message = "没有这张邮票") String stamp,
            @NotNull(message = "请填写每天的对话目标") @Min(value = 1, message = "对话目标需为 1–100 轮")
            @Max(value = 100, message = "对话目标需为 1–100 轮") Integer dailyTurns,
            @NotNull(message = "请填写每天的复习目标") @Min(value = 1, message = "复习目标需为 1–100 项")
            @Max(value = 100, message = "复习目标需为 1–100 项") Integer dailyReviews
    ) {
    }

    public record EmailAddress(@NotBlank(message = "请填写邮箱") @Email(message = "请输入有效的邮箱")
                               @Size(max = 128, message = "邮箱最多 128 字符") String email) {
    }

    public record EmailChange(
            @NotBlank(message = "请填写邮箱") @Email(message = "请输入有效的邮箱")
            @Size(max = 128, message = "邮箱最多 128 字符") String email,
            @NotNull(message = "邮箱验证码是 6 位数字")
            @Pattern(regexp = "\\s*\\d{6}\\s*", message = "邮箱验证码是 6 位数字") String code,
            @NotBlank(message = "请输入现在的密码") @Size(max = 64, message = "密码最多 64 个字符") String password
    ) {
        @Override
        public String toString() {
            return "EmailChange";
        }
    }

    public record PasswordChange(
            @NotBlank(message = "请输入现在的密码") String currentPassword,
            @NotBlank(message = "请输入新密码") @Size(min = 6, max = 64, message = "新密码长度需为 6–64") String newPassword
    ) {
        /** Records print their fields, and passwords must never reach a log. */
        @Override
        public String toString() {
            return "PasswordChange";
        }
    }
}
