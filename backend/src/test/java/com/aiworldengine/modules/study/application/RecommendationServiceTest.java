package com.aiworldengine.modules.study.application;

import com.aiworldengine.modules.study.application.StudyService.Chapter;
import com.aiworldengine.modules.study.application.StudyService.Island;
import com.aiworldengine.modules.study.application.StudyService.Step;
import com.aiworldengine.modules.study.infrastructure.StudyMapper;
import com.aiworldengine.modules.study.infrastructure.StudyMapper.ScenarioStars;
import com.aiworldengine.modules.study.infrastructure.StudyMapper.SkillAverage;
import com.aiworldengine.shared.security.AuthUserPrincipal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecommendationServiceTest {
    private final StudyService study = mock(StudyService.class);
    private final StudyMapper mapper = mock(StudyMapper.class);
    private final RecommendationService service = new RecommendationService(study, mapper);

    @BeforeEach
    void signIn() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new AuthUserPrincipal(7L, "li", "learner", null, true), null, List.of()));
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    private void map(Step... steps) {
        when(study.chapters()).thenReturn(List.of(new Chapter(1, "启程", List.of(new Island("spring", "湖畔绿野", Arrays.asList(steps))))));
    }

    private static Step step(long scenario, String status, String focus) {
        return new Step(1, 1, scenario, "情景" + scenario, "goal", status, null, false, "hotel", List.of(), null, null, List.of(), focus, null);
    }

    @Test
    void anOpenLevelForTheWeakestSkillComesFirst() {
        map(step(1, "done", "tone"), step(2, "ready", "words"), step(3, "ready", "tone"), step(4, "locked", "tone"));
        when(mapper.skills(7, RecommendationService.RECENT)).thenReturn(List.of(new SkillAverage("grammar", 3.5, 4), new SkillAverage("tone", 2.25, 4)));
        var next = service.next(null);
        assertEquals(3, next.scenarioId());
        assertEquals("tone", next.skill());
        assertTrue(next.reason().contains("得体") && next.reason().contains("2.3 星"), next.reason());
    }

    @Test
    void withoutOneThePassedLevelThatWentWorstIsRepeated() {
        map(step(1, "done", "tone"), step(2, "done", "words"), step(3, "ready", "words"), step(4, "locked", "tone"));
        when(mapper.skills(7, RecommendationService.RECENT)).thenReturn(List.of(new SkillAverage("tone", 2.5, 4)));
        // The latest conversation of a scenario counts, not an earlier one.
        when(mapper.starsByScenario(7, "tone")).thenReturn(List.of(new ScenarioStars(1, 3), new ScenarioStars(2, 2),
                new ScenarioStars(1, 1), new ScenarioStars(4, 1)));
        assertEquals(2, service.next(null).scenarioId());
        assertEquals(1, service.next(2L).scenarioId());
        when(mapper.starsByScenario(7, "tone")).thenReturn(List.of(new ScenarioStars(1, 4)));
        assertEquals(3, service.next(null).scenarioId());
    }

    @Test
    void withoutAWeaknessItIsTheNextOneOnTheWay() {
        map(step(1, "done", null), step(2, "ready", "words"), step(3, "started", null));
        when(mapper.skills(7, RecommendationService.RECENT)).thenReturn(List.of(new SkillAverage("tone", 4.5, 4)));
        assertEquals(3, service.next(null).scenarioId());
        assertNull(service.next(null).skill());
        assertEquals(2, service.next(3L).scenarioId());
        map(step(1, "done", null));
        assertNull(service.next(null));
    }
}
