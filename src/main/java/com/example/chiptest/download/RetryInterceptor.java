package com.example.chiptest.download;

import lombok.extern.slf4j.Slf4j;
import okhttp3.Interceptor;
import okhttp3.Response;

import java.io.IOException;

/**
 * 考点4：OkHttp 拦截器实现自动重试（应对网络抖动 / 5xx）。
 */
@Slf4j
public class RetryInterceptor implements Interceptor {

    private final int maxRetries;

    public RetryInterceptor(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        IOException lastError = null;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                Response response = chain.proceed(chain.request());
                if (response.isSuccessful() || response.code() < 500) {
                    return response;
                }
                log.warn("attempt {}/{} got HTTP {} for {}", attempt, maxRetries,
                        response.code(), chain.request().url());
                response.close();
            } catch (IOException e) {
                lastError = e;
                log.warn("attempt {}/{} failed for {}: {}", attempt, maxRetries,
                        chain.request().url(), e.getMessage());
            }
            backoff(attempt);
        }
        if (lastError != null) {
            throw lastError;
        }
        throw new IOException("retries exhausted for " + chain.request().url());
    }

    private void backoff(int attempt) {
        try {
            Thread.sleep(100L * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
