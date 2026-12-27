package com.aiworldengine.modules.scenario.application;

import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.SecurityUtils;
import com.aiworldengine.shared.store.ReadCache;
import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ScenarioApplicationService {
    /** The list of all published scenarios, the same for everyone. It changes with a scenario and with the map. */
    public static final String PUBLISHED = "scenarios";
    private static final Duration LIFE = Duration.ofMinutes(30);
    private static final TypeReference<List<Map<String, Object>>> TYPE = new TypeReference<>() {
    };
    private final ScenarioMapper scenarioMapper;
    private final ReadCache cache;

    public ScenarioApplicationService(ScenarioMapper scenarioMapper, ReadCache cache) {
        this.scenarioMapper = scenarioMapper;
        this.cache = cache;
    }

    public Map<String, Object> listPublished() {
        List<Map<String, Object>> items = this.cache.get(PUBLISHED, LIFE, TYPE, this.scenarioMapper::listPublished);
        LinkedHashMap<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("items", items);
        return data;
    }

    public Map<String, Object> getPublishedDetail(Long scenarioId) {
        Map<String, Object> detail = this.scenarioMapper.findPublishedDetail(scenarioId, SecurityUtils.currentUserId());
        if (detail == null || detail.isEmpty()) {
            throw new BusinessException("NOT_FOUND", "\u60c5\u666f\u4e0d\u5b58\u5728\u6216\u672a\u53d1\u5e03");
        }
        return detail;
    }
}

