package com.example.Scanner.security.ratelimit;

import com.example.Scanner.config.properties.RateLimitProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory fixed-window limiter: at most N requests per key in each window. */
@Component
public class FixedWindowRateLimiter implements RateLimiter {

    private static final int MAX_TRACKED_KEYS = 10_000;

    private record Window(long startMillis, int count) {
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int limit;
    private final long windowMillis;
    private final Clock clock;

    @Autowired
    public FixedWindowRateLimiter(RateLimitProperties props) {
        this(props.authRequestsPerWindow(), props.windowSeconds() * 1000L, Clock.systemUTC());
    }

    /** For tests: a fixed limit and a controllable clock. */
    FixedWindowRateLimiter(int limit, long windowMillis, Clock clock) {
        this.limit = limit;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    @Override
    public Decision tryAcquire(String key) {
        long now = clock.millis();
        if (windows.size() > MAX_TRACKED_KEYS) {
            windows.entrySet().removeIf(e -> now - e.getValue().startMillis() >= windowMillis);
        }
        Window w = windows.compute(key, (k, old) ->
                old == null || now - old.startMillis() >= windowMillis
                        ? new Window(now, 1)
                        : new Window(old.startMillis(), old.count() + 1));
        if (w.count() <= limit) {
            return Decision.allow();
        }
        return Decision.reject(Math.max(1, (w.startMillis() + windowMillis - now) / 1000));
    }
}
