package com.project.scanner.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "assets")
@Getter
@Setter
@NoArgsConstructor
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_id")
    private Scan scan;

    @Column(name = "ip_address", nullable = false, length = 64)
    private String ipAddress;

    @Column(length = 255)
    private String hostname;

    @Column(name = "host_status", length = 20)
    private String hostStatus;

    @Column(name = "os_name", length = 255)
    private String osName;

    @Column(name = "os_accuracy")
    private Integer osAccuracy;

    @Column(name = "mac_address", length = 32)
    private String macAddress;

    /** Analyst-assigned business importance, 0-100. */
    @Column(nullable = false)
    private int importance = 50;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
