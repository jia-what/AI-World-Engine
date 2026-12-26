package com.aiworldengine.modules.scenario.application;

import com.aiworldengine.modules.scenario.infrastructure.ScenarioMapper;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.security.SecurityUtils;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ScenarioApplicationService {
    private final ScenarioMapper scenarioMapper;

    public ScenarioApplicationService(ScenarioMapper scenarioMapper) {
        this.scenarioMapper = scenarioMapper;
    }

    public Map<String, Object> listPublished() {
        List<Map<String, Object>> items = this.scenarioMapper.listPublished();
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

