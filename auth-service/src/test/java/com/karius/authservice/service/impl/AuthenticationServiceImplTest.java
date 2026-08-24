package com.karius.authservice.service.impl;

import com.karius.authservice.common.exception.AppException;
import com.karius.authservice.common.exception.ErrorCode;
import com.karius.authservice.dto.request.LoginRequest;
import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.entity.UserSession;
import com.karius.authservice.repository.AuthUserRepository;
import com.karius.authservice.repository.UserSessionRepository;
import com.karius.authservice.service.JwtService;
import com.karius.authservice.service.model.IssuedAccessToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.argThat;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceImplTest {

    @Mock
    private AuthUserRepository userRepository;

    @Mock
    private UserSessionRepository userSessionRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthenticationServiceImpl service;

    @Test
    void unknownEmailUsesInvalidCredentialsError() {
        LoginRequest request = new LoginRequest(
                "missing@example.com",
                "password"
        );
        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.empty());

        AppException exception = assertThrows(
                AppException.class,
                () -> service.login(request)
        );

        assertEquals(ErrorCode.INVALID_CREDENTIALS, exception.getErrorCode());
    }

    @Test
    void loginPersistsIssuedAccessTokenSession() {
        UUID userId = UUID.randomUUID();
        String tokenId = UUID.randomUUID().toString();
        Instant accessExpiry = Instant.now().plusSeconds(300);
        AuthUser user = AuthUser.builder()
                .id(userId)
                .email("user@example.com")
                .password("encoded")
                .roles(Set.of())
                .active(true)
                .build();

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded"))
                .thenReturn(true);
        when(jwtService.generateAccessToken(user))
                .thenReturn(new IssuedAccessToken(
                        "access-token",
                        tokenId,
                        accessExpiry
                ));

        service.login(new LoginRequest("user@example.com", "password"));

        verify(userSessionRepository).save(argThat((UserSession session) ->
                userId.equals(session.getUserId())
                        && tokenId.equals(session.getAccessTokenId())
                        && accessExpiry.equals(session.getAccessTokenExpiresAt())
        ));
    }
}
