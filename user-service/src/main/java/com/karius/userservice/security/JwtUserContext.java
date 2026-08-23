package com.karius.userservice.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

public record JwtUserContext(
        String userId,
        List<String> roles
) {

    public static JwtUserContext from(Jwt jwt) {

        return new JwtUserContext(
                jwt.getSubject(),
                jwt.getClaimAsStringList("roles")
        );
    }
}