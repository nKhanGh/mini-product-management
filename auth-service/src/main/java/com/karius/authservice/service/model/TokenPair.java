package com.karius.authservice.service.model;

import java.time.Instant;

public record TokenPair(
        String accessToken,
        String refreshToken,
        Instant refreshTokenExpiresAt
) {
}