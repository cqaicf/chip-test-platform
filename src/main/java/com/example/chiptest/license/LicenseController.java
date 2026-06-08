package com.example.chiptest.license;

import com.example.chiptest.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 考点1 对外接口：限量凭证发放。
 */
@RestController
@RequestMapping("/api/license")
@RequiredArgsConstructor
public class LicenseController {

    private final LicenseService licenseService;

    @PostMapping("/issue")
    public Result<IssueResult> issue(@RequestParam String machineId) {
        return Result.ok(licenseService.issue(machineId));
    }

    @GetMapping("/remaining")
    public Result<Long> remaining() {
        return Result.ok(licenseService.remaining());
    }
}
