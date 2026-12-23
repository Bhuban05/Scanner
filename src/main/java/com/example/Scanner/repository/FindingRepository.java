package com.example.Scanner.repository;

import com.example.Scanner.entity.Finding;
import com.example.Scanner.entity.enums.FindingStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface FindingRepository extends JpaRepository<Finding, Long> {

    long countByStatusNot(FindingStatus status);

    long countByScanId(Long scanId);

    /** Rows of [Severity, count] for findings not marked as false positives. */
    @Query("select f.severity, count(f) from Finding f where f.status <> :excluded group by f.severity")
    List<Object[]> countBySeverity(FindingStatus excluded);

    /** Rows of [RiskCategory (null = not yet scored), count]. */
    @Query("select f.riskCategory, count(f) from Finding f where f.status <> :excluded group by f.riskCategory")
    List<Object[]> countByRiskCategory(FindingStatus excluded);

    /** Rows of [ipAddress, hostname, total, critical, high, maxRisk]. */
    @Query("""
            select a.ipAddress, max(a.hostname), count(f),
                   sum(case when f.severity = com.example.Scanner.entity.enums.Severity.CRITICAL then 1 else 0 end),
                   sum(case when f.severity = com.example.Scanner.entity.enums.Severity.HIGH then 1 else 0 end),
                   max(f.riskScore)
            from Finding f join f.asset a
            where f.status in :statuses
            group by a.ipAddress
            order by count(f) desc, max(f.riskScore) desc
            """)
    List<Object[]> topVulnerableAssets(Collection<FindingStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"asset"})
    List<Finding> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"asset"})
    List<Finding> findByRiskScoreNotNullAndStatusInOrderByRiskScoreDesc(Collection<FindingStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"asset"})
    List<Finding> findByScanIdOrderByIdAsc(Long scanId);

    @EntityGraph(attributePaths = {"asset"})
    List<Finding> findByScanIdAndStatusInOrderByIdAsc(Long scanId, Collection<FindingStatus> statuses);

    @EntityGraph(attributePaths = {"asset"})
    List<Finding> findByStatusInOrderByIdAsc(Collection<FindingStatus> statuses, Pageable pageable);
}
