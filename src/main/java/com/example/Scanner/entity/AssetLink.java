package com.example.Scanner.entity;

import com.example.Scanner.entity.enums.LinkSource;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A network connection between two assets of the same scan (one edge of the topology graph). */
@Entity
@Table(name = "asset_links")
@Getter
@Setter
@NoArgsConstructor
public class AssetLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Always the asset with the smaller id. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_a_id")
    private Asset assetA;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_b_id")
    private Asset assetB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LinkSource source;

    @Column(length = 500)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
