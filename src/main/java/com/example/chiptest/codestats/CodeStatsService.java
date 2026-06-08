package com.example.chiptest.codestats;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 考点2：CompletableFuture 并行采集多仓库数据。
 * 考点3：Redis 缓存策略（互斥锁防击穿 + 定时主动刷新）。
 */
@Slf4j
@Service
public class CodeStatsService {

    private static final String MODULE_RANK_KEY = "dashboard:module:codeRank";
    private static final String MODULE_RANK_LOCK = MODULE_RANK_KEY + ":lock";
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final GitLabClient gitLabClient;
    private final ExecutorService statsExecutor;
    private final RedisTemplate<String, Object> redisTemplate;

    public CodeStatsService(GitLabClient gitLabClient,
                            @Qualifier("statsExecutor") ExecutorService statsExecutor,
                            RedisTemplate<String, Object> redisTemplate) {
        this.gitLabClient = gitLabClient;
        this.statsExecutor = statsExecutor;
        this.redisTemplate = redisTemplate;
    }

    /**
     * 考点2：并行从多个仓库采集统计。
     * 每个仓库一个 supplyAsync 提交到线程池，join 等待全部完成；
     * 总耗时 ≈ 最慢的单仓库，而非各仓库之和。
     */
    public List<RepoStats> collectAllRepoStats(List<String> repoUrls) {
        long start = System.currentTimeMillis();
        List<CompletableFuture<RepoStats>> futures = repoUrls.stream()
                .map(url -> CompletableFuture.supplyAsync(() -> gitLabClient.fetchStats(url), statsExecutor))
                .collect(Collectors.toList());

        List<RepoStats> result = futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList());
        log.info("collected {} repos in {} ms (parallel)", result.size(), System.currentTimeMillis() - start);
        return result;
    }

    /**
     * 考点3：读看板"模块代码量排行"，缓存优先；缓存未命中时加分布式锁，
     * 仅一个线程查库回填（double-check），其余线程自旋等待，避免缓存击穿。
     */
    @SuppressWarnings("unchecked")
    public List<ModuleCodeVolume> getModuleCodeRank() {
        List<ModuleCodeVolume> cached = (List<ModuleCodeVolume>) redisTemplate.opsForValue().get(MODULE_RANK_KEY);
        if (cached != null) {
            return cached;
        }

        Boolean lockAcquired = redisTemplate.opsForValue()
                .setIfAbsent(MODULE_RANK_LOCK, "1", Duration.ofSeconds(10));
        if (Boolean.TRUE.equals(lockAcquired)) {
            try {
                cached = (List<ModuleCodeVolume>) redisTemplate.opsForValue().get(MODULE_RANK_KEY);
                if (cached != null) {
                    return cached;
                }
                List<ModuleCodeVolume> dbResult = queryModuleRankFromDb();
                redisTemplate.opsForValue().set(MODULE_RANK_KEY, dbResult, CACHE_TTL);
                return dbResult;
            } finally {
                redisTemplate.delete(MODULE_RANK_LOCK);
            }
        }

        // 未抢到锁：短暂自旋后重试读缓存
        sleep(100);
        return getModuleCodeRank();
    }

    /** 考点3：定时主动刷新缓存（生产中由 XXL-JOB 每 30 分钟触发）。 */
    @Scheduled(fixedDelay = 30 * 60 * 1000L, initialDelay = 30 * 60 * 1000L)
    public void refreshCache() {
        List<ModuleCodeVolume> fresh = queryModuleRankFromDb();
        redisTemplate.opsForValue().set(MODULE_RANK_KEY, fresh, CACHE_TTL);
        log.info("module code rank cache refreshed, {} modules", fresh.size());
    }

    /** 模拟一次较慢的聚合查询（生产中是 MyBatis-Plus 聚合 SQL）。 */
    private List<ModuleCodeVolume> queryModuleRankFromDb() {
        sleep(800);
        String[] modules = {"driver", "kernel", "dsp", "rf", "power", "bist"};
        List<ModuleCodeVolume> list = new ArrayList<>();
        for (String m : modules) {
            list.add(new ModuleCodeVolume(m, ThreadLocalRandom.current().nextInt(200, 5000)));
        }
        list.sort(Comparator.comparingInt(ModuleCodeVolume::getCodeVolume).reversed());
        return list;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
