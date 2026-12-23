package com.project.scanner.dto.user;

import com.project.scanner.entity.Role;

/** Admin update of another account. Null fields are left unchanged. */
public record UpdateUserRequest(Role role, Boolean enabled) {
}
