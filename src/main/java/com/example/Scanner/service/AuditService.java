package com.example.Scanner.service;

import com.example.Scanner.entity.enums.AuditAction;

/** Records security-relevant events. */
public interface AuditService {

    void record(Long userId, String username, AuditAction action, String details, String ip);
}
