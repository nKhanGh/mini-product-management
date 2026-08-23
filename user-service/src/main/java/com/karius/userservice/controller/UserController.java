package com.karius.userservice.controller;

import com.karius.userservice.dto.request.RoleChangeRequest;
import com.karius.userservice.dto.request.UpdateProfileRequest;
import com.karius.userservice.dto.response.UserResponse;
import com.karius.userservice.security.JwtUserContext;
import com.karius.userservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public UserResponse getProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {

        JwtUserContext currentUser =
                JwtUserContext.from(jwt);
        return userService.getProfile(
                UUID.fromString(currentUser.userId())
        );
    }

    @PutMapping("/me")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public UserResponse updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProfileRequest request
    ) {

        JwtUserContext currentUser =
                JwtUserContext.from(jwt);

        return userService.updateProfile(
                UUID.fromString(currentUser.userId()),
                request
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> getAllUsers() {
        return userService.getAllUsers();
    }

    @PatchMapping("/{userId}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse changeRole(
            @PathVariable UUID userId,
            @Valid @RequestBody RoleChangeRequest request
    ) {
        return userService.changeRole(
                userId,
                request
        );
    }

    @PatchMapping("/{userId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse deactivate(
            @PathVariable UUID userId
    ) {

        return userService.deactivate(userId);
    }
}