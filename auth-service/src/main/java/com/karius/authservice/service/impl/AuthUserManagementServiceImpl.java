package com.karius.authservice.service.impl;

import com.karius.authservice.common.exception.AppException;
import com.karius.authservice.common.exception.ErrorCode;
import com.karius.authservice.dto.request.RoleChangeRequest;
import com.karius.authservice.dto.response.AuthUserResponse;
import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.enums.RoleOperation;
import com.karius.authservice.enums.UserRole;
import com.karius.authservice.repository.AuthUserRepository;
import com.karius.authservice.repository.UserSessionRepository;
import com.karius.authservice.service.AuthUserManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthUserManagementServiceImpl implements AuthUserManagementService {
    private final AuthUserRepository userRepository;
    private final UserSessionRepository userSessionRepository;

    @Override
    public AuthUserResponse getUser(UUID userId) {

        AuthUser user = getById(userId);

        return map(user);
    }

    @Override
    public List<AuthUserResponse> getUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::map)
                .toList();
    }

    @Override
    public AuthUserResponse changeRole(
            UUID userId,
            RoleChangeRequest request
    ) {

        if (request.role() == UserRole.CUSTOMER) {
            throw new AppException(
                    ErrorCode.INVALID_ROLE_OPERATION
            );
        }

        AuthUser user = getById(userId);

        if (request.operation() == RoleOperation.ASSIGN) {
            user.getRoles().add(request.role());
        } else {
            user.getRoles().remove(request.role());
        }

        userRepository.save(user);

        revokeSessions(userId);

        return map(user);
    }

    @Override
    public AuthUserResponse deactivate(UUID userId) {

        AuthUser user = getById(userId);

        user.setActive(false);

        userRepository.save(user);

        revokeSessions(userId);

        return map(user);
    }

    private void revokeSessions(UUID userId) {
        Instant revokedAt = Instant.now();
        var sessions = userSessionRepository
                .findAllByUserIdAndRevokedAtIsNull(userId);

        sessions.forEach(session -> session.setRevokedAt(revokedAt));
        if (!sessions.isEmpty()) {
            userSessionRepository.saveAll(sessions);
        }
    }

    private AuthUser getById(UUID id) {

        return userRepository
                .findById(id)
                .orElseThrow(() ->
                        new AppException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private AuthUserResponse map(AuthUser user) {

        return new AuthUserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRoles(),
                user.isActive()
        );
    }
}
