package com.aiworldengine.modules.user.application;

import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.store.ShortLivedStore;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** Six digits by mail, which show that the address belongs to the person who types them in. */
@Service
public class EmailCodeService {
    static final String CODE = "mail-code:";
    private static final String TRIES = "mail-tries:";
    private static final String WAIT = "mail-wait:";
    private static final String DAY = "mail-day:";
    static final Duration LIFE = Duration.ofMinutes(10);
    private static final Duration PAUSE = Duration.ofSeconds(60);
    private static final int MAX_TRIES = 5;
    private static final int MAX_A_DAY = 10;

    private final SecureRandom random = new SecureRandom();
    private final ShortLivedStore store;
    private final CodeMailer mailer;

    public EmailCodeService(ShortLivedStore store, CodeMailer mailer) {
        this.store = store;
        this.mailer = mailer;
    }

    /** A code is only good for what it was asked for. */
    public enum Purpose {
        REGISTER("注册账号"), RESET("重设密码"), CHANGE("更换邮箱");

        final String label;

        Purpose(String label) {
            this.label = label;
        }
    }

    public static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** Without a picture code in front of it, one account could write to many strangers. */
    void limitSender(long user) {
        if (store.count(DAY + "by:" + user, Duration.ofDays(1)) > MAX_A_DAY) {
            throw new BusinessException("CODE_TOO_MANY", "今天发的验证码太多了，请明天再试");
        }
    }

    /**
     * @param email normalized
     * @param known false when nobody may learn that there is no such account: everything looks the same, but no mail goes out
     */
    public void send(Purpose purpose, String email, boolean known) {
        if (store.count(WAIT + email, PAUSE) > 1) {
            throw new BusinessException("CODE_TOO_SOON", "刚刚发过了，请 " + Math.max(1, store.left(WAIT + email).toSeconds()) + " 秒后再试");
        }
        if (store.count(DAY + email, Duration.ofDays(1)) > MAX_A_DAY) {
            throw new BusinessException("CODE_TOO_MANY", "这个邮箱今天收的验证码太多了，请明天再试");
        }
        String slot = slot(purpose, email);
        store.remove(TRIES + slot);
        if (!known) {
            return;
        }
        String code = "%06d".formatted(random.nextInt(1_000_000));
        store.put(CODE + slot, code, LIFE);
        try {
            // Waiting for the mail server would show whether there is an account to reset.
            mailer.send(email, purpose.label, code, purpose != Purpose.RESET);
        } catch (BusinessException ex) {
            store.remove(CODE + slot);
            store.remove(WAIT + email);
            throw ex;
        }
    }

    /** Uses the code up, so this is the last thing to check. */
    public void verify(Purpose purpose, String email, String code) {
        String slot = slot(purpose, email);
        if (store.count(TRIES + slot, LIFE) > MAX_TRIES) {
            store.remove(CODE + slot);
            throw new BusinessException("CODE_WRONG", "验证码错了太多次，请重新发送一个");
        }
        if (!code.strip().equals(store.get(CODE + slot)) || store.take(CODE + slot) == null) {
            throw new BusinessException("CODE_WRONG", "邮箱验证码不对，或者已经过期");
        }
    }

    private static String slot(Purpose purpose, String email) {
        return purpose + ":" + email;
    }
}
