package com.example.Scanner.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "ports")
@Getter
@Setter
@NoArgsConstructor
public class Port {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id")
    private Asset asset;

    @Column(name = "port_number", nullable = false)
    private int portNumber;

    @Column(nullable = false, length = 10)
    private String protocol;

    @Column(nullable = false, length = 20)
    private String state;

    @Column(name = "service_name", length = 100)
    private String serviceName;

    @Column(length = 255)
    private String product;

    @Column(length = 100)
    private String version;

    @Column(name = "extra_info", length = 255)
    private String extraInfo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
