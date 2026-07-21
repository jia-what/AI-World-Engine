package com.aiworldengine.modules.instance.infrastructure;

import com.aiworldengine.modules.instance.infrastructure.InstanceStateEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface InstanceStateMapper {
    @Insert(value={"INSERT INTO instance_states(instance_id, state_version, task_progress_json, facts_json, completion_status)\nVALUES(#{instanceId}, #{stateVersion}, CAST(#{taskProgressJson} AS JSON),\n       CAST(#{factsJson} AS JSON), #{completionStatus})\n"})
    public int insert(InstanceStateEntity var1);

    @Select(value={"SELECT instance_id AS instanceId, state_version AS stateVersion,\n       CAST(task_progress_json AS CHAR) AS taskProgressJson,\n       CAST(facts_json AS CHAR) AS factsJson,\n       completion_status AS completionStatus\nFROM instance_states\nWHERE instance_id = #{instanceId}\nLIMIT 1\n"})
    public InstanceStateEntity findByInstanceId(Long var1);

    @Update(value={"UPDATE instance_states\nSET state_version = #{stateVersion},\n    task_progress_json = CAST(#{taskProgressJson} AS JSON),\n    facts_json = CAST(#{factsJson} AS JSON),\n    completion_status = #{completionStatus}\nWHERE instance_id = #{instanceId}\n  AND state_version = #{expectedVersion}\n"})
    public int updateIfVersionMatch(@Param(value="instanceId") Long var1, @Param(value="expectedVersion") Integer var2, @Param(value="stateVersion") Integer var3, @Param(value="taskProgressJson") String var4, @Param(value="factsJson") String var5, @Param(value="completionStatus") String var6);
}

