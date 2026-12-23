package com.example.Scanner.controller;

import com.example.Scanner.dto.user.ChangePasswordRequest;
import com.example.Scanner.dto.user.UpdateProfileRequest;
import com.example.Scanner.dto.user.UserResponse;
import com.example.Scanner.security.ClientIp;
import com.example.Scanner.security.UserPrincipal;
import com.example.Scanner.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** The signed-in user's own profile and password. */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal UserPrincipal me) {
        return userService.getProfile(me.id());
    }

    @PutMapping
    public UserResponse updateMe(@AuthenticationPrincipal UserPrincipal me,
                                 @Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(me.id(), req);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal UserPrincipal me,
                               @Valid @RequestBody ChangePasswordRequest req, HttpServletRequest http) {
        userService.changePassword(me.id(), req, ClientIp.of(http));
    }
}
