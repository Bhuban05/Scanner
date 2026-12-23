package com.example.Scanner.repository;

import com.example.Scanner.entity.SimilarityReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SimilarityReviewRepository extends JpaRepository<SimilarityReview, Long> {

    Optional<SimilarityReview> findByFindingLowIdAndFindingHighId(Long lowId, Long highId);

    List<SimilarityReview> findByFindingLowIdIn(Collection<Long> ids);
}
