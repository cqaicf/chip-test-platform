package com.example.chiptest.testresult;

/**
 * 幂等记录处理状态。
 */
public enum IdempotentStatus {
    PROCESSING,
    SUCCESS,
    SKIPPED
}
