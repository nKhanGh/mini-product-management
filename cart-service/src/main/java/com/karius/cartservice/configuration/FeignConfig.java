package com.karius.cartservice.configuration;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor bearerTokenRelayInterceptor() {

        return template -> {

            if (template.path().startsWith("/internal/")) {
                return;
            }

            Authentication authentication =
                    SecurityContextHolder
                            .getContext()
                            .getAuthentication();

            if (authentication
                    instanceof JwtAuthenticationToken jwtAuthentication) {

                String token =
                        jwtAuthentication
                                .getToken()
                                    .getTokenValue();

                template.header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + token
                );
            }
        };
    }
}
