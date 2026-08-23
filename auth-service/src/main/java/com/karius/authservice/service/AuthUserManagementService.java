package com.karius.authservice.service;

import com.karius.authservice.dto.request.RoleChangeRequest;
import com.karius.authservice.dto.response.AuthUserResponse;

import java.util.List;
import java.util.UUID;

public interface AuthUserManagementService {
    List<AuthUserResponse> getUsers();
    AuthUserResponse getUser(UUID userId);
    AuthUserResponse changeRole(
            UUID userId,
            RoleChangeRequest request
    );
    public AuthUserResponse deactivate(UUID userId);
}
