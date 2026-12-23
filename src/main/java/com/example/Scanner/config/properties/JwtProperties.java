package com.example.Scanner.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

/**
 * JWT settings (prefix app.jwt).
 *
 * @param privateKey             PEM file (PKCS#8) used to SIGN access tokens. Keep it secret.
 * @param publicKey              PEM file (X.509) used to VERIFY access tokens. Safe to share.
 * @param accessTokenExpiration  access token lifetime in milliseconds
 * @param refreshTokenExpiration refresh token lifetime in milliseconds
 * @param issuer                 value of the "iss" claim; tokens from any other issuer are rejected
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(Resource privateKey,
                            Resource publicKey,
                            long accessTokenExpiration,
                            long refreshTokenExpiration,
                            String issuer) {

    public JwtProperties {
        if (issuer == null || issuer.isBlank()) {
            issuer = "algo-network-scanner";
        }
        if (accessTokenExpiration <= 0) {
            accessTokenExpiration = 900_000;          // 15 minutes
        }
        if (refreshTokenExpiration <= 0) {
            refreshTokenExpiration = 604_800_000;     // 7 days
        }
    }
}
