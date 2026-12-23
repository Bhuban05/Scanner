package com.project.scanner.repository;

import com.project.scanner.entity.Scan;
import com.project.scanner.entity.ScanStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ScanRepository extends JpaRepository<Scan, Long> {
    long countByStatus(ScanStatus status);

    List<Scan> findByCreatedAtGreaterThanEqual(Instant since);
}
