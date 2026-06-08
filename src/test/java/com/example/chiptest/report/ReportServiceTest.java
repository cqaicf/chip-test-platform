package com.example.chiptest.report;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 考点7：多线程并行生成报表。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ReportServiceTest {

    @Autowired
    private ReportService reportService;

    @Test
    void generatesThreeXlsxReportsInParallel() {
        long start = System.currentTimeMillis();
        List<ReportFile> files = reportService.generateReports();
        long elapsed = System.currentTimeMillis() - start;

        assertThat(files).hasSize(3);
        for (ReportFile f : files) {
            assertThat(f.fileName()).endsWith(".xlsx");
            assertThat(f.content()).isNotEmpty();
            // xlsx(zip) 文件头 "PK"
            assertThat(f.content()[0]).isEqualTo((byte) 'P');
            assertThat(f.content()[1]).isEqualTo((byte) 'K');
        }
        // 三张表各 ~500ms：串行 ~1.5s，并行应明显更短
        assertThat(elapsed).isLessThan(1200L);
    }
}
