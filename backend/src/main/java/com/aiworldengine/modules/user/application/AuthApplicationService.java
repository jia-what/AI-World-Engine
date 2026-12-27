package com.aiworldengine.modules.user.application;

import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.modules.user.application.EmailCodeService.Purpose;
import com.aiworldengine.modules.user.domain.User;
import com.aiworldengine.modules.user.domain.port.UserRepository;
import com.aiworldengine.modules.user.infrastructure.UserMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.JwtTokenService;
import com.aiworldengine.shared.text.SensitiveWords;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Everything that can be done before signing in. */
@Service
public class AuthApplicationService {
    private final UserRepository users;
    private final UserMapper accounts;
    private final PasswordEncoder passwords;
    private final JwtTokenService tokens;
    private final CaptchaService captchas;
    private final EmailCodeService codes;
    private final PasswordGuard guard;
    private final SensitiveWords words;
    private final SystemSettings settings;
    private final AccountAccess access;
    /** Compared with when there is no such account, so that the answer takes as long as for a wrong password. */
    private final String nobody;

    public AuthApplicationService(UserRepository users, UserMapper accounts, PasswordEncoder passwords, JwtTokenService tokens,
                                  CaptchaService captchas, EmailCodeService codes, PasswordGuard guard, SensitiveWords words,
                                  SystemSettings settings, AccountAccess access) {
        this.users = users;
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
        this.captchas = captchas;
        this.codes = codes;
        this.guard = guard;
        this.words = words;
        this.settings = settings;
        this.access = access;
        this.nobody = passwords.encode("nobody");
    }

    public record Registered(Long userId, String username, String role) {
    }

    public record UserView(Long userId, String username, String role, String stamp) {
    }

    public record SignedIn(String accessToken, String tokenType, long expiresIn, UserView user) {
    }

    public boolean signUpOpen() {
        return settings.current().signUpOpen();
    }

    private void requireSignUpOpen() {
        if (!signUpOpen()) {
            throw new BusinessException("SIGN_UP_CLOSED", "现在不开放注册，请联系管理员");
        }
    }

    /** @return without a word about whether the address belongs to an account, when the code is for a new password */
    public void sendCode(Purpose purpose, String address, String captchaId, String captcha) {
        if (purpose == Purpose.REGISTER) {
            requireSignUpOpen();
        }
        captchas.check(captchaId, captcha);
        String email = EmailCodeService.normalize(address);
        boolean taken = accounts.findIdByEmail(email) != null;
        if (purpose == Purpose.REGISTER && taken) {
            throw new BusinessException("EMAIL_ALREADY_IN_USE", "这个邮箱已经注册过了，可以直接登录或找回密码");
        }
        codes.send(purpose, email, purpose == Purpose.REGISTER || taken);
    }

    @Transactional
    public Registered register(String name, String password, String address, String code) {
        requireSignUpOpen();
        String username = name.strip();
        String email = EmailCodeService.normalize(address);
        words.checkName(username);
        PasswordGuard.requireUsable(password);
        if (users.existsByUsername(username)) {
            throw new BusinessException("VALIDATION_ERROR", "用户名已存在");
        }
        codes.verify(Purpose.REGISTER, email, code);
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwords.encode(password));
        user.setRole("learner");
        user.setStatus("active");
        try {
            users.save(user);
            SystemSettings.Settings goals = settings.current();
            accounts.setGoals(user.getId(), goals.dailyTurns(), goals.dailyReviews());
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("VALIDATION_ERROR", "用户名或邮箱刚被别人注册了，请换一个");
        }
        return new Registered(user.getId(), user.getUsername(), user.getRole());
    }

    public SignedIn login(String name, String password, String captchaId, String captcha) {
        captchas.check(captchaId, captcha);
        User user = users.findByUsername(name.strip()).orElse(null);
        // The database takes "Anna" and "anna" for the same name, so an account is counted by its number.
        Object account = user == null ? name.strip().toLowerCase(Locale.ROOT) : user.getId();
        long left = guard.attempt(account);
        if (!passwords.matches(password, user == null ? nobody : user.getPasswordHash()) || user == null) {
            throw new BusinessException("LOGIN_FAILED", left > 2 ? "用户名或密码错误"
                    : left > 0 ? "用户名或密码错误，再错 " + left + " 次要等 15 分钟" : "用户名或密码错误，请 15 分钟后再试");
        }
        guard.clear(account);
        if (!"active".equals(user.getStatus())) {
            throw new BusinessException("ACCOUNT_DISABLED", "账号已停用，请联系管理员");
        }
        return new SignedIn(tokens.createToken(user.getId(), user.getUsername(), user.getRole(), user.getTokenVersion()),
                "Bearer", tokens.getExpireSeconds(), new UserView(user.getId(), user.getUsername(), user.getRole(), user.getStamp()));
    }

    /**
     * Signs the account out everywhere.
     *
     * @return the name to sign in with, which its owner may have forgotten as well
     */
    @Transactional
    public String resetPassword(String address, String code, String password) {
        String email = EmailCodeService.normalize(address);
        PasswordGuard.requireUsable(password);
        codes.verify(Purpose.RESET, email, code);
        Long id = accounts.findIdByEmail(email);
        if (id == null) {
            throw new BusinessException("CODE_WRONG", "邮箱验证码不对，或者已经过期");
        }
        int version = accounts.lockCredentials(id).tokenVersion() + 1;
        accounts.setPassword(id, passwords.encode(password), version);
        access.changed(id);
        guard.clear(id);
        return accounts.findProfile(id).username();
    }
}
