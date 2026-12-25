package com.aiworldengine.modules.analytics.application;

import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.AiCalls;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.DayCount;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.LearnerTotals;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.ReviewTotals;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.ScenarioStats;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.SiteTotals;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.WeakItem;
import com.aiworldengine.shared.error.BusinessException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    /** An item counts as mastered once it is expected to be remembered for three weeks. */
    private static final int MASTERED_STABILITY_DAYS = 21;
    private final AnalyticsMapper mapper;

    public AnalyticsService(AnalyticsMapper mapper) {
        this.mapper = mapper;
    }

    /** One entry per day, oldest first. Days without activity are present with zeros. */
    public record Day(LocalDate date, Map<String, Long> counts) {
    }

    public record LearnerReport(LearnerTotals totals, ReviewTotals reviews, List<Day> days,
                                List<ScenarioStats> scenarios, List<WeakItem> weakItems) {
    }

    public record SiteReport(SiteTotals totals, AiCalls aiCalls, List<Day> days, List<ScenarioStats> scenarios) {
    }

    public LearnerReport learner(long user, int days) {
        LocalDate since = since(days);
        return new LearnerReport(mapper.learnerTotals(user, MASTERED_STABILITY_DAYS), mapper.reviews(user, since),
                fill(since, days, List.of("turns", "reviews", "corrections"), mapper.learnerDays(user, since)),
                mapper.scenarios(user), mapper.weakItems(user));
    }

    public SiteReport site(int days) {
        LocalDate since = since(days);
        return new SiteReport(mapper.siteTotals(since), mapper.aiCalls(since),
                fill(since, days, List.of("activeUsers", "started", "aiCalls"), mapper.siteDays(since)),
                mapper.scenarios(null));
    }

    private static LocalDate since(int days) {
        if (days < 1 || days > 90) {
            throw new BusinessException("VALIDATION_ERROR", "统计天数需为 1–90");
        }
        return LocalDate.now(ZONE).minusDays(days - 1L);
    }

    private static List<Day> fill(LocalDate since, int days, List<String> kinds, List<DayCount> counts) {
        List<Day> result = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            Map<String, Long> empty = new LinkedHashMap<>();
            kinds.forEach(kind -> empty.put(kind, 0L));
            result.add(new Day(since.plusDays(i), empty));
        }
        for (DayCount count : counts) {
            int index = (int) (count.day().toEpochDay() - since.toEpochDay());
            if (index >= 0 && index < days) {
                result.get(index).counts().put(count.kind(), count.total());
            }
        }
        return result;
    }
}
