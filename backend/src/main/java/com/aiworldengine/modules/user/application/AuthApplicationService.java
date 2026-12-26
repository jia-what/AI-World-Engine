package com.aiworldengine.modules.user.application;

import com.aiworldengine.modules.user.domain.User;
import com.aiworldengine.modules.user.domain.port.UserRepository;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.JwtTokenService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthApplicationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthApplicationService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public Map<String, Object> register(String username, String password, String email) {
        if (this.userRepository.existsByUsername(username)) {
            throw new BusinessException("VALIDATION_ERROR", "\u7528\u6237\u540d\u5df2\u5b58\u5728");
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(this.passwordEncoder.encode((CharSequence)password));
        user.setRole("learner");
        user.setStatus("active");
        this.userRepository.save(user);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("role", user.getRole());
        return data;
    }

    public Map<String, Object> login(String username, String password) {
        User user = this.userRepository.findByUsername(username).orElseThrow(() -> new BusinessException("LOGIN_FAILED", "\u7528\u6237\u540d\u6216\u5bc6\u7801\u9519\u8bef"));
        if (!this.passwordEncoder.matches((CharSequence)password, user.getPasswordHash())) {
            throw new BusinessException("LOGIN_FAILED", "\u7528\u6237\u540d\u6216\u5bc6\u7801\u9519\u8bef");
        }
        if (!"active".equals(user.getStatus())) {
            throw new BusinessException("ACCOUNT_DISABLED", "账号已停用，请联系管理员");
        }
        String token = this.jwtTokenService.createToken(user.getId(), user.getUsername(), user.getRole(), user.getTokenVersion());
        LinkedHashMap<String, Object> userView = new LinkedHashMap<String, Object>();
        userView.put("userId", user.getId());
        userView.put("username", user.getUsername());
        userView.put("role", user.getRole());
        userView.put("stamp", user.getStamp());
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("accessToken", token);
        data.put("tokenType", "Bearer");
        data.put("expiresIn", this.jwtTokenService.getExpireSeconds());
        data.put("user", userView);
        return data;
    }
}

