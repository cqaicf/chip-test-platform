package com.example.chiptest.testresult;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 测试机回调上报的结果。
 */
@Data
public class TestResultDto {

    @NotBlank
    private String taskId;

    @NotBlank
    private String machineId;

    /** 关键指标数据（JSON 字符串）。 */
    private String data;
}
