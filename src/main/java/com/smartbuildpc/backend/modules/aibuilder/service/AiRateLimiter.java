package com.smartbuildpc.backend.modules.aibuilder.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AiRateLimiter {

    private static final long WINDOW_MILLIS = 60_000L;

    private final int maxRequestsPerMinute;
    private final Map<String, Deque<Long>> requestLogs = new ConcurrentHashMap<>();

    public AiRateLimiter(@Value("${app.ai.rate-limit-per-minute:20}") int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    public void checkRateLimit(String clientKey) {
        if (maxRequestsPerMinute <= 0) {
            return;
        }
        String key = (clientKey == null || clientKey.isBlank()) ? "unknown" : clientKey;
        long now = Instant.now().toEpochMilli();
        long cutoff = now - WINDOW_MILLIS;

        Deque<Long> timestamps = requestLogs.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                throw new BusinessException(
                        ErrorCode.TOO_MANY_REQUESTS,
                        "Bạn đã gửi quá nhiều yêu cầu AI Build PC. Vui lòng thử lại sau 1 phút."
                );
            }
            timestamps.addLast(now);
        }
    }
}
