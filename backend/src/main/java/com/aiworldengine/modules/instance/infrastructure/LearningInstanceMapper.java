package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.infrastructure.LearningInstanceEntity;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface LearningInstanceMapper {
    @Insert(value={"INSERT INTO learning_instances(user_id, scenario_id, scenario_version_id, lifecycle_status)\nVALUES(#{userId}, #{scenarioId}, #{scenarioVersionId}, #{lifecycleStatus})\n"})
    @Options(useGeneratedKeys=true, keyProperty="id")
    public int insert(LearningInstanceEntity var1);

    @Select(value={"SELECT id, user_id AS userId, scenario_id AS scenarioId,\n       scenario_version_id AS scenarioVersionId, lifecycle_status AS lifecycleStatus,\n       started_at AS startedAt, last_interacted_at AS lastInteractedAt,\n       completed_at AS completedAt, abandoned_at AS abandonedAt\nFROM learning_instances\nWHERE id = #{id}\nLIMIT 1\n"})
    public LearningInstanceEntity findById(Long var1);

    // All lifecycle changes and truth commits acquire this lock first.
    @Select("SELECT id, user_id AS userId, scenario_version_id AS scenarioVersionId, "
            + "lifecycle_status AS lifecycleStatus FROM learning_instances WHERE id = #{id} FOR UPDATE")
    LearningInstanceEntity lockById(Long id);

    @Select(value={"SELECT li.id AS instanceId, s.title AS scenarioTitle, li.lifecycle_status AS lifecycleStatus,\n       li.last_interacted_at AS lastInteractedAt, li.started_at AS startedAt\nFROM learning_instances li\nJOIN scenarios s ON s.id = li.scenario_id\nWHERE li.user_id = #{userId}\n  AND (#{status} IS NULL OR #{status} = '' OR li.lifecycle_status = #{status})\nORDER BY COALESCE(li.last_interacted_at, li.started_at) DESC\n"})
    public List<Map<String, Object>> listByUser(@Param(value="userId") Long var1, @Param(value="status") String var2);

    @Update(value={"UPDATE learning_instances\nSET lifecycle_status = #{lifecycleStatus}\nWHERE id = #{id}\n"})
    public int updateLifecycleStatus(@Param(value="id") Long var1, @Param(value="lifecycleStatus") String var2);

    @Update(value={"UPDATE learning_instances\nSET lifecycle_status = 'completed',\n    completed_at = CURRENT_TIMESTAMP\nWHERE id = #{id}\n"})
    public int markCompleted(Long var1);

    @Update(value={"UPDATE learning_instances\nSET last_interacted_at = CURRENT_TIMESTAMP\nWHERE id = #{instanceId}\n"})
    public int touchLastInteracted(Long var1);
}

