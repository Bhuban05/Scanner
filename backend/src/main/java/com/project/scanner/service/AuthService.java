package com.project.scanner.service;

import com.project.scanner.dto.auth.AuthResponse;
import com.project.scanner.dto.auth.LoginRequest;
import com.project.scanner.dto.auth.RegisterRequest;
import com.project.scanner.dto.user.UserResponse;
import com.project.scanner.entity.RefreshToken;
import com.project.scanner.entity.Role;
import com.project.scanner.entity.User;
import com.project.scanner.exception.ApiException;
import com.project.scanner.repository.UserRepository;
import com.project.scanner.security.JwtService;
import com.project.scanner.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokens;
    private final AuditService audit;

    public AuthService(UserRepository users, PasswordEncoder encoder, AuthenticationManager authManager,
                       JwtService jwtService, RefreshTokenService refreshTokens, AuditService audit) {
        this.users = users;
        this.encoder = encoder;
        this.authManager = authManager;
        this.jwtService = jwtService;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
    }

    /**
     * Registers an account. The very first account becomes ADMIN so the system can be
     * bootstrapped; every later self-registration is ANALYST and only an ADMIN can promote it.
     */
    @Transactional
    public AuthResponse register(RegisterRequest req, String ip) {
        String username = req.username().trim();
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByUsernameIgnoreCase(username)) {
            throw ApiException.conflict("Username is already taken");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Email is already registered");
        }
        var user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(blankToNull(req.fullName()));
        user.setPasswordHash(encoder.encode(req.password()));
        user.setRole(users.count() == 0 ? Role.ADMIN : Role.ANALYST);
        user.setLastLoginAt(Instant.now());
        users.save(user);
        audit.record(user.getId(), user.getUsername(), "USER_REGISTERED", "role=" + user.getRole(), ip);
        return tokensFor(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req, String ip) {
        String username = req.username().trim();
        try {
            authManager.authenticate(new UsernamePasswordAuthenticationToken(username, req.password()));
        } catch (AuthenticationException e) {
            audit.record(null, username, "LOGIN_FAILED", e.getClass().getSimpleName(), ip);
            throw e;
        }
        User user = users.findByUsernameIgnoreCase(username).orElseThrow();
        user.setLastLoginAt(Instant.now());
        audit.record(user.getId(), user.getUsername(), "LOGIN_SUCCESS", null, ip);
        return tokensFor(user);
    }

    /**
     * Rotates the refresh token. Re-use of a revoked token revokes every session of that user.
     * noRollbackFor keeps that revocation committed even though the request is rejected.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refresh(String rawToken, String ip) {
        RefreshToken token = refreshTokens.find(rawToken)
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));
        User user = token.getUser();
        if (token.isRevoked()) {
            refreshTokens.revokeAll(user);
            audit.record(user.getId(), user.getUsername(), "REFRESH_TOKEN_REUSE",
                    "All sessions revoked", ip);
            throw ApiException.unauthorized("Refresh token has been revoked");
        }
        if (!token.isUsable() || !user.isEnabled()) {
            throw ApiException.unauthorized("Refresh token has expired");
        }
        refreshTokens.revoke(token);
        return tokensFor(user);
    }

    @Transactional
    public void logout(String rawToken, String ip) {
        refreshTokens.findUsable(rawToken).ifPresent(token -> {
            refreshTokens.revoke(token);
            audit.record(token.getUser().getId(), token.getUser().getUsername(), "LOGOUT", null, ip);
        });
    }

    private AuthResponse tokensFor(User user) {
        String access = jwtService.generateAccessToken(UserPrincipal.from(user));
        String refresh = refreshTokens.issue(user);
        return new AuthResponse(access, refresh, "Bearer", jwtService.accessTokenSeconds(), UserResponse.from(user));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
