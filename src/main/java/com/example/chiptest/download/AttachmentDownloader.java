package com.example.chiptest.download;

import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 考点4：PingCode 附件异步下载。
 *
 * <p>固定大小下载线程池控制并发度（避免打满带宽 / 触发服务端限流），
 * OkHttp + {@link RetryInterceptor} 自动重试，CompletableFuture.allOf 等待全部完成。
 */
@Slf4j
@Service
public class AttachmentDownloader {

    private final ExecutorService downloadExecutor;
    private final OkHttpClient httpClient;
    private final Path downloadDir;

    public AttachmentDownloader(@Qualifier("downloadExecutor") ExecutorService downloadExecutor,
                                @Value("${chip.download.dir:${java.io.tmpdir}/chip-downloads}") String dir)
            throws IOException {
        this.downloadExecutor = downloadExecutor;
        this.downloadDir = Paths.get(dir);
        Files.createDirectories(this.downloadDir);
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(new RetryInterceptor(3))
                .build();
    }

    public DownloadSummary downloadAll(List<String> fileUrls) {
        AtomicInteger success = new AtomicInteger();
        ConcurrentLinkedQueue<String> failed = new ConcurrentLinkedQueue<>();

        List<CompletableFuture<Void>> futures = fileUrls.stream()
                .map(url -> CompletableFuture
                        .runAsync(() -> downloadOne(url), downloadExecutor)
                        .thenRun(success::incrementAndGet)
                        .exceptionally(ex -> {
                            log.error("download failed: {}", url, ex);
                            failed.add(url);
                            return null;
                        }))
                .collect(Collectors.toList());

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return new DownloadSummary(fileUrls.size(), success.get(), failed.size(),
                failed.stream().sorted().collect(Collectors.toList()));
    }

    private void downloadOne(String url) {
        Request request = new Request.Builder().url(url).build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            ResponseBody body = response.body();
            byte[] bytes = body == null ? new byte[0] : body.bytes();
            Path target = downloadDir.resolve(fileName(url));
            Files.write(target, bytes);
            log.debug("downloaded {} bytes -> {} on {}", bytes.length, target,
                    Thread.currentThread().getName());
        } catch (IOException e) {
            throw new RuntimeException("failed to download " + url, e);
        }
    }

    private String fileName(String url) {
        String name = url.substring(url.lastIndexOf('/') + 1);
        if (name.isBlank()) {
            name = "attachment-" + Math.abs(url.hashCode());
        }
        int q = name.indexOf('?');
        return q > 0 ? name.substring(0, q) : name;
    }

    /** 暴露下载目录，便于测试与排障。 */
    public Path getDownloadDir() {
        return downloadDir;
    }

    /** 空汇总（无任务时）。 */
    public static DownloadSummary empty() {
        return new DownloadSummary(0, 0, 0, Collections.emptyList());
    }
}
