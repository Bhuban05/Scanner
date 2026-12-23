package com.example.Scanner.dto.auth;

import com.example.Scanner.dto.user.UserResponse;

public record AuthResponse(String accessToken, String refreshToken, String tokenType,
                           long expiresIn, UserResponse user) {
}
