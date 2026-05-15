package com.cloneai.apikey;

import com.cloneai.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ApiKeyRateLimiter {

    private final Map<UUID, WindowCounter> counters = new ConcurrentHashMap<>();
    private final Clock clock;

    public ApiKeyRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void check(UUID apiKeyId, int limitPerMinute) {
        long minute = Instant.now(clock).truncatedTo(ChronoUnit.MINUTES).toEpochMilli();
        counters.compute(apiKeyId, (key, current) -> {
            if (current == null || current.minuteEpoch() != minute) {
                return new WindowCounter(minute, 1);
            }
            if (current.count() >= limitPerMinute) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded");
            }
            return new WindowCounter(minute, current.count() + 1);
        });
    }

    private record WindowCounter(long minuteEpoch, int count) {
    }
}

