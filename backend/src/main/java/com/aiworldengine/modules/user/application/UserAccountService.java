package com.aiworldengine.modules.user.application;

import com.aiworldengine.modules.user.infrastructure.UserMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.AuthUserPrincipal;
import com.aiworldengine.shared.security.JwtTokenService;
import com.aiworldengine.shared.security.SecurityUtils;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAccountService {
    private static final int PAGE_SIZE = 20;
    /** BCrypt looks at no more than this. */
    private static final int PASSWORD_BYTES = 72;
    private final UserMapper mapper;
    private final PasswordEncoder passwords;
    private final JwtTokenService tokens;

    public UserAccountService(UserMapper mapper, PasswordEncoder passwords, JwtTokenService tokens) {
        this.mapper = mapper;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    public UserMapper.Profile profile() {
        UserMapper.Profile profile = mapper.findProfile(SecurityUtils.currentUser().getUserId());
        if (profile == null) {
            throw new BusinessException("NOT_FOUND", "账号不存在");
        }
        return profile;
    }

    @Transactional
    public UserMapper.Profile updateProfile(String email, String stamp, int dailyTurns, int dailyReviews) {
        Long userId = SecurityUtils.currentUser().getUserId();
        String normalized = email == null || email.isBlank() ? null : email.strip();
        try {
            mapper.updateProfile(userId, normalized, stamp, dailyTurns, dailyReviews);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("EMAIL_ALREADY_IN_USE", "该邮箱已被其他账号使用");
        }
        return profile();
    }

    /** Signs out every other device. The caller goes on with the token that is returned. */
    @Transactional
    public Renewed changePassword(String current, String next) {
        AuthUserPrincipal user = SecurityUtils.currentUser();
        UserMapper.Credentials account = mapper.lockCredentials(user.getUserId());
        if (!passwords.matches(current, account.passwordHash())) {
            throw new BusinessException("WRONG_PASSWORD", "现在的密码不对");
        }
        if (next.equals(current)) {
            throw new BusinessException("VALIDATION_ERROR", "新密码不能和现在的一样");
        }
        if (next.getBytes(StandardCharsets.UTF_8).length > PASSWORD_BYTES) {
            throw new BusinessException("VALIDATION_ERROR", "新密码太长，请少用一些汉字或符号");
        }
        int version = account.tokenVersion() + 1;
        mapper.setPassword(user.getUserId(), passwords.encode(next), version);
        return new Renewed(tokens.createToken(user.getUserId(), user.getUsername(), user.getRole(), version));
    }

    /** @param filter a role or "disabled", or null for everyone. The counts cover every filter. */
    public AccountsPage accounts(int page, String filter, String keyword) {
        if (page < 1) {
            throw new BusinessException("VALIDATION_ERROR", "页码必须为正整数");
        }
        String text = keyword == null || keyword.isBlank() ? null : keyword.strip();
        return new AccountsPage(mapper.listAccounts(filter, text, PAGE_SIZE, (page - 1L) * PAGE_SIZE),
                mapper.countAccounts(text), PAGE_SIZE);
    }

    /** Takes effect with the account's next request, because every request checks the current status. */
    public void changeStatus(Long userId, String status) {
        // The caller is an active administrator, so forbidding this keeps at least one of them.
        if (userId.equals(SecurityUtils.currentUser().getUserId())) {
            throw new BusinessException("OWN_ACCOUNT", "不能修改自己的账号状态");
        }
        if (mapper.findStatus(userId) == null) {
            throw new BusinessException("NOT_FOUND", "账号不存在");
        }
        mapper.setStatus(userId, status);
    }

    public record Renewed(String accessToken) {
    }

    public record AccountsPage(List<UserMapper.AccountSummary> items, UserMapper.AccountCounts counts, int size) {
    }
}
