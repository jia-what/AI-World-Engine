package com.aiworldengine.modules.user.application;

import com.aiworldengine.modules.admin.application.AdminLogs;
import com.aiworldengine.modules.user.infrastructure.UserMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.AuthUserPrincipal;
import com.aiworldengine.shared.security.JwtTokenService;
import com.aiworldengine.shared.security.SecurityUtils;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAccountService {
    private static final int PAGE_SIZE = 20;
    private static final int MAX_EXPORT = 5000;
    private final UserMapper mapper;
    private final PasswordEncoder passwords;
    private final JwtTokenService tokens;
    private final PasswordGuard guard;
    private final EmailCodeService codes;
    private final AdminLogs logs;
    private final AccountAccess access;

    public UserAccountService(UserMapper mapper, PasswordEncoder passwords, JwtTokenService tokens, PasswordGuard guard,
                              EmailCodeService codes, AdminLogs logs, AccountAccess access) {
        this.mapper = mapper;
        this.passwords = passwords;
        this.tokens = tokens;
        this.guard = guard;
        this.codes = codes;
        this.logs = logs;
        this.access = access;
    }

    /** The address is shown with its middle covered. */
    public UserMapper.Profile profile() {
        UserMapper.Profile profile = mapper.findProfile(SecurityUtils.currentUser().getUserId());
        if (profile == null) {
            throw new BusinessException("NOT_FOUND", "账号不存在");
        }
        return new UserMapper.Profile(profile.userId(), profile.username(), covered(profile.email()), profile.role(),
                profile.createdAt(), profile.stamp(), profile.dailyTurns(), profile.dailyReviews(), profile.toured(),
                profile.startLevel());
    }

    /** At most two characters in front of the @ and the last one: lm***g@example.com */
    static String covered(String email) {
        int at = email == null ? -1 : email.lastIndexOf('@');
        if (at < 1) {
            return email;
        }
        return at < 4 ? email.charAt(0) + "***" + email.substring(at)
                : email.substring(0, 2) + "***" + email.substring(at - 1);
    }

    @Transactional
    public UserMapper.Profile updateProfile(String stamp, int dailyTurns, int dailyReviews) {
        mapper.updateProfile(SecurityUtils.currentUser().getUserId(), stamp, dailyTurns, dailyReviews);
        return profile();
    }

    /** @param level the difficulty chosen in the introduction, or null when it was skipped or a level test decides */
    public void finishTour(String level) {
        mapper.finishTour(SecurityUtils.currentUser().getUserId(), level);
    }

    public void sendEmailCode(String address) {
        String email = EmailCodeService.normalize(address);
        requireFree(email);
        codes.limitSender(SecurityUtils.currentUser().getUserId());
        codes.send(EmailCodeService.Purpose.CHANGE, email, true);
    }

    /** The password can be reset through this address, so changing it takes the password too. */
    @Transactional
    public UserMapper.Profile changeEmail(String address, String code, String password) {
        Long userId = SecurityUtils.currentUser().getUserId();
        String email = EmailCodeService.normalize(address);
        requirePassword(userId, password);
        requireFree(email);
        codes.verify(EmailCodeService.Purpose.CHANGE, email, code);
        try {
            mapper.setEmail(userId, email);
        } catch (DuplicateKeyException ex) {
            throw occupied();
        }
        return profile();
    }

    private void requireFree(String email) {
        Long owner = mapper.findIdByEmail(email);
        if (owner == null) {
            return;
        }
        if (owner.equals(SecurityUtils.currentUser().getUserId())) {
            throw new BusinessException("VALIDATION_ERROR", "这就是现在用的邮箱");
        }
        throw occupied();
    }

    private static BusinessException occupied() {
        return new BusinessException("EMAIL_ALREADY_IN_USE", "该邮箱已被其他账号使用");
    }

    private UserMapper.Credentials requirePassword(Long userId, String password) {
        guard.attempt(userId);
        UserMapper.Credentials account = mapper.lockCredentials(userId);
        if (!passwords.matches(password, account.passwordHash())) {
            throw new BusinessException("WRONG_PASSWORD", "现在的密码不对");
        }
        guard.clear(userId);
        return account;
    }

    /** Signs out every other device. The caller goes on with the token that is returned. */
    @Transactional
    public Renewed changePassword(String current, String next) {
        AuthUserPrincipal user = SecurityUtils.currentUser();
        UserMapper.Credentials account = requirePassword(user.getUserId(), current);
        if (next.equals(current)) {
            throw new BusinessException("VALIDATION_ERROR", "新密码不能和现在的一样");
        }
        PasswordGuard.requireUsable(next);
        int version = account.tokenVersion() + 1;
        mapper.setPassword(user.getUserId(), passwords.encode(next), version);
        access.changed(user.getUserId());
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
    @Transactional
    public void changeStatus(Long userId, String status) {
        // The caller is an active administrator, so forbidding this keeps at least one of them.
        if (userId.equals(SecurityUtils.currentUser().getUserId())) {
            throw new BusinessException("OWN_ACCOUNT", "不能修改自己的账号状态");
        }
        String before = mapper.findStatus(userId);
        if (before == null) {
            throw new BusinessException("NOT_FOUND", "账号不存在");
        }
        if (!before.equals(status)) {
            mapper.setStatus(userId, status);
            access.changed(userId);
            logs.write("disabled".equals(status) ? AdminLogs.Action.USER_DISABLE : AdminLogs.Action.USER_ENABLE,
                    mapper.findUsername(userId), null);
        }
    }

    /** The accounts the filters let through, without their addresses: a file is easily passed on. */
    @Transactional
    public List<UserMapper.AccountSummary> exportAccounts(String filter, String keyword) {
        String text = keyword == null || keyword.isBlank() ? null : keyword.strip();
        List<UserMapper.AccountSummary> accounts = mapper.listAccounts(filter, text, MAX_EXPORT, 0);
        logs.write(AdminLogs.Action.USER_EXPORT, "用户名单", accounts.size() + " 个账号");
        return accounts;
    }

    public record Renewed(String accessToken) {
    }

    public record AccountsPage(List<UserMapper.AccountSummary> items, UserMapper.AccountCounts counts, int size) {
    }
}
