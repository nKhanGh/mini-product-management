package com.karius.authservice.service.impl;

import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.entity.UserSession;
import com.karius.authservice.enums.UserRole;
import com.karius.authservice.repository.AuthUserRepository;
import com.karius.authservice.repository.UserSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthUserManagementServiceImplTest {

    @Mock
    private AuthUserRepository userRepository;

    @Mock
    private UserSessionRepository userSessionRepository;

    @InjectMocks
    private AuthUserManagementServiceImpl service;

    @Test
    void deactivateRevokesActiveRefreshSessions() {
        UUID userId = UUID.randomUUID();
        AuthUser user = AuthUser.builder()
                .id(userId)
                .username("customer")
                .email("customer@example.com")
                .password("encoded")
                .roles(new HashSet<>(Set.of(UserRole.CUSTOMER)))
                .active(true)
                .build();
        UserSession session = UserSession.builder()
                .userId(userId)
                .refreshTokenHash("hash")
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userSessionRepository.findAllByUserIdAndRevokedAtIsNull(userId))
                .thenReturn(List.of(session));

        service.deactivate(userId);

        assertFalse(user.isActive());
        assertNotNull(session.getRevokedAt());
        verify(userRepository).save(user);
        verify(userSessionRepository).saveAll(List.of(session));
    }
}
