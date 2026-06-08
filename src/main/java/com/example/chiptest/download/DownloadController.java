package com.example.chiptest.download;

import com.example.chiptest.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 考点4 对外接口：批量异步下载附件。
 */
@RestController
@RequestMapping("/api/download")
@RequiredArgsConstructor
public class DownloadController {

    private final AttachmentDownloader downloader;

    @PostMapping("/attachments")
    public Result<DownloadSummary> download(@RequestBody List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return Result.ok(AttachmentDownloader.empty());
        }
        return Result.ok(downloader.downloadAll(urls));
    }
}
