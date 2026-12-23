package com.example.Scanner.dto.user;

import com.example.Scanner.entity.enums.Role;

/** Admin update of another account. Null fields are left unchanged. */
public record UpdateUserRequest(Role role, Boolean enabled) {
}
