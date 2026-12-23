package com.example.Scanner.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(@NotBlank @Email @Size(max = 255) String email,
                                   @Size(max = 120) String fullName) {
}
