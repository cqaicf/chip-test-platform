package com.example.chiptest.codestats;

import com.example.chiptest.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 考点2/3 对外接口：并行采集 + 看板缓存。
 */
@RestController
@RequestMapping("/api/code-stats")
@RequiredArgsConstructor
public class CodeStatsController {

    private final CodeStatsService codeStatsService;

    @PostMapping("/collect")
    public Result<List<RepoStats>> collect(@RequestBody List<String> repoUrls) {
        return Result.ok(codeStatsService.collectAllRepoStats(repoUrls));
    }

    @GetMapping("/module-rank")
    public Result<List<ModuleCodeVolume>> moduleRank() {
        return Result.ok(codeStatsService.getModuleCodeRank());
    }
}
