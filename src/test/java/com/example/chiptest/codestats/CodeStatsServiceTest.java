package com.example.chiptest.codestats;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 考点2/3：并行采集 + 缓存策略。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CodeStatsServiceTest {

    @Autowired
    private CodeStatsService codeStatsService;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @BeforeEach
    void clean() {
        stringRedisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
    }

    @Test
    void parallelCollectionIsFasterThanSerial() {
        // 10 个仓库，单仓库 ~300ms：串行需 ~3s，并行应远小于此
        List<String> repos = IntStream.range(0, 10)
                .mapToObj(i -> "https://gitlab/repo-" + i)
                .collect(Collectors.toList());

        long start = System.currentTimeMillis();
        List<RepoStats> stats = codeStatsService.collectAllRepoStats(repos);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(stats).hasSize(10);
        assertThat(elapsed).isLessThan(2000L);
    }

    @Test
    void moduleRankIsCachedAfterFirstQuery() {
        long t1 = timeOf(codeStatsService::getModuleCodeRank); // 未命中，查库 ~800ms
        long t2 = timeOf(codeStatsService::getModuleCodeRank); // 命中缓存，应很快

        assertThat(t1).isGreaterThanOrEqualTo(700L);
        assertThat(t2).isLessThan(200L);
        assertThat(codeStatsService.getModuleCodeRank())
                .isSortedAccordingTo((a, b) -> Integer.compare(b.getCodeVolume(), a.getCodeVolume()));
    }

    private long timeOf(Runnable r) {
        long start = System.currentTimeMillis();
        r.run();
        return System.currentTimeMillis() - start;
    }
}
