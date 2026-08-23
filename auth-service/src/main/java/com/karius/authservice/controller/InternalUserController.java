package com.karius.authservice.controller;

import com.karius.authservice.dto.request.RoleChangeRequest;
import com.karius.authservice.dto.response.AuthUserResponse;
import com.karius.authservice.service.AuthUserManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final AuthUserManagementService userManagementService;

    @GetMapping("/{userId}")
    @PreAuthorize(
            "hasRole('ADMIN') or #userId.toString() == authentication.name"
    )
    public AuthUserResponse getUser(
            @PathVariable UUID userId
    ) {
        return userManagementService.getUser(userId);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuthUserResponse> getUsers() {
        return userManagementService.getUsers();
    }

    @PatchMapping("/{userId}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthUserResponse changeRole(
            @PathVariable UUID userId,
            @Valid @RequestBody RoleChangeRequest request
    ) {
        return userManagementService.changeRole(
                userId,
                request
        );
    }

    @PatchMapping("/{userId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthUserResponse deactivate(
            @PathVariable UUID userId
    ) {
        return userManagementService.deactivate(userId);
    }
}
