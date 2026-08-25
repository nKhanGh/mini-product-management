package com.karius.authservice.service.model;

import java.time.Instant;

public record IssuedAccessToken(
        String value,
        String tokenId,
        Instant expiresAt
) {
}
