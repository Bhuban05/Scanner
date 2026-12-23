package com.example.Scanner.service;

import com.example.Scanner.dto.user.UpdateUserRequest;
import com.example.Scanner.dto.user.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Administrator management of other accounts. */
public interface UserAdminService {

    Page<UserResponse> listUsers(Pageable pageable);

    UserResponse updateUser(Long adminId, Long targetUserId, UpdateUserRequest request, String clientIp);
}
