package com.example.chiptest.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 自定义线程池（对应项目中的并行数据采集 / 异步下载 / 报表生成）。
 * 显式构造 {@link ThreadPoolExecutor} 而非使用 Executors，便于控制队列与拒绝策略。
 */
@Configuration
public class ThreadPoolConfig {

    /** 数据采集线程池：IO 密集，核心线程数偏大。 */
    @Bean(name = "statsExecutor", destroyMethod = "shutdown")
    public ExecutorService statsExecutor() {
        return namedPool("stats-", 8, 16, 100);
    }

    /** 下载线程池：限制并发，避免打满带宽 / 触发服务端限流。 */
    @Bean(name = "downloadExecutor", destroyMethod = "shutdown")
    public ExecutorService downloadExecutor() {
        return namedPool("download-", 5, 5, 500);
    }

    /** 报表生成线程池：CPU + IO 混合。 */
    @Bean(name = "reportExecutor", destroyMethod = "shutdown")
    public ExecutorService reportExecutor() {
        return namedPool("report-", 4, 8, 50);
    }

    private ExecutorService namedPool(String prefix, int core, int max, int queue) {
        AtomicInteger idx = new AtomicInteger(1);
        return new ThreadPoolExecutor(
                core, max,
                60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queue),
                r -> {
                    Thread t = new Thread(r, prefix + idx.getAndIncrement());
                    t.setDaemon(true);
                    return t;
                },
                new ThreadPoolExecutor.CallerRunsPolicy());
    }
}
