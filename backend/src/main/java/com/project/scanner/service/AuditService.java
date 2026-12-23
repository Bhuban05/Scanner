package com.project.scanner.service;

import com.project.scanner.entity.AuditLog;
import com.project.scanner.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Records security-relevant events. Runs in its own transaction so failures are still logged. */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String username, String action, String details, String ip) {
        var log = new AuditLog();
        log.setUserId(userId);
        log.setUsername(username == null ? null : truncate(username, 50));
        log.setAction(action);
        log.setDetails(details == null ? null : truncate(details, 1000));
        log.setIpAddress(ip);
        repository.save(log);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
