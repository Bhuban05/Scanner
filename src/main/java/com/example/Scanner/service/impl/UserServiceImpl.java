package com.example.Scanner.service.impl;

import com.example.Scanner.dto.user.ChangePasswordRequest;
import com.example.Scanner.dto.user.UpdateProfileRequest;
import com.example.Scanner.dto.user.UserResponse;
import com.example.Scanner.entity.User;
import com.example.Scanner.entity.enums.AuditAction;
import com.example.Scanner.exception.BadRequestException;
import com.example.Scanner.exception.ConflictException;
import com.example.Scanner.exception.ResourceNotFoundException;
import com.example.Scanner.mapper.UserMapper;
import com.example.Scanner.repository.UserRepository;
import com.example.Scanner.service.AuditService;
import com.example.Scanner.service.RefreshTokenService;
import com.example.Scanner.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokens;
    private final AuditService audit;
    private final UserMapper userMapper;

    public UserServiceImpl(UserRepository users, PasswordEncoder passwordEncoder,
                           RefreshTokenService refreshTokens, AuditService audit, UserMapper userMapper) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return userMapper.toResponse(load(userId));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User user = load(userId);
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        users.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(userId))
                .ifPresent(other -> {
                    throw new ConflictException("Email is already registered");
                });
        user.setEmail(email);
        user.setFullName(req.fullName() == null || req.fullName().isBlank() ? null : req.fullName().trim());
        return userMapper.toResponse(user);
    }

    /** Changing the password signs the user out of every other session. */
    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req, String ip) {
        User user = load(userId);
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            audit.record(userId, user.getUsername(), AuditAction.PASSWORD_CHANGE_FAILED, "wrong current password", ip);
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must differ from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        refreshTokens.revokeAll(user);
        audit.record(userId, user.getUsername(), AuditAction.PASSWORD_CHANGED, null, ip);
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User"));
    }
}
