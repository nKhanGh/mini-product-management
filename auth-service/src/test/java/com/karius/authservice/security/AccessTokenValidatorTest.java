package com.karius.authservice.security;

import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.repository.AuthUserRepository;
import com.karius.authservice.repository.UserSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccessTokenValidatorTest {

    private final AuthUserRepository userRepository =
            mock(AuthUserRepository.class);
    private final UserSessionRepository sessionRepository =
            mock(UserSessionRepository.class);
    private final AccessTokenValidator validator = new AccessTokenValidator(
            "mini-product-api",
            userRepository,
            sessionRepository
    );

    @Test
    void acceptsOnlyIssuedTokenForActiveUser() {
        UUID userId = UUID.randomUUID();
        String tokenId = UUID.randomUUID().toString();
        AuthUser user = AuthUser.builder()
                .id(userId)
                .active(true)
                .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(sessionRepository
                .existsByUserIdAndAccessTokenIdAndRevokedAtIsNullAndAccessTokenExpiresAtAfter(
                        eq(userId),
                        eq(tokenId),
                        any(Instant.class)
                ))
                .thenReturn(true);

        OAuth2TokenValidatorResult result = validator.validate(
                token(userId, tokenId)
        );

        assertFalse(result.hasErrors());
    }

    @Test
    void rejectsSignedTokenWithoutActiveIssuedSession() {
        UUID userId = UUID.randomUUID();
        String tokenId = UUID.randomUUID().toString();
        AuthUser user = AuthUser.builder()
                .id(userId)
                .active(true)
                .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        OAuth2TokenValidatorResult result = validator.validate(
                token(userId, tokenId)
        );

        assertTrue(result.hasErrors());
    }

    private Jwt token(UUID userId, String tokenId) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("token")
                .header("alg", "HS512")
                .subject(userId.toString())
                .claim("jti", tokenId)
                .audience(List.of("mini-product-api"))
                .claim("token_type", "access")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();
    }
}
