package com.karius.authservice.service.model;

public record TokenPair(
        String accessToken,
        String refreshToken
) {
}