package com.example.chiptest.testresult;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 考点5：幂等表 + 状态机。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TestResultServiceTest {

    @Autowired
    private TestResultService service;

    @Autowired
    private TestTaskRepository taskRepository;

    private TestResultDto dto(String taskId, String machineId, String data) {
        TestResultDto d = new TestResultDto();
        d.setTaskId(taskId);
        d.setMachineId(machineId);
        d.setData(data);
        return d;
    }

    @Test
    void firstCallbackAcceptedDuplicatesIgnored() {
        String taskId = "T-" + UUID.randomUUID();
        service.startTask(taskId, "m1");

        assertThat(service.handleTestResult(dto(taskId, "m1", "{\"pass\":true}")))
                .isEqualTo(CallbackOutcome.ACCEPTED);
        // 重发回调被幂等拦截
        assertThat(service.handleTestResult(dto(taskId, "m1", "{\"pass\":false}")))
                .isEqualTo(CallbackOutcome.DUPLICATE);

        TestTask task = taskRepository.findByTaskId(taskId).orElseThrow();
        assertThat(task.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(task.getResultData()).contains("\"pass\":true"); // 未被重复回调覆盖
    }

    @Test
    void unknownTaskReturnsNotFound() {
        assertThat(service.handleTestResult(dto("missing", "m1", "x")))
                .isEqualTo(CallbackOutcome.TASK_NOT_FOUND);
    }

    @Test
    void concurrentDuplicateCallbacksAcceptExactlyOnce() {
        String taskId = "T-" + UUID.randomUUID();
        service.startTask(taskId, "m9");

        ConcurrentLinkedQueue<CallbackOutcome> outcomes = new ConcurrentLinkedQueue<>();
        var futures = IntStream.range(0, 20)
                .mapToObj(i -> CompletableFuture.runAsync(
                        () -> outcomes.add(service.handleTestResult(dto(taskId, "m9", "d" + i)))))
                .collect(Collectors.toList());
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        long accepted = outcomes.stream().filter(o -> o == CallbackOutcome.ACCEPTED).count();
        assertThat(accepted).isEqualTo(1);
    }
}
