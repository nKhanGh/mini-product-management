package com.karius.apigateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TokenStatusValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error ERROR = new OAuth2Error(
            "invalid_token",
            "Token session is inactive",
            null
    );

    private final RestClient authClient;

    public TokenStatusValidator(
            @Value("${services.auth.url:http://localhost:8081}") String authServiceUrl
    ) {
        this.authClient = RestClient.builder()
                .baseUrl(authServiceUrl)
                .build();
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        try {
            authClient.get()
                    .uri("/internal/tokens/active")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + jwt.getTokenValue()
                    )
                    .retrieve()
                    .toBodilessEntity();

            return OAuth2TokenValidatorResult.success();
        } catch (RuntimeException exception) {
            return OAuth2TokenValidatorResult.failure(ERROR);
        }
    }
}
