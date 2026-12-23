package com.project.scanner.controller;

import com.project.scanner.dto.user.ChangePasswordRequest;
import com.project.scanner.dto.user.UpdateProfileRequest;
import com.project.scanner.dto.user.UpdateUserRequest;
import com.project.scanner.dto.user.UserResponse;
import com.project.scanner.security.ClientIp;
import com.project.scanner.security.UserPrincipal;
import com.project.scanner.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal me) {
        return userService.get(me.id());
    }

    @PutMapping("/me")
    public UserResponse updateMe(@AuthenticationPrincipal UserPrincipal me,
                                 @Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(me.id(), req);
    }

    @PostMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal UserPrincipal me,
                               @Valid @RequestBody ChangePasswordRequest req, HttpServletRequest http) {
        userService.changePassword(me.id(), req, ClientIp.of(http));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<UserResponse> list(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return userService.list(PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)),
                Sort.by("createdAt").ascending()));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                               @RequestBody UpdateUserRequest req, HttpServletRequest http) {
        return userService.adminUpdate(me.id(), id, req, ClientIp.of(http));
    }
}
