package com.karius.authservice.controller;

import com.karius.authservice.configuration.RefreshTokenCookieManager;
import com.karius.authservice.dto.request.LoginRequest;
import com.karius.authservice.dto.request.RegisterRequest;
import com.karius.authservice.dto.response.AuthenticationResponse;
import com.karius.authservice.service.AuthenticationService;
import com.karius.authservice.service.model.TokenPair;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@SecurityRequirements
public class AuthenticationController {

    private final AuthenticationService authenticationService;
    private final RefreshTokenCookieManager cookieManager;

    @PostMapping("/register")
    public ResponseEntity<AuthenticationResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        TokenPair tokens =
                authenticationService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookieManager
                                .create(tokens.refreshToken())
                                .toString()
                )
                .body(
                        new AuthenticationResponse(
                                tokens.accessToken()
                        )
                );
    }

    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        TokenPair tokens =
                authenticationService.login(request);
        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookieManager
                                .create(tokens.refreshToken())
                                .toString()
                )
                .body(
                        new AuthenticationResponse(
                                tokens.accessToken()
                        )
                );
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<AuthenticationResponse> refreshToken(
            @Parameter(hidden = true)
            @CookieValue(
                    name = "refreshToken"
            ) String refreshToken
    ) {

        TokenPair tokens =
                authenticationService.refresh(refreshToken);

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookieManager
                                .create(tokens.refreshToken())
                                .toString()
                )
                .body(
                        new AuthenticationResponse(
                                tokens.accessToken()
                        )
                );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(
                    name = "refreshToken",
                    required = false
            ) String refreshToken
    ) {
        authenticationService.logout(refreshToken);

        return ResponseEntity
                .noContent()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookieManager.clear().toString()
                )
                .build();
    }
}
