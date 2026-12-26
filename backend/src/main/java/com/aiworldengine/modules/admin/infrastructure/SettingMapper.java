package com.aiworldengine.modules.admin.infrastructure;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SettingMapper {
    record Row(String name, String value) {
    }

    @Select("SELECT name, setting_value FROM system_settings")
    List<Row> all();

    @Insert("""
            INSERT INTO system_settings(name, setting_value) VALUES (#{name}, #{value})
            ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)
            """)
    void put(@Param("name") String name, @Param("value") String value);
}
