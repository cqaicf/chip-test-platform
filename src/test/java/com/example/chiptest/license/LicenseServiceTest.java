package com.example.chiptest.license;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 考点1：限量凭证发放 —— 验证并发不超发、一机一证。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"chip.license.daily-quota=5"})
class LicenseServiceTest {

    @Autowired
    private LicenseService licenseService;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @BeforeEach
    void clean() {
        stringRedisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
    }

    @Test
    void shouldNotOverIssueUnderConcurrency() {
        int machines = 50;
        ConcurrentLinkedQueue<IssueResult> results = new ConcurrentLinkedQueue<>();

        List<CompletableFuture<Void>> futures = IntStream.range(0, machines)
                .mapToObj(i -> CompletableFuture.runAsync(
                        () -> results.add(licenseService.issue("machine-" + i))))
                .collect(Collectors.toList());
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        long success = results.stream().filter(IssueResult::isSuccess).count();
        long soldOut = results.stream().filter(r -> !r.isSuccess()).count();

        assertThat(success).isEqualTo(5);     // 严格等于限量，绝不超发
        assertThat(soldOut).isEqualTo(45);
        assertThat(licenseService.remaining()).isEqualTo(0);
    }

    @Test
    void sameMachineGetsOnlyOneLicense() {
        IssueResult first = licenseService.issue("mac-A");
        IssueResult second = licenseService.issue("mac-A");

        assertThat(first.isSuccess()).isTrue();
        assertThat(first.getLicenseKey()).isNotBlank();
        assertThat(second.isSuccess()).isFalse();
        assertThat(second.getReason()).contains("已领取");
    }
}
