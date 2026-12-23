package com.example.Scanner.service.impl;

import com.example.Scanner.dto.user.UpdateUserRequest;
import com.example.Scanner.dto.user.UserResponse;
import com.example.Scanner.entity.User;
import com.example.Scanner.entity.enums.AuditAction;
import com.example.Scanner.entity.enums.Role;
import com.example.Scanner.exception.BadRequestException;
import com.example.Scanner.exception.ResourceNotFoundException;
import com.example.Scanner.mapper.UserMapper;
import com.example.Scanner.repository.UserRepository;
import com.example.Scanner.service.AuditService;
import com.example.Scanner.service.RefreshTokenService;
import com.example.Scanner.service.UserAdminService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAdminServiceImpl implements UserAdminService {

    private final UserRepository users;
    private final RefreshTokenService refreshTokens;
    private final AuditService audit;
    private final UserMapper userMapper;

    public UserAdminServiceImpl(UserRepository users, RefreshTokenService refreshTokens, AuditService audit,
                                UserMapper userMapper) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(Pageable pageable) {
        return users.findAll(pageable).map(userMapper::toResponse);
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long adminId, Long targetUserId, UpdateUserRequest req, String ip) {
        if (adminId.equals(targetUserId)) {
            throw new BadRequestException("Administrators cannot change their own role or status");
        }
        User user = load(targetUserId);
        if (req.role() != null && req.role() != user.getRole()) {
            if (user.getRole() == Role.ADMIN) {
                ensureAnotherAdminRemains(user);
            }
            user.setRole(req.role());
        }
        if (req.enabled() != null && req.enabled() != user.isEnabled()) {
            if (!req.enabled() && user.getRole() == Role.ADMIN) {
                ensureAnotherAdminRemains(user);
            }
            user.setEnabled(req.enabled());
            if (!req.enabled()) {
                refreshTokens.revokeAll(user);
            }
        }
        User admin = load(adminId);
        audit.record(adminId, admin.getUsername(), AuditAction.USER_UPDATED,
                "user=" + user.getUsername() + " role=" + user.getRole() + " enabled=" + user.isEnabled(), ip);
        return userMapper.toResponse(user);
    }

    private void ensureAnotherAdminRemains(User user) {
        if (users.countByRoleAndEnabledTrueAndIdNot(Role.ADMIN, user.getId()) == 0) {
            throw new BadRequestException("At least one enabled administrator must remain");
        }
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User"));
    }
}
