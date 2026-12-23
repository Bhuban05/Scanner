package com.example.Scanner.service.impl;

import com.example.Scanner.config.properties.JwtProperties;
import com.example.Scanner.entity.RefreshToken;
import com.example.Scanner.entity.User;
import com.example.Scanner.repository.RefreshTokenRepository;
import com.example.Scanner.service.RefreshTokenService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Random 384-bit refresh tokens. Only their SHA-256 hash is stored, so a database leak
 * does not expose usable tokens.
 */
@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final Duration ttl;

    public RefreshTokenServiceImpl(RefreshTokenRepository repository, JwtProperties props) {
        this.repository = repository;
        this.ttl = Duration.ofMillis(props.refreshTokenExpiration());
    }

    @Override
    @Transactional
    public String issue(User user) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(sha256(raw));
        token.setExpiresAt(Instant.now().plus(ttl));
        repository.save(token);
        return raw;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefreshToken> find(String rawToken) {
        return repository.findByTokenHash(sha256(rawToken));
    }

    @Override
    @Transactional
    public void revoke(RefreshToken token) {
        token.setRevoked(true);
        repository.save(token);
    }

    @Override
    @Transactional
    public void revokeAll(User user) {
        repository.revokeAllForUser(user);
    }

    /** Daily clean-up of expired and revoked tokens. */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purge() {
        repository.deleteExpiredOrRevoked(Instant.now());
    }

    static String sha256(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
