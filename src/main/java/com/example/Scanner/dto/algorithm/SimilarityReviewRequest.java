package com.example.Scanner.dto.algorithm;

import com.example.Scanner.entity.enums.SimilarityReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SimilarityReviewRequest(@NotNull Long findingAId, @NotNull Long findingBId,
                                      @NotNull SimilarityReviewStatus status, @Size(max = 500) String note) {
}
