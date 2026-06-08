package com.example.chiptest.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import redis.embedded.RedisServer;

import java.io.IOException;

/**
 * 内嵌 Redis：让示例工程无需外部 Redis 即可启动并演示 Lua/缓存等能力。
 * 生产环境对接真实 Redis 时，把 {@code embedded.redis.enabled} 置为 false 即可。
 *
 * <p>以 JVM 级单例启动，避免测试中多个 Spring 上下文重复绑定同一端口；
 * 进程退出时由 shutdown hook 统一关闭。
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "embedded.redis.enabled", havingValue = "true", matchIfMissing = true)
public class EmbeddedRedisConfig {

    private static volatile RedisServer redisServer;

    @Value("${embedded.redis.port:6390}")
    private int port;

    @PostConstruct
    public synchronized void start() throws IOException {
        if (redisServer != null && redisServer.isActive()) {
            return;
        }
        RedisServer server = RedisServer.newRedisServer()
                .port(port)
                .setting("maxmemory 64M")
                .build();
        server.start();
        redisServer = server;
        log.info("Embedded Redis started on port {}", port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (redisServer != null && redisServer.isActive()) {
                    redisServer.stop();
                    log.info("Embedded Redis stopped");
                }
            } catch (IOException e) {
                log.warn("failed to stop embedded redis: {}", e.getMessage());
            }
        }));
    }
}
