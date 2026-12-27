package com.aiworldengine.modules.ai.application;

import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.modules.ai.infrastructure.AiCallMapper;
import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.shared.error.BusinessException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Every use of the model goes through here: it is held against the daily limit, timed and written down. */
@Service
public class AiCalls {
    private static final Logger log = LoggerFactory.getLogger(AiCalls.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final AiCallMapper mapper;
    private final AiProperties properties;

    private final SystemSettings settings;

    public AiCalls(AiCallMapper mapper, AiProperties properties, SystemSettings settings) {
        this.settings = settings;
        this.mapper = mapper;
        this.properties = properties;
    }

    /** What the model was asked for */
    public enum Kind { TURN, FEEDBACK, HINT, CORRECTION, DRAFT, OWN, REVIEW }

    /** The model did answer: it says that it cannot make a conversation of what it was given. */
    public static final String UNCLEAR = "IDEA_UNCLEAR";

    /** Who asks, and in which practice. Outside of one, both numbers are null. */
    public record Caller(long userId, Long instanceId, Long turnId) {
        public static Caller of(long userId) {
            return new Caller(userId, null, null);
        }
    }

    public <T> T run(Kind kind, Caller caller, Supplier<T> call) {
        checkLimit(caller.userId());
        long started = System.currentTimeMillis();
        TokenCount.start();
        String error = "AI_FAILED";
        try {
            T answer = call.get();
            error = null;
            return answer;
        } catch (BusinessException ex) {
            error = ex.getCode();
            throw ex;
        } finally {
            record(kind, caller, (int) (System.currentTimeMillis() - started), TokenCount.stop(), error);
        }
    }

    /** How many usable answers of this kind the account got today. */
    public int usedToday(Kind kind, long user) {
        return mapper.countKind(user, kind.name().toLowerCase(Locale.ROOT), LocalDate.now(ZONE));
    }

    private void checkLimit(long user) {
        int limit;
        int used;
        try {
            limit = settings.current().aiDailyLimit();
            used = limit > 0 ? mapper.countSince(user, LocalDate.now(ZONE)) : -1;
        } catch (RuntimeException unavailable) {
            log.warn("AI calls of today could not be counted: {}", unavailable.getClass().getSimpleName());
            return;
        }
        if (used >= limit) {
            throw new BusinessException("AI_DAILY_LIMIT", "今天的 AI 次数用完了（每天 " + limit + " 次），明天再来吧");
        }
    }

    /** The log is an extra. It must not decide whether an answer is used. */
    private void record(Kind kind, Caller caller, int latency, TokenCount tokens, String error) {
        try {
            mapper.insert(new AiCallMapper.Call(caller.userId(), kind.name().toLowerCase(Locale.ROOT), caller.instanceId(),
                    caller.turnId(), properties.getProvider(), error == null || UNCLEAR.equals(error) ? "success" : "failed", latency,
                    tokens.prompt(), tokens.completion(), error));
        } catch (RuntimeException unavailable) {
            log.warn("AI call could not be written down: {}", unavailable.getClass().getSimpleName());
        }
    }
}
