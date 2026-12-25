package com.aiworldengine.modules.scenario.application;

import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper;
import com.aiworldengine.modules.scenario.infrastructure.AdminScenarioMapper.StoredScenario;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.security.SecurityUtils;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Validator;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScenarioAdminService {
    private static final int PAGE_SIZE = 20;
    private final AdminScenarioMapper mapper;
    private final JsonSupport json;
    private final Validator validator;

    public ScenarioAdminService(AdminScenarioMapper mapper, JsonSupport json, Validator validator) {
        this.mapper = mapper;
        this.json = json;
        this.validator = validator;
    }

    public ScenarioPage list(int page) {
        if (page < 1) {
            throw new BusinessException("VALIDATION_ERROR", "页码必须为正整数");
        }
        List<AdminScenarioMapper.ScenarioSummary> rows = mapper.list(PAGE_SIZE + 1, (page - 1L) * PAGE_SIZE);
        boolean hasMore = rows.size() > PAGE_SIZE;
        return new ScenarioPage(hasMore ? List.copyOf(rows.subList(0, PAGE_SIZE)) : rows, hasMore);
    }

    public ScenarioDetails detail(Long id) {
        StoredScenario stored = requireDetails(id);
        return new ScenarioDetails(stored.scenarioId(), stored.publishStatus(), stored.versionNumber(), asDraft(stored));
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

    private ScenarioDetails create(ScenarioDraft input, String codePrefix) {
        validateSettings(input);
        ScenarioDraft draft = input.place() == null ? input.at(leastUsedPlace()) : input;
        Map<String, Object> row = new HashMap<>(Map.of("code", codePrefix + UUID.randomUUID(),
                "draft", draft, "createdBy", SecurityUtils.currentUser().getUserId()));
        mapper.insertScenario(row);
        Long id = ((Number) row.get("id")).longValue();
        saveVersion(id, 1, draft, null);
        return detail(id);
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
        if (draft.versionId() == null || !Objects.equals(draft.versionId(), current.versionId())) {
            throw new BusinessException("SCENARIO_VERSION_CHANGED", "情景已更新，请重新打开再编辑");
        }
        StoredScenario stored = requireDetails(id);
        saveVersion(id, stored.versionNumber() + 1, draft.place() == null ? draft.at(stored.place()) : draft,
                stored.feedbackPolicy());
        return detail(id);
    }

    @Transactional
    public ScenarioDetails setStatus(Long id, String status) {
        var current = mapper.lock(id);
        if (current == null) {
            throw new BusinessException("NOT_FOUND", "情景不存在");
        }
        if ("published".equals(status)) {
            ScenarioDraft draft = asDraft(requireDetails(id));
            if (!validator.validate(draft).isEmpty()) {
                throw new BusinessException("SCENARIO_CONFIG_INVALID", "请先保存完整的情景信息");
            }
            validateSettings(draft);
        }
        mapper.setStatus(id, status);
        return detail(id);
    }

    private void saveVersion(Long id, int number, ScenarioDraft draft, String feedbackPolicy) {
        Map<String, Object> row = new HashMap<>(Map.of(
                "scenarioId", id, "versionNo", number, "draft", draft, "rules", json.write(draft.rules()),
                "initialState", json.write(draft.initialState()), "completionRules", json.write(draft.completionRules())
        ));
        row.put("feedbackPolicy", feedbackPolicy);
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
        return new ScenarioDraft(scenario.versionId(), scenario.title(), scenario.summary(), scenario.difficulty(),
                scenario.topic(), scenario.background(), scenario.learnerRole(), scenario.aiRole(),
                scenario.communicationGoal(), scenario.openingText(), json.readTree(scenario.rules()),
                json.readTree(scenario.initialState()), json.readTree(scenario.completionRules()),
                scenario.place());
    }

    private void validateSettings(ScenarioDraft draft) {
        requireJsonObject(draft.rules(), "规则");
        requireJsonObject(draft.initialState(), "初始状态");
        requireJsonObject(draft.completionRules(), "完成条件");
        JsonNode taskProgress = draft.initialState().path("taskProgress");
        if (!taskProgress.isObject() || taskProgress.isEmpty() || taskProgress.size() > 20
                || !draft.initialState().path("facts").isObject()
                || !"in_progress".equals(draft.initialState().path("completionStatus").asText())) {
            throw invalid("初始状态需包含 1–20 项任务、facts 对象和 in_progress 状态");
        }
        taskProgress.fields().forEachRemaining(field -> {
            if (!field.getKey().matches("[A-Za-z][A-Za-z0-9_]{0,63}")
                    || !field.getValue().isBoolean() || field.getValue().asBoolean()) {
                throw invalid("任务编号须以字母开头，初始任务值须为 false");
            }
        });
        JsonNode labels = draft.rules().get("taskLabels");
        if (labels != null) {
            if (!labels.isArray()) {
                throw invalid("任务名称须为数组，按显示顺序排列");
            }
            Set<String> named = new HashSet<>();
            for (JsonNode item : labels) {
                String key = item.path("key").asText();
                JsonNode label = item.path("label");
                if (!taskProgress.has(key) || !named.add(key) || !label.isTextual()
                        || label.asText().isBlank() || label.asText().length() > 40) {
                    throw invalid("每项任务名称须对应一个不重复的已有任务编号，且为 1–40 字符的文本");
                }
            }
        }
        JsonNode examples = draft.rules().get("taskExamples");
        if (examples != null) {
            if (!examples.isObject()) {
                throw invalid("提示例句须为对象，按任务编号填写英文例句");
            }
            examples.fields().forEachRemaining(field -> {
                JsonNode example = field.getValue();
                if (!taskProgress.has(field.getKey()) || !example.isTextual()
                        || example.asText().isBlank() || example.asText().length() > 300) {
                    throw invalid("提示例句须对应已有任务编号，且为 1–300 字符的文本");
                }
            });
        }
        JsonNode flags = draft.completionRules().path("requiredFlags");
        if (!flags.isArray() || flags.isEmpty()) {
            throw invalid("完成条件至少需要一个任务编号");
        }
        Set<String> required = new HashSet<>();
        for (JsonNode flag : flags) {
            if (!flag.isTextual() || !taskProgress.has(flag.asText()) || !required.add(flag.asText())) {
                throw invalid("完成条件中的任务编号必须存在且不可重复");
            }
        }
        JsonNode extra = draft.completionRules().get("maxExtraTurns");
        if (extra != null && (!extra.isIntegralNumber() || !extra.canConvertToInt()
                || extra.intValue() < 0 || extra.intValue() > 10)) {
            throw invalid("补充对话轮数需为 0–10 的整数");
        }
        JsonNode demo = draft.rules().get("demoKeywords");
        if (demo != null) {
            validateDemoKeywords(demo, required);
        }
    }

    private void validateDemoKeywords(JsonNode demo, Set<String> required) {
        if (!demo.isObject() || !required.stream().allMatch(demo::has)) {
            throw invalid("模拟关键词需为每项必做任务提供一个数组");
        }
        demo.fields().forEachRemaining(field -> {
            JsonNode words = field.getValue();
            if (!required.contains(field.getKey()) || !words.isArray() || words.isEmpty() || words.size() > 15) {
                throw invalid("模拟关键词须对应必做任务，每项 1–15 个");
            }
            for (JsonNode word : words) {
                if (!word.isTextual() || word.asText().isBlank() || word.asText().length() > 80) {
                    throw invalid("模拟关键词须为不超过 80 字符的文本");
                }
            }
        });
    }

    private static void requireJsonObject(JsonNode node, String name) {
        if (node == null || !node.isObject() || node.toString().length() > 8000) {
            throw invalid(name + "须为不超过 8000 字符的 JSON 对象");
        }
    }

    private static BusinessException invalid(String message) {
        return new BusinessException("SCENARIO_CONFIG_INVALID", message);
    }

    public record ScenarioPage(List<AdminScenarioMapper.ScenarioSummary> items, boolean hasMore) {
    }

    public record ScenarioDetails(Long scenarioId, String publishStatus, int versionNumber, ScenarioDraft draft) {
    }
}
