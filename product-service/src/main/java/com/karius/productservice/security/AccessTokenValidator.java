package com.karius.productservice.security;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class AccessTokenValidator
        implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error ERROR =
            new OAuth2Error(
                    "invalid_token",
                    "Token type must be access",
                    null
            );

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        if (!"access".equals(
                jwt.getClaimAsString("token_type")
        )) {
            return OAuth2TokenValidatorResult.failure(ERROR);
        }

        return OAuth2TokenValidatorResult.success();
    }
}
