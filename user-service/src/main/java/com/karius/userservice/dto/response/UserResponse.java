package com.karius.userservice.dto.response;

import com.karius.userservice.enums.UserRole;

import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String email,
        String name,
        String avatar,
        Set<UserRole> roles,
        boolean active
) {
}