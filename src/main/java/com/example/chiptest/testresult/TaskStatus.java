package com.example.chiptest.testresult;

/**
 * 测试任务状态机：PENDING -> RUNNING -> COMPLETED / FAILED。
 */
public enum TaskStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED
}
