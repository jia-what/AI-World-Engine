package com.aiworldengine.modules.analytics.application;

import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.AiCalls;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.AiKind;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.DayCount;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.LearnerTotals;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.MistakeKind;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.ReviewTotals;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.ScenarioStats;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.SiteTotals;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.Today;
import com.aiworldengine.modules.analytics.infrastructure.AnalyticsMapper.WeakItem;
import com.aiworldengine.modules.review.domain.Growth;
import com.aiworldengine.modules.study.application.RecommendationService;
import com.aiworldengine.modules.study.infrastructure.StudyMapper;
import com.aiworldengine.modules.study.infrastructure.StudyMapper.SkillAverage;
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
    private final AnalyticsMapper mapper;
    private final StudyMapper study;

    public AnalyticsService(AnalyticsMapper mapper, StudyMapper study) {
        this.mapper = mapper;
        this.study = study;
    }

    /** One entry per day, oldest first. Days without activity are present with zeros. */
    public record Day(LocalDate date, Map<String, Long> counts) {
    }

    /** skills: average stars of the last conversations, the same figures the recommendation goes by. */
    public record LearnerReport(LearnerTotals totals, ReviewTotals reviews, List<Day> days,
                                List<ScenarioStats> scenarios, List<WeakItem> weakItems,
                                List<SkillAverage> skills, List<MistakeKind> mistakes) {
    }

    public record SiteReport(SiteTotals totals, AiCalls aiCalls, List<AiKind> aiKinds, List<Day> days, List<ScenarioStats> scenarios) {
    }

    public LearnerReport learner(long user, int days) {
        // An item counts as mastered by the same measure that lets the plant of a word bloom.
        LocalDate since = since(days);
        return new LearnerReport(mapper.learnerTotals(user, Growth.BLOOM_DAYS), mapper.reviews(user, since),
                fill(since, days, List.of("turns", "reviews", "corrections"), mapper.learnerDays(user, since)),
                mapper.scenarios(user), mapper.weakItems(user),
                study.skills(user, RecommendationService.RECENT), mapper.mistakes(user));
    }

    /** How far the learner is with the goals of the day. */
    public Today today(long user) {
        return mapper.today(user, LocalDate.now(ZONE));
    }

    public SiteReport site(int days) {
        LocalDate since = since(days);
        return new SiteReport(mapper.siteTotals(since), mapper.aiCalls(since), mapper.aiKinds(since),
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
