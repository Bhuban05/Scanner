package com.example.Scanner.controller;

import com.example.Scanner.dto.user.UpdateUserRequest;
import com.example.Scanner.dto.user.UserResponse;
import com.example.Scanner.security.ClientIp;
import com.example.Scanner.security.UserPrincipal;
import com.example.Scanner.service.UserAdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Account management for administrators. */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserAdminService userAdminService;

    public AdminUserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public Page<UserResponse> list(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by("createdAt").ascending());
        return userAdminService.listUsers(pageable);
    }

    @PatchMapping("/{id}")
    public UserResponse update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                               @RequestBody UpdateUserRequest req, HttpServletRequest http) {
        return userAdminService.updateUser(me.id(), id, req, ClientIp.of(http));
    }
}
