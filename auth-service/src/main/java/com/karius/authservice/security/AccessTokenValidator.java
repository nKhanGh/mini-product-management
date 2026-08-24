package com.karius.authservice.security;

import com.karius.authservice.repository.AuthUserRepository;
import com.karius.authservice.repository.UserSessionRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class AccessTokenValidator
        implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error ERROR =
            new OAuth2Error(
                    "invalid_token",
                    "Token type must be access",
                    null
            );

    private static final OAuth2Error INVALID_AUDIENCE =
            new OAuth2Error(
                    "invalid_token",
                    "Token audience is invalid",
                    null
            );

    private final String audience;
    private final AuthUserRepository userRepository;
    private final UserSessionRepository sessionRepository;

    public AccessTokenValidator(
            @Value("${jwt.audience:mini-product-api}") String audience,
            AuthUserRepository userRepository,
            UserSessionRepository sessionRepository
    ) {
        this.audience = audience;
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        if (!"access".equals(
                jwt.getClaimAsString("token_type")
        )) {
            return OAuth2TokenValidatorResult.failure(ERROR);
        }

        if (!jwt.getAudience().contains(audience)) {
            return OAuth2TokenValidatorResult.failure(INVALID_AUDIENCE);
        }

        try {
            UUID userId = UUID.fromString(jwt.getSubject());
            String tokenId = jwt.getId();

            boolean activeUser = userRepository.findById(userId)
                    .map(user -> user.isActive())
                    .orElse(false);

            boolean activeSession = tokenId != null
                    && sessionRepository
                    .existsByUserIdAndAccessTokenIdAndRevokedAtIsNullAndAccessTokenExpiresAtAfter(
                            userId,
                            tokenId,
                            Instant.now()
                    );

            if (!activeUser || !activeSession) {
                return OAuth2TokenValidatorResult.failure(ERROR);
            }
        } catch (RuntimeException exception) {
            return OAuth2TokenValidatorResult.failure(ERROR);
        }

        return OAuth2TokenValidatorResult.success();
    }
}
