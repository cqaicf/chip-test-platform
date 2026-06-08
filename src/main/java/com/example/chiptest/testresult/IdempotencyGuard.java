package com.example.chiptest.testresult;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 幂等闸门：用独立事务（REQUIRES_NEW）插入幂等记录，
 * 依赖主键/唯一约束在并发与重发下只放行一次；
 * 独立事务保证唯一冲突的回滚不污染外层业务事务。
 */
@Component
@RequiredArgsConstructor
public class IdempotencyGuard {

    private final IdempotentRecordRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean tryAcquire(String key) {
        if (repository.existsById(key)) {
            return false;
        }
        try {
            repository.saveAndFlush(new IdempotentRecord(key, IdempotentStatus.PROCESSING));
            return true;
        } catch (DataIntegrityViolationException e) {
            // 并发下另一个请求已抢先插入
            return false;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void mark(String key, IdempotentStatus status) {
        repository.findById(key).ifPresent(r -> {
            r.setStatus(status);
            repository.save(r);
        });
    }
}
