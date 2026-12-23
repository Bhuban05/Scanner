package com.example.Scanner.service.impl;

import com.example.Scanner.entity.AuditLog;
import com.example.Scanner.entity.enums.AuditAction;
import com.example.Scanner.repository.AuditLogRepository;
import com.example.Scanner.service.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Saves audit entries in their own transaction, so failed actions are still recorded. */
@Service
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository repository;

    public AuditServiceImpl(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String username, AuditAction action, String details, String ip) {
        var log = new AuditLog();
        log.setUserId(userId);
        log.setUsername(truncate(username, 50));
        log.setAction(action);
        log.setDetails(truncate(details, 1000));
        log.setIpAddress(ip);
        repository.save(log);
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
