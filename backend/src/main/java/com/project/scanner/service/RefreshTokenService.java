package com.project.scanner.service;

import com.project.scanner.config.SecurityProperties;
import com.project.scanner.entity.RefreshToken;
import com.project.scanner.entity.User;
import com.project.scanner.repository.RefreshTokenRepository;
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
 * Opaque, random refresh tokens. Only their SHA-256 hash is stored, and each one is
 * single-use: refreshing revokes the presented token and issues a new one (rotation).
 */
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final Duration ttl;

    public RefreshTokenService(RefreshTokenRepository repository, SecurityProperties props) {
        this.repository = repository;
        this.ttl = Duration.ofDays(props.jwt().refreshTokenDays());
    }

    /** Creates a token for the user and returns the raw value (shown to the client once). */
    @Transactional
    public String issue(User user) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(raw));
        token.setExpiresAt(Instant.now().plus(ttl));
        repository.save(token);
        return raw;
    }

    @Transactional
    public Optional<RefreshToken> findUsable(String raw) {
        return repository.findByTokenHash(hash(raw)).filter(RefreshToken::isUsable);
    }

    @Transactional
    public Optional<RefreshToken> find(String raw) {
        return repository.findByTokenHash(hash(raw));
    }

    @Transactional
    public void revoke(RefreshToken token) {
        token.setRevoked(true);
        repository.save(token);
    }

    @Transactional
    public void revokeAll(User user) {
        repository.revokeAllForUser(user);
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purge() {
        repository.deleteExpiredOrRevoked(Instant.now());
    }

    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
