package com.project.scanner.repository;

import com.project.scanner.entity.Port;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PortRepository extends JpaRepository<Port, Long> {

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
