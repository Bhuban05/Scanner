package com.example.Scanner.mapper;

import com.example.Scanner.dto.user.UserResponse;
import com.example.Scanner.entity.User;
import org.springframework.stereotype.Component;

/** Converts User entities to API responses. Keeps mapping out of entities and DTOs. */
@Component
public class UserMapper {

    public UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getFullName(), u.getRole(),
                u.isEnabled(), u.getCreatedAt(), u.getLastLoginAt());
    }
}
