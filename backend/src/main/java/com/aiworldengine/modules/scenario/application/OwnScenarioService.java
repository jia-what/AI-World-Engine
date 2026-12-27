package com.aiworldengine.modules.scenario.application;

import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.modules.ai.application.AiCalls;
import com.aiworldengine.modules.prep.application.PrepService;
import com.aiworldengine.modules.scenario.infrastructure.OwnScenarioMapper;
import com.aiworldengine.modules.scenario.infrastructure.OwnScenarioMapper.Own;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.store.ShortLivedStore;
import com.aiworldengine.shared.text.SensitiveWords;
import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Scenarios learners have written for themselves from one sentence. They are practised like any other, but stand on no
 * map and open no level. Nobody else sees them, except administrators.
 */
@Service
public class OwnScenarioService {
    private static final int MAX_KEPT = 10;
    private static final String WRITING = "writing:";
    /** Longer than the model may take, in case a server stops in the middle */
    private static final Duration LONGEST = Duration.ofMinutes(5);
    private final OwnScenarioMapper mapper;
    private final ScenarioGenerationService generator;
    private final ScenarioAdminService scenarios;
    private final PrepService preps;
    private final AiCalls calls;
    private final SystemSettings settings;
    private final SensitiveWords words;
    private final ShortLivedStore store;

    public OwnScenarioService(OwnScenarioMapper mapper, ScenarioGenerationService generator, ScenarioAdminService scenarios,
                              PrepService preps, AiCalls calls, SystemSettings settings, SensitiveWords words,
                              ShortLivedStore store) {
        this.mapper = mapper;
        this.generator = generator;
        this.scenarios = scenarios;
        this.preps = preps;
        this.calls = calls;
        this.settings = settings;
        this.words = words;
        this.store = store;
    }

    /**
     * @param open   false while administrators do not allow new ones; those that exist can still be practised
     * @param left   how many can still be written today
     * @param sample true while no model is connected, so that every sentence leads to the same example
     */
    public record Shelf(List<Own> items, int limit, boolean open, int daily, int left, boolean sample) {
    }

    public Shelf shelf() {
        long user = SecurityUtils.currentUser().getUserId();
        SystemSettings.Settings now = settings.current();
        return new Shelf(mapper.list(user), MAX_KEPT, now.ownScenarios(), now.ownDaily(),
                Math.max(0, now.ownDaily() - calls.usedToday(AiCalls.Kind.OWN, user)), generator.offline());
    }

    /** @param replaces the scenario that makes way for the new one, or null */
    public Own create(String sentence, Long replaces) {
        long user = SecurityUtils.currentUser().getUserId();
        String idea = sentence.strip();
        words.check(idea);
        Shelf shelf = shelf();
        if (!shelf.open()) {
            throw new BusinessException("OWN_SCENARIOS_CLOSED", "现在不能新建自己的情景，已有的可以照常练");
        }
        if (shelf.left() == 0) {
            throw new BusinessException("OWN_SCENARIOS_LIMIT", "今天已经写了 " + shelf.daily() + " 个情景，明天再来吧");
        }
        if (replaces != null && shelf.items().stream().noneMatch(item -> item.scenarioId() == replaces)) {
            throw new BusinessException("NOT_FOUND", "情景不存在，可能已被删除");
        }
        requireSpace(shelf.items(), replaces);
        // The first one counts as 1 and goes on; whoever counts higher has a scenario on the way.
        if (store.count(WRITING + user, LONGEST) > 1) {
            throw new BusinessException("CONFLICT", "上一个情景还在写，请稍等");
        }
        try {
            ScenarioGenerationService.Written written = generator.write(AiCalls.Kind.OWN, "", idea, null);
            long created = generator.store(() -> {
                mapper.lockUser(user);
                requireSpace(mapper.list(user), replaces);
                long id = scenarios.createOwn(written.draft(), user, idea);
                if (!written.material().isEmpty()) {
                    preps.store(id, 1, written.material());
                }
                if (replaces != null) {
                    scenarios.removeOwn(replaces, user);
                }
                return id;
            });
            return mapper.list(user).stream().filter(item -> item.scenarioId() == created).findFirst().orElseThrow();
        } finally {
            store.remove(WRITING + user);
        }
    }

    public void delete(long id) {
        scenarios.removeOwn(id, SecurityUtils.currentUser().getUserId());
    }

    private static void requireSpace(List<Own> kept, Long replaces) {
        if (replaces == null && kept.size() >= MAX_KEPT) {
            throw new BusinessException("OWN_SCENARIOS_FULL", "最多存 " + MAX_KEPT + " 个，先删掉一个不用的");
        }
    }
}
