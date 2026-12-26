package com.aiworldengine.modules.user.api;

import com.aiworldengine.modules.user.application.AuthApplicationService;
import com.aiworldengine.modules.user.application.CaptchaService;
import com.aiworldengine.modules.user.application.CodeMailer;
import com.aiworldengine.modules.user.application.EmailCodeService.Purpose;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String NO_CAPTCHA = "请填写图形验证码";
    private static final String NO_EMAIL = "请填写邮箱";
    private static final String BAD_EMAIL = "请输入有效的邮箱";
    private static final String BAD_CODE = "邮箱验证码是 6 位数字";
    private final AuthApplicationService auth;
    private final CaptchaService captchas;
    private final CodeMailer mailer;

    public AuthController(AuthApplicationService auth, CaptchaService captchas, CodeMailer mailer) {
        this.auth = auth;
        this.captchas = captchas;
        this.mailer = mailer;
    }

    /** What the pages before the login need to know. */
    @GetMapping("/options")
    public ApiResponse<Options> options(HttpServletRequest request) {
        return ApiResponse.ok(new Options(auth.signUpOpen()), requestId(request));
    }

    public record Options(boolean signUpOpen) {
    }

    @GetMapping("/captcha")
    public ApiResponse<CaptchaService.Captcha> captcha(HttpServletRequest request) {
        return ApiResponse.ok(captchas.create(), requestId(request));
    }

    @PostMapping("/email-code")
    public ApiResponse<Sent> sendCode(@Valid @RequestBody CodeRequest body, HttpServletRequest request) {
        auth.sendCode(Purpose.valueOf(body.purpose().toUpperCase(Locale.ROOT)), body.email(), body.captchaId(), body.captcha());
        return ApiResponse.ok(new Sent(mailer.ready()), requestId(request));
    }

    @PostMapping("/register")
    public ApiResponse<AuthApplicationService.Registered> register(@Valid @RequestBody Registration body, HttpServletRequest request) {
        return ApiResponse.ok(auth.register(body.username(), body.password(), body.email(), body.code()), requestId(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthApplicationService.SignedIn> login(@Valid @RequestBody Login body, HttpServletRequest request) {
        return ApiResponse.ok(auth.login(body.username(), body.password(), body.captchaId(), body.captcha()), requestId(request));
    }

    @PostMapping("/password-reset")
    public ApiResponse<ResetDone> resetPassword(@Valid @RequestBody PasswordReset body, HttpServletRequest request) {
        return ApiResponse.ok(new ResetDone(auth.resetPassword(body.email(), body.code(), body.password())), requestId(request));
    }

    private static String requestId(HttpServletRequest request) {
        return (String) request.getAttribute("requestId");
    }

    /** @param mailed false while no mailbox is set up: the code is in the log of the backend */
    public record Sent(boolean mailed) {
    }

    public record ResetDone(String username) {
    }

    // Records print their fields, and passwords and codes must never reach a log.

    public record CodeRequest(
            @NotNull(message = "请说明验证码的用途") @Pattern(regexp = "register|reset", message = "验证码用途无效") String purpose,
            @NotBlank(message = NO_EMAIL) @Email(message = BAD_EMAIL) @Size(max = 128, message = "邮箱最多 128 字符") String email,
            @NotBlank(message = NO_CAPTCHA) @Size(max = 64, message = NO_CAPTCHA) String captchaId,
            @NotBlank(message = NO_CAPTCHA) @Size(max = 8, message = "图形验证码是 4 位") String captcha
    ) {
    }

    public record Registration(
            @NotBlank(message = "用户名不能为空") @Size(min = 3, max = 32, message = "用户名长度需为 3-32")
            @Pattern(regexp = "\\s*[\\p{L}\\p{N}_-]*\\s*", message = "用户名只能用文字、数字、下划线和短横线") String username,
            @NotBlank(message = "密码不能为空") @Size(min = 6, max = 64, message = "密码长度需为 6-64") String password,
            @NotBlank(message = NO_EMAIL) @Email(message = BAD_EMAIL) @Size(max = 128, message = "邮箱最多 128 字符") String email,
            @NotNull(message = BAD_CODE) @Pattern(regexp = "\\s*\\d{6}\\s*", message = BAD_CODE) String code
    ) {
        @Override
        public String toString() {
            return "Registration";
        }
    }

    public record Login(
            @NotBlank(message = "用户名不能为空") @Size(max = 64, message = "用户名太长") String username,
            @NotBlank(message = "密码不能为空") @Size(max = 64, message = "密码最多 64 个字符") String password,
            @NotBlank(message = NO_CAPTCHA) @Size(max = 64, message = NO_CAPTCHA) String captchaId,
            @NotBlank(message = NO_CAPTCHA) @Size(max = 8, message = "图形验证码是 4 位") String captcha
    ) {
        @Override
        public String toString() {
            return "Login";
        }
    }

    public record PasswordReset(
            @NotBlank(message = NO_EMAIL) @Email(message = BAD_EMAIL) @Size(max = 128, message = "邮箱最多 128 字符") String email,
            @NotNull(message = BAD_CODE) @Pattern(regexp = "\\s*\\d{6}\\s*", message = BAD_CODE) String code,
            @NotBlank(message = "请输入新密码") @Size(min = 6, max = 64, message = "新密码长度需为 6–64") String password
    ) {
        @Override
        public String toString() {
            return "PasswordReset";
        }
    }
}
