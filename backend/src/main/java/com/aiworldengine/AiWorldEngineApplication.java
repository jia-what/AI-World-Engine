package com.aiworldengine;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan(value={"com.aiworldengine.modules.**.infrastructure"})
public class AiWorldEngineApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiWorldEngineApplication.class, (String[])args);
    }
}

