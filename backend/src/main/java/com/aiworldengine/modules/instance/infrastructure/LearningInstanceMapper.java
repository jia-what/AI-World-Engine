package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.domain.LearningStatistics;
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
    @Insert(value={"INSERT INTO learning_instances(user_id, scenario_id, scenario_version_id, level, lifecycle_status)\nVALUES(#{userId}, #{scenarioId}, #{scenarioVersionId}, #{level}, #{lifecycleStatus})\n"})
    @Options(useGeneratedKeys=true, keyProperty="id")
    public int insert(LearningInstanceEntity var1);

    @Select(value={"SELECT id, user_id AS userId, scenario_id AS scenarioId,\n       scenario_version_id AS scenarioVersionId, level, lifecycle_status AS lifecycleStatus, passed,\n       started_at AS startedAt, last_interacted_at AS lastInteractedAt,\n       completed_at AS completedAt, abandoned_at AS abandonedAt\nFROM learning_instances\nWHERE id = #{id}\nLIMIT 1\n"})
    public LearningInstanceEntity findById(Long var1);

    // All lifecycle changes and truth commits acquire this lock first.
    @Select("SELECT id, user_id AS userId, scenario_version_id AS scenarioVersionId, level, "
            + "lifecycle_status AS lifecycleStatus FROM learning_instances WHERE id = #{id} FOR UPDATE")
    LearningInstanceEntity lockById(Long id);

    @Select("""
            <script>
            SELECT li.id AS instanceId, s.title AS scenarioTitle, li.lifecycle_status AS lifecycleStatus,
                   li.last_interacted_at AS lastInteractedAt, li.started_at AS startedAt,
                   li.completed_at AS completedAt, li.passed, li.level
            FROM learning_instances li
            JOIN scenarios s ON s.id = li.scenario_id
            WHERE li.user_id = #{userId}
            <if test="status != null and status != ''">AND li.lifecycle_status = #{status}</if>
            ORDER BY COALESCE(li.last_interacted_at, li.started_at) DESC, li.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<Map<String, Object>> listByUser(
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("limit") int limit,
            @Param("offset") long offset
    );

    @Select("""
            <script>
            SELECT COUNT(*) FROM learning_instances li JOIN scenarios s ON s.id = li.scenario_id
            WHERE li.user_id = #{userId}
            <if test="status != null and status != ''">AND li.lifecycle_status = #{status}</if>
            </script>
            """)
    int countByUser(@Param("userId") Long userId, @Param("status") String status);

    @Select("""
            SELECT COUNT(*) AS totalInstances,
                   COUNT(CASE WHEN lifecycle_status = 'completed' THEN 1 END) AS completedInstances,
                   (SELECT COUNT(*) FROM sentence_corrections WHERE user_id = #{userId}) AS correctionCount
            FROM learning_instances
            WHERE user_id = #{userId}
            """)
    LearningStatistics statistics(@Param("userId") Long userId);

    @Update(value={"UPDATE learning_instances\nSET lifecycle_status = #{lifecycleStatus}\nWHERE id = #{id}\n"})
    public int updateLifecycleStatus(@Param(value="id") Long var1, @Param(value="lifecycleStatus") String var2);

    @Update(value={"UPDATE learning_instances\nSET lifecycle_status = 'completed', passed = #{passed},\n    completed_at = CURRENT_TIMESTAMP\nWHERE id = #{id}\n"})
    int markCompleted(@Param("id") Long id, @Param("passed") boolean passed);

    /** The tasks of a practice for which the learner has read the model answer. */
    @Select("SELECT DISTINCT task_label FROM interaction_hints WHERE instance_id = #{id} AND example_shown = TRUE")
    List<String> exampleTasks(Long id);

    /** Whether the learner of this practice has ever passed its scenario at the same difficulty or a higher one. */
    @Select("""
            SELECT EXISTS(SELECT 1 FROM learning_instances o JOIN learning_instances i
                ON o.user_id = i.user_id AND o.scenario_id = i.scenario_id
            WHERE i.id = #{id} AND o.passed = TRUE AND o.level >= i.level)
            """)
    boolean levelPassed(Long id);

    @Update("UPDATE learning_instances SET lifecycle_status = 'abandoned', abandoned_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int markAbandoned(Long id);

    @Update(value={"UPDATE learning_instances\nSET last_interacted_at = CURRENT_TIMESTAMP\nWHERE id = #{instanceId}\n"})
    public int touchLastInteracted(Long var1);
}

