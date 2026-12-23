package com.example.Scanner.repository;

import com.example.Scanner.entity.AssetLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AssetLinkRepository extends JpaRepository<AssetLink, Long> {

    @Query("select l from AssetLink l join fetch l.assetA a join fetch l.assetB where a.scan.id = :scanId order by l.id")
    List<AssetLink> findByScanId(Long scanId);

    boolean existsByAssetAIdAndAssetBId(Long assetAId, Long assetBId);
}
