package com.example.Scanner.security.ratelimit;

/**
 * Decides whether a caller may make another request. Swap the implementation
 * (e.g. a Redis-backed one for several servers) without changing the filter.
 */
public interface RateLimiter {

    Decision tryAcquire(String key);

    record Decision(boolean allowed, long retryAfterSeconds) {
        public static Decision allow() {
            return new Decision(true, 0);
        }

        public static Decision reject(long retryAfterSeconds) {
            return new Decision(false, retryAfterSeconds);
        }
    }
}
