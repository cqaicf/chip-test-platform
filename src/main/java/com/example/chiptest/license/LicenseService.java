package com.example.chiptest.license;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Arrays;

/**
 * 考点1：限量凭证安全分发。
 *
 * <p>基于 Redis 原子计数器 + Lua 脚本 + 机器指纹唯一性校验，
 * 实现每日限量、一机一证、防超发、防重复。判断/扣减/记录机器在单条 Lua
 * 中原子执行，杜绝并发超发；凭证 key 带 TTL，未使用配额次日自动回收。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LicenseService {

    private final StringRedisTemplate stringRedisTemplate;

    @Value("${chip.license.daily-quota:100}")
    private long dailyQuota;

    @Value("${chip.license.ttl-seconds:86400}")
    private long ttlSeconds;

    private final RedisScript<Long> issueScript = buildIssueScript();

    private static RedisScript<Long> buildIssueScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/issue_license.lua")));
        script.setResultType(Long.class);
        return script;
    }

    public IssueResult issue(String machineId) {
        LocalDate today = LocalDate.now();
        String remainingKey = "license:remaining:" + today;
        String machineSetKey = "license:machines:" + today;

        Long result = stringRedisTemplate.execute(
                issueScript,
                Arrays.asList(remainingKey, machineSetKey),
                machineId, String.valueOf(dailyQuota), String.valueOf(ttlSeconds));

        long code = result == null ? -2 : result;
        if (code == -1) {
            return IssueResult.duplicated();
        }
        if (code == -2) {
            return IssueResult.soldOut();
        }
        String licenseKey = generateLicenseKey(machineId, today);
        log.info("issued license {} for machine {}, remaining={}", licenseKey, machineId, code);
        return IssueResult.success(licenseKey, code);
    }

    /** 查询当日剩余配额。 */
    public long remaining() {
        String remainingKey = "license:remaining:" + LocalDate.now();
        String v = stringRedisTemplate.opsForValue().get(remainingKey);
        return v == null ? dailyQuota : Long.parseLong(v);
    }

    private String generateLicenseKey(String machineId, LocalDate day) {
        return "LIC-" + day.toString().replace("-", "") + "-"
                + Integer.toHexString(machineId.hashCode()).toUpperCase();
    }
}
