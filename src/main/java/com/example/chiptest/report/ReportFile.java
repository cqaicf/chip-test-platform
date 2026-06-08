package com.example.chiptest.report;

/**
 * 生成的报表文件（文件名 + xlsx 字节）。
 */
public record ReportFile(String fileName, byte[] content) {
}
