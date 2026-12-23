package com.example.Scanner.entity.enums;

/** Security events written to the audit log. A fixed list instead of free-text strings. */
public enum AuditAction {
    USER_REGISTERED,
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    REFRESH_TOKEN_REUSE,
    PASSWORD_CHANGED,
    PASSWORD_CHANGE_FAILED,
    USER_UPDATED
}
