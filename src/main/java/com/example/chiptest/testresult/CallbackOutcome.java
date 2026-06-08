package com.example.chiptest.testresult;

/**
 * 回调处理结果枚举。
 */
public enum CallbackOutcome {
    ACCEPTED,        // 首次有效回调，已落库
    DUPLICATE,       // 幂等拦截：重复回调
    TASK_NOT_FOUND,  // 任务不存在
    INVALID_STATE    // 任务状态不允许接收结果（非 RUNNING）
}
