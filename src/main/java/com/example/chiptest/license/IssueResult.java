package com.example.chiptest.license;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 凭证发放结果。
 */
@Data
@AllArgsConstructor
public class IssueResult {

    private boolean success;
    private String licenseKey;
    private long remaining;
    private String reason;

    public static IssueResult success(String licenseKey, long remaining) {
        return new IssueResult(true, licenseKey, remaining, "发放成功");
    }

    public static IssueResult duplicated() {
        return new IssueResult(false, null, -1, "该机器今日已领取凭证");
    }

    public static IssueResult soldOut() {
        return new IssueResult(false, null, 0, "今日凭证已发完");
    }
}
