package com.example.Scanner.repository;

import com.example.Scanner.entity.Target;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TargetRepository extends JpaRepository<Target, Long> {

    /** Targets are addressed by their normalised host name. */
    Optional<Target> findByName(String name);
}
