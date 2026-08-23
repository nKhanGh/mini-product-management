package com.karius.userservice.dto.response;

import com.karius.userservice.enums.UserRole;

import java.util.Set;
import java.util.UUID;

public record AuthUserResponse(
        UUID id,
        String username,
        String email,
        Set<UserRole> roles,
        boolean active
) {
}