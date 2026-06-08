package com.example.chiptest.testresult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 考点5：长时测试结果异步回收。
 *
 * <p>测试机执行 1~6 小时后回调结果，网络重发可能导致重复回调。
 * 通过 <b>幂等表(唯一键)</b> + <b>状态机(仅 RUNNING 可接收)</b> 保证结果不重不漏、
 * 不会被重复回调覆盖。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TestResultService {

    private final TestTaskRepository taskRepository;
    private final IdempotencyGuard idempotencyGuard;

    /** 创建一个处于 RUNNING 的测试任务（模拟下发测试）。 */
    @Transactional
    public TestTask startTask(String taskId, String machineId) {
        return taskRepository.save(new TestTask(taskId, machineId, TaskStatus.RUNNING));
    }

    @Transactional
    public CallbackOutcome handleTestResult(TestResultDto dto) {
        String idempotentKey = dto.getTaskId() + "_" + dto.getMachineId();

        // 1. 幂等校验：唯一键只放行一次
        if (!idempotencyGuard.tryAcquire(idempotentKey)) {
            log.info("duplicate callback ignored: {}", idempotentKey);
            return CallbackOutcome.DUPLICATE;
        }

        // 2. 状态机校验
        TestTask task = taskRepository.findByTaskId(dto.getTaskId()).orElse(null);
        if (task == null) {
            idempotencyGuard.mark(idempotentKey, IdempotentStatus.SKIPPED);
            return CallbackOutcome.TASK_NOT_FOUND;
        }
        if (task.getStatus() != TaskStatus.RUNNING) {
            idempotencyGuard.mark(idempotentKey, IdempotentStatus.SKIPPED);
            return CallbackOutcome.INVALID_STATE;
        }

        // 3. 状态流转 + 落库
        task.setStatus(TaskStatus.COMPLETED);
        task.setResultData(dto.getData());
        taskRepository.save(task);

        idempotencyGuard.mark(idempotentKey, IdempotentStatus.SUCCESS);
        log.info("test result accepted for task {}", dto.getTaskId());
        return CallbackOutcome.ACCEPTED;
    }
}
