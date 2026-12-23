package com.project.scanner.repository;

import com.project.scanner.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    /** An asset found by several scans is counted once. */
    @Query("select count(distinct a.ipAddress) from Asset a")
    long countDistinctIpAddresses();
}
