package com.example.chiptest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 芯片测试中台与研发效能数据平台 —— 核心考点示例工程入口。
 *
 * <p>该工程把简历中的 7 个核心考点抽取为可独立运行/测试的最小实现，
 * 使用 H2 内存库与内嵌 Redis，无需任何外部依赖即可 {@code mvn spring-boot:run}。
 */
@EnableScheduling
@SpringBootApplication
public class ChipTestPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChipTestPlatformApplication.class, args);
    }
}
