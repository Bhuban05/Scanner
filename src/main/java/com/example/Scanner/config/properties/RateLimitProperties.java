package com.example.Scanner.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Limit for /api/auth/** requests per client IP (prefix app.rate-limit).
 *
 * @param authRequestsPerWindow maximum requests allowed in one window
 * @param windowSeconds         window length in seconds
 */
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(int authRequestsPerWindow, int windowSeconds) {

    public RateLimitProperties {
        if (authRequestsPerWindow <= 0) {
            authRequestsPerWindow = 20;
        }
        if (windowSeconds <= 0) {
            windowSeconds = 60;
        }
    }
}
