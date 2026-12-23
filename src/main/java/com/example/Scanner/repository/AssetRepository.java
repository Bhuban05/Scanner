package com.example.Scanner.repository;

import com.example.Scanner.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    /** An asset found by several scans is counted once. */
    @Query("select count(distinct a.ipAddress) from Asset a")
    long countDistinctIpAddresses();

    List<Asset> findByScanIdOrderByIdAsc(Long scanId);
}
