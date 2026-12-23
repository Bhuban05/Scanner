package com.example.Scanner.service;

import com.example.Scanner.dto.auth.AuthResponse;
import com.example.Scanner.dto.auth.LoginRequest;
import com.example.Scanner.dto.auth.RegisterRequest;

/** Registration, login and session (token) management. */
public interface AuthService {

    AuthResponse register(RegisterRequest request, String clientIp);

    AuthResponse login(LoginRequest request, String clientIp);

    AuthResponse refresh(String refreshToken, String clientIp);

    void logout(String refreshToken, String clientIp);
}
