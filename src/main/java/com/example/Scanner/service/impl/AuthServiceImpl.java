package com.example.Scanner.service.impl;

import com.example.Scanner.dto.auth.AuthResponse;
import com.example.Scanner.dto.auth.LoginRequest;
import com.example.Scanner.dto.auth.RegisterRequest;
import com.example.Scanner.entity.RefreshToken;
import com.example.Scanner.entity.User;
import com.example.Scanner.entity.enums.AuditAction;
import com.example.Scanner.entity.enums.Role;
import com.example.Scanner.exception.ConflictException;
import com.example.Scanner.exception.UnauthorizedException;
import com.example.Scanner.mapper.UserMapper;
import com.example.Scanner.repository.UserRepository;
import com.example.Scanner.security.UserPrincipal;
import com.example.Scanner.security.jwt.AccessTokenIssuer;
import com.example.Scanner.service.AuditService;
import com.example.Scanner.service.AuthService;
import com.example.Scanner.service.RefreshTokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final AccessTokenIssuer tokenIssuer;
    private final RefreshTokenService refreshTokens;
    private final AuditService audit;
    private final UserMapper userMapper;

    public AuthServiceImpl(UserRepository users, PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager, AccessTokenIssuer tokenIssuer,
                           RefreshTokenService refreshTokens, AuditService audit, UserMapper userMapper) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenIssuer = tokenIssuer;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
        this.userMapper = userMapper;
    }

    /**
     * The very first account becomes ADMIN so the system can be set up; every later
     * self-registration is ANALYST and only an ADMIN can promote it.
     */
    @Override
    @Transactional
    public AuthResponse register(RegisterRequest req, String ip) {
        String username = req.username().trim();
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username is already taken");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered");
        }
        var user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(blankToNull(req.fullName()));
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(users.count() == 0 ? Role.ADMIN : Role.ANALYST);
        user.setLastLoginAt(Instant.now());
        users.save(user);
        audit.record(user.getId(), user.getUsername(), AuditAction.USER_REGISTERED, "role=" + user.getRole(), ip);
        return createSession(user);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest req, String ip) {
        String username = req.username().trim();
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, req.password()));
        } catch (AuthenticationException e) {
            audit.record(null, username, AuditAction.LOGIN_FAILED, e.getClass().getSimpleName(), ip);
            throw e;
        }
        User user = users.findByUsernameIgnoreCase(username).orElseThrow();
        user.setLastLoginAt(Instant.now());
        audit.record(user.getId(), user.getUsername(), AuditAction.LOGIN_SUCCESS, null, ip);
        return createSession(user);
    }

    /**
     * Rotates the refresh token. Presenting an already revoked token means it was probably
     * stolen, so every session of that user is revoked. noRollbackFor keeps that revocation
     * committed even though the request is rejected.
     */
    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(String rawToken, String ip) {
        RefreshToken token = refreshTokens.find(rawToken)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        User user = token.getUser();
        if (token.isRevoked()) {
            refreshTokens.revokeAll(user);
            audit.record(user.getId(), user.getUsername(), AuditAction.REFRESH_TOKEN_REUSE, "All sessions revoked", ip);
            throw new UnauthorizedException("Refresh token has been revoked");
        }
        if (!token.isUsable() || !user.isEnabled()) {
            throw new UnauthorizedException("Refresh token has expired");
        }
        refreshTokens.revoke(token);
        return createSession(user);
    }

    @Override
    @Transactional
    public void logout(String rawToken, String ip) {
        refreshTokens.find(rawToken).filter(RefreshToken::isUsable).ifPresent(token -> {
            refreshTokens.revoke(token);
            audit.record(token.getUser().getId(), token.getUser().getUsername(), AuditAction.LOGOUT, null, ip);
        });
    }

    private AuthResponse createSession(User user) {
        String accessToken = tokenIssuer.issue(UserPrincipal.from(user));
        String refreshToken = refreshTokens.issue(user);
        return new AuthResponse(accessToken, refreshToken, "Bearer", tokenIssuer.expiresInSeconds(),
                userMapper.toResponse(user));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
