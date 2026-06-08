package com.example.chiptest.download;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 考点4：并发下载 + 重试 + 结果汇总。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AttachmentDownloaderTest {

    @Autowired
    private AttachmentDownloader downloader;

    private MockWebServer server;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                String path = request.getPath() == null ? "" : request.getPath();
                if (path.startsWith("/fail")) {
                    return new MockResponse().setResponseCode(500);
                }
                return new MockResponse().setResponseCode(200).setBody("PDFDATA");
            }
        });
        server.start();
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void downloadsConcurrentlyAndReportsFailures() {
        List<String> urls = List.of(
                server.url("/ok/a.pdf").toString(),
                server.url("/ok/b.pdf").toString(),
                server.url("/ok/c.pdf").toString(),
                server.url("/fail/d.pdf").toString());

        DownloadSummary summary = downloader.downloadAll(urls);

        assertThat(summary.getTotal()).isEqualTo(4);
        assertThat(summary.getSuccess()).isEqualTo(3);
        assertThat(summary.getFailed()).isEqualTo(1);
        assertThat(summary.getFailedUrls()).hasSize(1);
        assertThat(summary.getFailedUrls().get(0)).contains("/fail/d.pdf");
    }
}
