package com.aiworldengine.modules.study.application;

import com.aiworldengine.modules.correction.domain.Skill;
import com.aiworldengine.modules.study.application.StudyService.Step;
import com.aiworldengine.modules.study.infrastructure.StudyMapper;
import com.aiworldengine.modules.study.infrastructure.StudyMapper.SkillAverage;
import com.aiworldengine.shared.security.SecurityUtils;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Chooses the next level by what the learner does worst. Fixed rules, so every suggestion can say why. */
@Service
public class RecommendationService {
    /** Older conversations say little about what the learner can do today. */
    public static final int RECENT = 10;
    /** From here on nothing counts as a weakness. */
    private static final double GOOD = 4.5;
    /** A passed level is worth repeating up to this many stars. */
    private static final int REPEAT_UP_TO = 3;

    private final StudyService study;
    private final StudyMapper mapper;

    public RecommendationService(StudyService study, StudyMapper mapper) {
        this.study = study;
        this.mapper = mapper;
    }

    /**
     * @param skill  the weakness it is meant for, or null when it is simply the next one on the way
     * @param reason one sentence for the learner
     */
    public record Recommendation(long scenarioId, String title, String place, String island, String skill, String reason) {
    }

    private record Place(Step step, String island) {
        boolean open() {
            return "ready".equals(step.status()) || "started".equals(step.status());
        }
    }

    /**
     * @param except the scenario the learner has just finished, or null
     * @return null when there is nothing left to suggest
     */
    public Recommendation next(Long except) {
        long user = SecurityUtils.currentUser().getUserId();
        List<Place> places = study.chapters().stream().flatMap(chapter -> chapter.islands().stream())
                .flatMap(island -> island.steps().stream().map(step -> new Place(step, island.title())))
                .filter(place -> !"locked".equals(place.step().status()) && !Long.valueOf(place.step().scenarioId()).equals(except))
                .toList();
        SkillAverage weakest = mapper.skills(user, RECENT).stream().min(Comparator.comparingDouble(SkillAverage::average))
                .filter(skill -> skill.average() < GOOD).orElse(null);
        if (weakest != null) {
            Skill skill = Skill.valueOf(weakest.skill().toUpperCase(Locale.ROOT));
            // A new level that trains it comes first, then a passed one that went badly.
            for (Place place : places) {
                if (place.open() && skill.key().equals(place.step().focus())) {
                    return at(place, skill, "你最近的“" + skill.label() + "”平均 " + stars(weakest.average())
                            + " 星，是四项里最低的，这一关正好多练它。");
                }
            }
            Map<Long, Integer> last = new LinkedHashMap<>();
            mapper.starsByScenario(user, skill.key()).forEach(row -> last.putIfAbsent(row.scenarioId(), row.stars()));
            Place worst = places.stream().filter(place -> last.getOrDefault(place.step().scenarioId(), 5) <= REPEAT_UP_TO)
                    .min(Comparator.comparingInt(place -> last.get(place.step().scenarioId()))).orElse(null);
            if (worst != null) {
                return at(worst, skill, "上次在这里“" + skill.label() + "”只有 " + last.get(worst.step().scenarioId())
                        + " 星，再练一次，把它提上去。");
            }
        }
        return places.stream().filter(Place::open)
                .min(Comparator.comparing(place -> !"started".equals(place.step().status())))
                .map(place -> at(place, null, "started".equals(place.step().status())
                        ? "这一关还没聊完，可以接着练。" : "沿着地图往前，这是下一个还没过的关。"))
                .orElse(null);
    }

    private static Recommendation at(Place place, Skill skill, String reason) {
        return new Recommendation(place.step().scenarioId(), place.step().title(), place.step().place(), place.island(),
                skill == null ? null : skill.key(), reason);
    }

    private static String stars(double average) {
        return String.format(Locale.ROOT, "%.1f", average);
    }
}
