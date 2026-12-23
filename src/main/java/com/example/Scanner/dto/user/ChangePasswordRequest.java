package com.example.Scanner.dto.user;

import com.example.Scanner.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(@NotBlank String currentPassword,
                                    @NotBlank @StrongPassword String newPassword) {
}
