package com.karius.userservice.client;

import com.karius.userservice.dto.request.RoleChangeRequest;
import com.karius.userservice.dto.response.AuthUserResponse;
import com.karius.userservice.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@FeignClient(
        name = "auth-service",
        url = "${services.auth.url}"
)
public interface AuthServiceClient {

    @GetMapping("/internal/users/{userId}")
    ApiResponse<AuthUserResponse> getUser(
            @PathVariable UUID userId
    );

    @GetMapping("/internal/users")
    ApiResponse<List<AuthUserResponse>> getUsers();

    @PatchMapping("/internal/users/{userId}/roles")
    ApiResponse<AuthUserResponse> changeRole(
            @PathVariable UUID userId,
            @RequestBody RoleChangeRequest request
    );

    @PatchMapping("/internal/users/{userId}/deactivate")
    ApiResponse<AuthUserResponse> deactivate(
            @PathVariable UUID userId
    );
}