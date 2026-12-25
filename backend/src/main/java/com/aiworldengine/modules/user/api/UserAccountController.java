package com.aiworldengine.modules.user.api;

import com.aiworldengine.modules.user.application.UserAccountService;
import com.aiworldengine.modules.user.infrastructure.UserMapper;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserAccountController {
    private final UserAccountService service;

    public UserAccountController(UserAccountService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/users/me")
    public ApiResponse<UserMapper.Profile> profile(HttpServletRequest request) {
        return ApiResponse.ok(service.profile(), (String) request.getAttribute("requestId"));
    }

    @PutMapping("/api/v1/users/me")
    public ApiResponse<UserMapper.Profile> updateEmail(@Valid @RequestBody EmailUpdate body, HttpServletRequest request) {
        return ApiResponse.ok(service.updateEmail(body.email()), (String) request.getAttribute("requestId"));
    }

    @GetMapping("/api/v1/admin/users")
    public ApiResponse<UserAccountService.AccountsPage> listAccounts(
            @RequestParam(defaultValue = "1") int page, HttpServletRequest request
    ) {
        return ApiResponse.ok(service.accounts(page), (String) request.getAttribute("requestId"));
    }

    public record EmailUpdate(
            @Email(message = "请输入有效的邮箱") @Size(max = 128, message = "邮箱最多 128 字符") String email
    ) {
    }
}
