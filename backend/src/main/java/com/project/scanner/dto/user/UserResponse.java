package com.project.scanner.dto.user;

import com.project.scanner.entity.Role;
import com.project.scanner.entity.User;

import java.time.Instant;

public record UserResponse(Long id, String username, String email, String fullName, Role role,
                           boolean enabled, Instant createdAt, Instant lastLoginAt) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getFullName(), u.getRole(),
                u.isEnabled(), u.getCreatedAt(), u.getLastLoginAt());
    }
}
