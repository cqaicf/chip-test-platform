package com.example.chiptest.report;

import com.example.chiptest.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 考点7 对外接口：触发并行报表生成 + 邮件发送。
 */
@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/generate")
    public Result<List<String>> generate() {
        List<ReportFile> files = reportService.generateAndSend();
        return Result.ok(files.stream().map(ReportFile::fileName).toList());
    }
}
