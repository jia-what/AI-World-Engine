package com.aiworldengine.modules.user.application;

import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.store.ShortLivedStore;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** After five wrong passwords in a quarter of an hour, an account takes none until that time is over. */
@Component
public class PasswordGuard {
    static final String KEY = "wrong-password:";
    static final int MAX_WRONG = 5;
    private static final Duration PERIOD = Duration.ofMinutes(15);
    /** BCrypt looks at no more than this. */
    private static final int PASSWORD_BYTES = 72;
    private final ShortLivedStore store;

    public PasswordGuard(ShortLivedStore store) {
        this.store = store;
    }

    /**
     * Comes before the comparison, so that many guesses at the same moment are counted too.
     *
     * @param account the id of the account, or the name somebody typed when there is no such account
     * @return how many more may be wrong after this one
     */
    public long attempt(Object account) {
        long count = store.count(KEY + account, PERIOD);
        if (count > MAX_WRONG) {
            long minutes = store.left(KEY + account).toMinutes() + 1;
            throw new BusinessException("PASSWORD_LOCKED", "密码错了太多次，请 " + minutes + " 分钟后再试，或者用邮箱找回密码");
        }
        return MAX_WRONG - count;
    }

    /** The password was right. */
    public void clear(Object account) {
        store.remove(KEY + account);
    }

    static void requireUsable(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_BYTES) {
            throw new BusinessException("VALIDATION_ERROR", "密码太长，请少用一些汉字或符号");
        }
    }
}
