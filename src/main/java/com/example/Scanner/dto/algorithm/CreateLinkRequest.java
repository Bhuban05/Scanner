package com.example.Scanner.dto.algorithm;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** An analyst-modelled connection between two assets of the same scan. */
public record CreateLinkRequest(@NotNull Long assetAId, @NotNull Long assetBId, @Size(max = 500) String note) {
}
