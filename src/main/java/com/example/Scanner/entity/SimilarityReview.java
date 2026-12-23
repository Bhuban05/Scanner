package com.example.Scanner.entity;

import com.example.Scanner.entity.enums.SimilarityReviewStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Analyst decision on whether two findings are duplicates. The findings themselves are never changed. */
@Entity
@Table(name = "similarity_reviews")
@Getter
@Setter
@NoArgsConstructor
public class SimilarityReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The smaller of the two finding ids. */
    @Column(name = "finding_low_id", nullable = false)
    private Long findingLowId;

    @Column(name = "finding_high_id", nullable = false)
    private Long findingHighId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SimilarityReviewStatus status;

    @Column(length = 500)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at", nullable = false)
    private Instant reviewedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        reviewedAt = Instant.now();
    }
}
