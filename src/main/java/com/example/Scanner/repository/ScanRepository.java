package com.example.Scanner.repository;

import com.example.Scanner.entity.Scan;
import com.example.Scanner.entity.enums.ScanStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ScanRepository extends JpaRepository<Scan, Long> {
    long countByStatus(ScanStatus status);

    List<Scan> findByCreatedAtGreaterThanEqual(Instant since);

    /** The target is lazy; every read path needs it in the same query. */
    @EntityGraph(attributePaths = "target")
    Optional<Scan> findWithTargetById(Long id);

    @EntityGraph(attributePaths = "target")
    List<Scan> findTop20ByOrderByIdDesc();
}
