package com.project.scanner.dto.auth;

import com.project.scanner.dto.user.UserResponse;

public record AuthResponse(String accessToken, String refreshToken, String tokenType,
                           long expiresIn, UserResponse user) {
}
