package com.example.chiptest.testresult;

import com.example.chiptest.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 考点5 对外接口：下发测试任务 + 接收测试结果回调。
 */
@RestController
@RequestMapping("/api/test")
@RequiredArgsConstructor
public class TestResultController {

    private final TestResultService testResultService;

    @PostMapping("/start")
    public Result<Long> start(@RequestParam String taskId, @RequestParam String machineId) {
        return Result.ok(testResultService.startTask(taskId, machineId).getId());
    }

    @PostMapping("/callback")
    public Result<CallbackOutcome> callback(@Valid @RequestBody TestResultDto dto) {
        CallbackOutcome outcome = testResultService.handleTestResult(dto);
        if (outcome == CallbackOutcome.ACCEPTED) {
            return Result.ok(outcome);
        }
        return new Result<>(1, outcome.name(), outcome);
    }
}
