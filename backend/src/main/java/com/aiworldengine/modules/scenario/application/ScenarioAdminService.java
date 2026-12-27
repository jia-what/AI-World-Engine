package com.aiworldengine.modules.scenario.application;

import com.aiworldengine.modules.admin.application.AdminLogs;
import com.aiworldengine.modules.scenario.application.ScenarioDraft.Task;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper.StoredScenario;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.store.ReadCache;
import jakarta.validation.Validator;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScenarioAdminService {
    private static final int PAGE_SIZE = 20;
    private static final String REMOVED = "removed";
    private final AdminScenarioMapper mapper;
    private final ScenarioRules rules;
    private final Validator validator;
    private final AdminLogs logs;
    private final ReadCache cache;

    public ScenarioAdminService(AdminScenarioMapper mapper, JsonSupport json, Validator validator, AdminLogs logs, ReadCache cache) {
        this.mapper = mapper;
        this.logs = logs;
        this.cache = cache;
        this.rules = new ScenarioRules(json);
        this.validator = validator;
    }

    /** The counts cover every status, so that each filter can show its own number. */
    public ScenarioPage list(int page, String status, String keyword) {
        if (page < 1) {
            throw new BusinessException("VALIDATION_ERROR", "页码必须为正整数");
        }
        String text = keyword == null || keyword.isBlank() ? null : keyword.strip();
        return new ScenarioPage(mapper.list(status, text, PAGE_SIZE, (page - 1L) * PAGE_SIZE), mapper.count(text), PAGE_SIZE);
    }

    public ScenarioDetails detail(Long id) {
        StoredScenario stored = requireDetails(id);
        return new ScenarioDetails(stored.scenarioId(), stored.publishStatus(), stored.versionNumber(), asDraft(stored),
                stored.owner(), stored.idea());
    }

    @Transactional
    public ScenarioDetails create(ScenarioDraft draft) {
        return create(draft, "custom-");
    }

    /** The code prefix is what marks a scenario as generated in the administrator's list. */
    @Transactional
    public ScenarioDetails createGenerated(ScenarioDraft draft) {
        return create(draft, "ai-");
    }

    /** Ready to practise, but for this learner only. It is not the work of an administrator, so it is not in their log. */
    @Transactional
    public long createOwn(ScenarioDraft draft, long owner, String idea) {
        long id = insert(draft, "own-");
        mapper.giveTo(id, owner, idea);
        return id;
    }

    private ScenarioDetails create(ScenarioDraft input, String codePrefix) {
        long id = insert(input, codePrefix);
        logs.write(AdminLogs.Action.SCENARIO_CREATE, input.title(), "ai-".equals(codePrefix) ? "由 AI 起草" : null);
        return detail(id);
    }

    private long insert(ScenarioDraft input, String codePrefix) {
        validateSettings(input);
        ScenarioDraft draft = input.place() == null ? input.at(leastUsedPlace()) : input;
        Map<String, Object> row = new HashMap<>(Map.of("code", codePrefix + UUID.randomUUID(),
                "draft", draft, "createdBy", SecurityUtils.currentUser().getUserId()));
        mapper.insertScenario(row);
        Long id = ((Number) row.get("id")).longValue();
        saveVersion(id, 1, draft, null);
        return id;
    }

    /** Neighbouring new scenarios get different houses. The choice is stored, so a house never changes by itself. */
    private String leastUsedPlace() {
        List<String> used = mapper.places();
        return ScenarioDraft.COMMON_PLACES.stream()
                .min(Comparator.comparingInt(place -> Collections.frequency(used, place))).orElseThrow();
    }

    @Transactional
    public ScenarioDetails edit(Long id, ScenarioDraft draft) {
        validateSettings(draft);
        var current = mapper.lock(id);
        if (current == null) {
            throw new BusinessException("NOT_FOUND", "情景不存在");
        }
        if (current.ownerId() != null) {
            throw new BusinessException("SCENARIO_PRIVATE", "学习者自建的情景只能查看和下架");
        }
        if (draft.versionId() == null || !Objects.equals(draft.versionId(), current.versionId())) {
            throw new BusinessException("SCENARIO_VERSION_CHANGED", "情景已更新，请重新打开再编辑");
        }
        StoredScenario stored = requireDetails(id);
        saveVersion(id, stored.versionNumber() + 1, draft.place() == null ? draft.at(stored.place()) : draft, stored);
        cache.drop(ScenarioApplicationService.PUBLISHED);
        logs.write(AdminLogs.Action.SCENARIO_EDIT, draft.title(), "第 " + (stored.versionNumber() + 1) + " 版");
        return detail(id);
    }

    @Transactional
    public ScenarioDetails setStatus(Long id, String status) {
        var current = mapper.lock(id);
        if (current == null || REMOVED.equals(current.publishStatus())) {
            throw new BusinessException("NOT_FOUND", "情景不存在，可能已被删除");
        }
        if ("published".equals(status)) {
            ScenarioDraft draft = asDraft(requireDetails(id));
            if (!validator.validate(draft).isEmpty()) {
                throw new BusinessException("SCENARIO_CONFIG_INVALID", "请先保存完整的情景信息");
            }
            validateSettings(draft);
        }
        mapper.setStatus(id, status);
        cache.drop(ScenarioApplicationService.PUBLISHED);
        ScenarioDetails result = detail(id);
        logs.write("published".equals(status) ? AdminLogs.Action.SCENARIO_PUBLISH : AdminLogs.Action.SCENARIO_ARCHIVE,
                result.draft().title(), null);
        return result;
    }

    /** Only a draft that nobody has seen or practised. Anything else is taken down instead, which keeps its history. */
    @Transactional
    public void deleteDraft(Long id) {
        if (mapper.lock(id) == null) {
            throw new BusinessException("NOT_FOUND", "情景不存在，可能已被删除");
        }
        AdminScenarioMapper.Leavable draft = mapper.leavable(id);
        if (!"draft".equals(draft.publishStatus()) || draft.practices() > 0 || draft.onMap()) {
            throw new BusinessException("SCENARIO_IN_USE", "只能删除从没发布过、也没人练过的草稿。用过的情景可以下架");
        }
        erase(id);
        logs.write(AdminLogs.Action.SCENARIO_DELETE, draft.title(), null);
    }

    /** What the learner no longer wants. Practices keep their scenario, so then it is only out of sight. */
    @Transactional
    public void removeOwn(long id, long owner) {
        AdminScenarioMapper.LockedScenario current = mapper.lock(id);
        if (current == null || current.ownerId() == null || current.ownerId() != owner || REMOVED.equals(current.publishStatus())) {
            throw new BusinessException("NOT_FOUND", "情景不存在，可能已被删除");
        }
        if (mapper.leavable(id).practices() > 0) {
            mapper.setStatus(id, REMOVED);
        } else {
            erase(id);
        }
    }

    private void erase(Long id) {
        mapper.deletePrepItems(id);
        mapper.deletePrep(id);
        mapper.forgetVersion(id);
        mapper.deleteVersions(id);
        mapper.deleteScenario(id);
    }

    private void saveVersion(Long id, int number, ScenarioDraft draft, StoredScenario previous) {
        ScenarioRules.Stored stored = rules.store(draft, previous == null ? null : columns(previous));
        Map<String, Object> row = new HashMap<>(Map.of(
                "scenarioId", id, "versionNo", number, "draft", draft, "rules", stored.rules(),
                "initialState", stored.initialState(), "completionRules", stored.completionRules()
        ));
        row.put("feedbackPolicy", previous == null ? null : previous.feedbackPolicy());
        mapper.insertVersion(row);
        mapper.useVersion(id, ((Number) row.get("id")).longValue(), draft);
    }

    private StoredScenario requireDetails(Long id) {
        StoredScenario result = mapper.detail(id);
        if (result == null) {
            throw new BusinessException("NOT_FOUND", "情景或情景版本不存在");
        }
        return result;
    }

    private ScenarioDraft asDraft(StoredScenario scenario) {
        ScenarioRules.Stored stored = columns(scenario);
        return new ScenarioDraft(scenario.versionId(), scenario.title(), scenario.summary(), scenario.difficulty(),
                scenario.topic(), scenario.background(), scenario.learnerRole(), scenario.aiRole(),
                scenario.communicationGoal(), rules.openings(stored, scenario.difficulty(), scenario.openingText()),
                rules.boundary(stored), rules.surprises(stored), rules.tasks(stored), scenario.place(),
                scenario.focus(), scenario.room());
    }

    private static ScenarioRules.Stored columns(StoredScenario scenario) {
        return new ScenarioRules.Stored(scenario.rules(), scenario.initialState(), scenario.completionRules());
    }

    /** What concerns more than one field. The rest is checked by the annotations of the draft. */
    private static void validateSettings(ScenarioDraft draft) {
        if (draft.openingText() == null || draft.openingText().isBlank()) {
            throw invalid("请填写建议难度 " + draft.difficulty() + " 的开场白");
        }
        if (draft.tasks().stream().allMatch(Task::optional)) {
            throw invalid("至少要有一个必做任务");
        }
    }

    private static BusinessException invalid(String message) {
        return new BusinessException("SCENARIO_CONFIG_INVALID", message);
    }

    public record ScenarioPage(List<AdminScenarioMapper.ScenarioSummary> items,
                               AdminScenarioMapper.ScenarioCounts counts, int size) {
    }

    /** owner, idea: only for a scenario that a learner had written, and only to look at */
    public record ScenarioDetails(Long scenarioId, String publishStatus, int versionNumber, ScenarioDraft draft,
                                  String owner, String idea) {
    }
}
