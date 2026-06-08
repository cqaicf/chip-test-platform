package com.example.chiptest.download;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 批量下载结果汇总。
 */
@Data
@AllArgsConstructor
public class DownloadSummary {
    private int total;
    private int success;
    private int failed;
    private List<String> failedUrls;
}
