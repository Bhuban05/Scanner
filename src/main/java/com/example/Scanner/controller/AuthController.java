package com.example.Scanner.controller;

import com.example.Scanner.dto.auth.AuthResponse;
import com.example.Scanner.dto.auth.LoginRequest;
import com.example.Scanner.dto.auth.RefreshRequest;
import com.example.Scanner.dto.auth.RegisterRequest;
import com.example.Scanner.security.ClientIp;
import com.example.Scanner.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
        return authService.register(req, ClientIp.of(http));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return authService.login(req, ClientIp.of(http));
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req, HttpServletRequest http) {
        return authService.refresh(req.refreshToken(), ClientIp.of(http));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest req, HttpServletRequest http) {
        authService.logout(req.refreshToken(), ClientIp.of(http));
    }
}
