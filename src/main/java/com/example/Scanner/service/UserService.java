package com.example.Scanner.service;

import com.example.Scanner.dto.user.ChangePasswordRequest;
import com.example.Scanner.dto.user.UpdateProfileRequest;
import com.example.Scanner.dto.user.UserResponse;

/** What a signed-in user can do with their own account. */
public interface UserService {

    UserResponse getProfile(Long userId);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request, String clientIp);
}
