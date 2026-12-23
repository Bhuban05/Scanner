package com.example.Scanner.dto.auth;

import com.example.Scanner.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 50)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "may contain letters, digits, dot, underscore and hyphen only")
        String username,
        @NotBlank @Email @Size(max = 255) String email,
        @Size(max = 120) String fullName,
        @NotBlank @StrongPassword String password) {
}
