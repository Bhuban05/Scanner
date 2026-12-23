package com.example.Scanner.dto.user;

import com.example.Scanner.entity.enums.Role;

import java.time.Instant;

public record UserResponse(Long id, String username, String email, String fullName, Role role,
                           boolean enabled, Instant createdAt, Instant lastLoginAt) {
}
