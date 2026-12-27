package com.aiworldengine.modules.admin.application;

import com.aiworldengine.modules.admin.infrastructure.SettingMapper;
import com.aiworldengine.modules.admin.infrastructure.SettingMapper.Row;
import com.aiworldengine.shared.store.ReadCache;
import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What an administrator can change while the system runs. A setting that was never touched has no row and follows the
 * configuration file. Keys and passwords are not settings: they stay in the local configuration.
 */
@Service
public class SystemSettings {
    private static final String AI_LIMIT = "aiDailyLimit";
    private static final String SIGN_UP = "signUpOpen";
    private static final String TURNS = "dailyTurns";
    private static final String REVIEWS = "dailyReviews";
    private static final String OWN = "ownScenarios";
    private static final String OWN_DAILY = "ownDaily";
    private static final Duration LIFE = Duration.ofMinutes(10);
    private static final TypeReference<Settings> TYPE = new TypeReference<>() {
    };
    private final SettingMapper mapper;
    private final ReadCache cache;
    private final AdminLogs logs;
    private final int configuredLimit;

    public SystemSettings(SettingMapper mapper, AdminLogs logs, ReadCache cache,
                          @Value("${app.ai.daily-limit:200}") int configuredLimit) {
        this.cache = cache;
        this.mapper = mapper;
        this.logs = logs;
        this.configuredLimit = configuredLimit;
    }

    /**
     * @param aiDailyLimit calls each account may make in a day, 0 for no limit
     * @param dailyTurns   goals a new account starts with
     * @param ownScenarios whether learners may have scenarios written for themselves
     * @param ownDaily     how many of them in a day
     */
    public record Settings(
            @NotNull(message = "请填写每天的 AI 次数") @Min(value = 0, message = "AI 次数需为 0–10000")
            @Max(value = 10000, message = "AI 次数需为 0–10000") Integer aiDailyLimit,
            @NotNull(message = "请选择是否开放注册") Boolean signUpOpen,
            @NotNull(message = "请填写对话目标") @Min(value = 1, message = "对话目标需为 1–100 轮")
            @Max(value = 100, message = "对话目标需为 1–100 轮") Integer dailyTurns,
            @NotNull(message = "请填写复习目标") @Min(value = 1, message = "复习目标需为 1–100 项")
            @Max(value = 100, message = "复习目标需为 1–100 项") Integer dailyReviews,
            @NotNull(message = "请选择能不能自建情景") Boolean ownScenarios,
            @NotNull(message = "请填写每天能写几个情景") @Min(value = 1, message = "每天能写 1–20 个情景")
            @Max(value = 20, message = "每天能写 1–20 个情景") Integer ownDaily
    ) {
    }

    /** A change counts at once: saving drops the copy. */
    public Settings current() {
        return cache.get("settings", LIFE, TYPE, this::stored);
    }

    private Settings stored() {
        Map<String, String> stored = mapper.all().stream().collect(Collectors.toMap(Row::name, Row::value));
        return new Settings(Integer.valueOf(stored.getOrDefault(AI_LIMIT, String.valueOf(configuredLimit))),
                Boolean.valueOf(stored.getOrDefault(SIGN_UP, "true")),
                Integer.valueOf(stored.getOrDefault(TURNS, "10")), Integer.valueOf(stored.getOrDefault(REVIEWS, "15")),
                Boolean.valueOf(stored.getOrDefault(OWN, "true")), Integer.valueOf(stored.getOrDefault(OWN_DAILY, "3")));
    }

    @Transactional
    public Settings save(Settings next) {
        Settings before = stored();
        List<String> changes = new ArrayList<>();
        put(changes, AI_LIMIT, "每天的 AI 次数", before.aiDailyLimit(), next.aiDailyLimit(), "");
        put(changes, SIGN_UP, "注册", before.signUpOpen(), next.signUpOpen(), next.signUpOpen() ? "开放" : "关闭");
        put(changes, TURNS, "默认对话目标", before.dailyTurns(), next.dailyTurns(), "");
        put(changes, REVIEWS, "默认复习目标", before.dailyReviews(), next.dailyReviews(), "");
        put(changes, OWN, "自建情景", before.ownScenarios(), next.ownScenarios(), next.ownScenarios() ? "开放" : "关闭");
        put(changes, OWN_DAILY, "每天自建", before.ownDaily(), next.ownDaily(), "");
        if (!changes.isEmpty()) {
            cache.drop("settings");
            logs.write(AdminLogs.Action.SETTINGS_EDIT, "系统设置", String.join("；", changes));
        }
        return next;
    }

    /** @param words how the new value reads, empty to show the old and the new one */
    private void put(List<String> changes, String name, String label, Object before, Object next, String words) {
        if (!Objects.equals(before, next)) {
            mapper.put(name, next.toString());
            changes.add(label + " " + (words.isEmpty() ? before + " → " + next : words));
        }
    }
}
