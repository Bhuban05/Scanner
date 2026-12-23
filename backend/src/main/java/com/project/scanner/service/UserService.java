package com.project.scanner.service;

import com.project.scanner.dto.user.ChangePasswordRequest;
import com.project.scanner.dto.user.UpdateProfileRequest;
import com.project.scanner.dto.user.UpdateUserRequest;
import com.project.scanner.dto.user.UserResponse;
import com.project.scanner.entity.Role;
import com.project.scanner.entity.User;
import com.project.scanner.exception.ApiException;
import com.project.scanner.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final RefreshTokenService refreshTokens;
    private final AuditService audit;

    public UserService(UserRepository users, PasswordEncoder encoder, RefreshTokenService refreshTokens,
                       AuditService audit) {
        this.users = users;
        this.encoder = encoder;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        return UserResponse.from(load(id));
    }

    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest req) {
        User user = load(id);
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        users.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw ApiException.conflict("Email is already registered");
                });
        user.setEmail(email);
        user.setFullName(req.fullName() == null || req.fullName().isBlank() ? null : req.fullName().trim());
        return UserResponse.from(user);
    }

    /** Changing the password signs the user out of every other session. */
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest req, String ip) {
        User user = load(id);
        if (!encoder.matches(req.currentPassword(), user.getPasswordHash())) {
            audit.record(id, user.getUsername(), "PASSWORD_CHANGE_FAILED", "wrong current password", ip);
            throw ApiException.badRequest("Current password is incorrect");
        }
        if (encoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("New password must differ from the current password");
        }
        user.setPasswordHash(encoder.encode(req.newPassword()));
        refreshTokens.revokeAll(user);
        audit.record(id, user.getUsername(), "PASSWORD_CHANGED", null, ip);
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> list(Pageable pageable) {
        return users.findAll(pageable).map(UserResponse::from);
    }

    @Transactional
    public UserResponse adminUpdate(Long actorId, Long targetId, UpdateUserRequest req, String ip) {
        if (actorId.equals(targetId)) {
            throw ApiException.badRequest("Administrators cannot change their own role or status");
        }
        User user = load(targetId);
        if (req.role() != null && req.role() != user.getRole()) {
            if (user.getRole() == Role.ADMIN) {
                ensureAnotherAdmin(user);
            }
            user.setRole(req.role());
        }
        if (req.enabled() != null && req.enabled() != user.isEnabled()) {
            if (!req.enabled() && user.getRole() == Role.ADMIN) {
                ensureAnotherAdmin(user);
            }
            user.setEnabled(req.enabled());
            if (!req.enabled()) {
                refreshTokens.revokeAll(user);
            }
        }
        User actor = load(actorId);
        audit.record(actorId, actor.getUsername(), "USER_UPDATED",
                "user=" + user.getUsername() + " role=" + user.getRole() + " enabled=" + user.isEnabled(), ip);
        return UserResponse.from(user);
    }

    private void ensureAnotherAdmin(User user) {
        boolean another = users.findAll().stream()
                .anyMatch(u -> u.getRole() == Role.ADMIN && u.isEnabled() && !u.getId().equals(user.getId()));
        if (!another) {
            throw ApiException.badRequest("At least one enabled administrator must remain");
        }
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
    }
}
