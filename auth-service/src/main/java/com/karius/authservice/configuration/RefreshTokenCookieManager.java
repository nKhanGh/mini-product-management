package com.karius.authservice.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RefreshTokenCookieManager {

    @Value("${jwt.refresh-duration}")
    private long refreshDuration;

    @Value("${cookie.secure}")
    private boolean secure;

    public ResponseCookie create(String refreshToken) {

        return ResponseCookie
                .from("refreshToken", refreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/auth")
                .maxAge(Duration.ofSeconds(refreshDuration))
                .build();
    }

    public ResponseCookie clear() {

        return ResponseCookie
                .from("refreshToken", "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}