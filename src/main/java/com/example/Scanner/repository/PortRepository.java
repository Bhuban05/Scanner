package com.example.Scanner.repository;

import com.example.Scanner.entity.Port;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PortRepository extends JpaRepository<Port, Long> {

    List<Port> findByAssetIdOrderByIdAsc(Long assetId);

    /** Open ports across every asset of one scan (asset → scan join). */
    long countByAssetScanId(Long scanId);

    /** Distinct (host, port, protocol) combinations whose last reported state is open. */
    @Query(value = """
            SELECT count(*) FROM (
                SELECT DISTINCT a.ip_address, p.port_number, p.protocol
                FROM ports p JOIN assets a ON a.id = p.asset_id
                WHERE lower(p.state) = 'open'
            ) open_ports
            """, nativeQuery = true)
    long countDistinctOpenPorts();
}
