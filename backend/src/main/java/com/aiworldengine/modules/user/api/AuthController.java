package com.aiworldengine.modules.user.api;

import com.aiworldengine.modules.user.api.LoginRequest;
import com.aiworldengine.modules.user.api.RegisterRequest;
import com.aiworldengine.modules.user.application.AuthApplicationService;
import com.aiworldengine.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value={"/api/v1/auth"})
public class AuthController {
    private final AuthApplicationService authApplicationService;

    public AuthController(AuthApplicationService authApplicationService) {
        this.authApplicationService = authApplicationService;
    }

    @PostMapping(value={"/register"})
    public ApiResponse<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
        Map<String, Object> data = this.authApplicationService.register(request.username(), request.password(), request.email());
        return ApiResponse.ok(data, this.requestId(httpRequest));
    }

    @PostMapping(value={"/login"})
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        Map<String, Object> data = this.authApplicationService.login(request.username(), request.password());
        return ApiResponse.ok(data, this.requestId(httpRequest));
    }

    private String requestId(HttpServletRequest request) {
        Object value = request.getAttribute("requestId");
        return value == null ? null : value.toString();
    }
}

