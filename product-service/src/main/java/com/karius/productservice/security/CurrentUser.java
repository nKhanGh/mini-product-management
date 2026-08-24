package com.karius.productservice.security;

import org.springframework.security.core.Authentication;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record CurrentUser(
        UUID userId,
        Set<String> roles
) {

    public static CurrentUser from(Authentication authentication) {

        UUID userId =
                UUID.fromString(authentication.getName());

        Set<String> roles =
                authentication.getAuthorities()
                        .stream()
                        .map(a -> a.getAuthority())
                        .collect(Collectors.toSet());

        return new CurrentUser(userId, roles);
    }

    public boolean isAdmin() {
        return roles.contains("ROLE_ADMIN");
    }

    public boolean isManager() {
        return roles.contains("ROLE_MANAGER");
    }
}