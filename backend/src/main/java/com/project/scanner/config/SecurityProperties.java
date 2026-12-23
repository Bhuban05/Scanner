package com.project.scanner.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(Jwt jwt, Cors cors, RateLimit rateLimit) {

    public record Jwt(@NotBlank String secret,
                      @Min(1) long accessTokenMinutes,
                      @Min(1) long refreshTokenDays,
                      @NotBlank String issuer) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record RateLimit(@Min(1) int authRequestsPerWindow, @Min(1) int windowSeconds) {
    }
}
