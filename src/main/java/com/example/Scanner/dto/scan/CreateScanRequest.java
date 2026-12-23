package com.example.Scanner.dto.scan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** What the analyst asks to scan: a URL, hostname or IP address. */
public record CreateScanRequest(@NotBlank @Size(max = 500) String target) {
}
