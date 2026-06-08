package com.example.chiptest.codestats;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 模拟 GitLab API 客户端：每次拉取仓库统计耗时较长（IO 密集），
 * 用于演示串行 vs 并行采集的差异。生产中替换为真实 GitLab REST 调用。
 */
@Slf4j
@Component
public class GitLabClient {

    /** 模拟单仓库统计拉取耗时（默认 ~300ms）。 */
    public RepoStats fetchStats(String repoUrl) {
        sleep(300);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        RepoStats stats = new RepoStats(
                repoUrl,
                r.nextInt(5, 50),
                r.nextInt(100, 2000),
                r.nextInt(10, 800),
                r.nextInt(1, 8));
        log.debug("fetched stats for {} on thread {}", repoUrl, Thread.currentThread().getName());
        return stats;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while fetching stats", e);
        }
    }
}
