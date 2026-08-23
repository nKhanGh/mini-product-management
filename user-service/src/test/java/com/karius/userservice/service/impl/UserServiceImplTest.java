package com.karius.userservice.service.impl;

import com.karius.userservice.client.AuthServiceClient;
import com.karius.userservice.common.exception.AppException;
import com.karius.userservice.common.exception.ErrorCode;
import com.karius.userservice.common.response.ApiResponse;
import com.karius.userservice.dto.request.UpdateProfileRequest;
import com.karius.userservice.dto.response.AuthUserResponse;
import com.karius.userservice.dto.response.UserResponse;
import com.karius.userservice.entity.UserProfile;
import com.karius.userservice.enums.UserRole;
import com.karius.userservice.repository.UserProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserProfileRepository profileRepository;

    @Mock
    private AuthServiceClient authServiceClient;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void getProfileCallsAuthServiceOnce() {
        UUID userId = UUID.randomUUID();
        AuthUserResponse authUser = activeUser(userId);
        UserProfile profile = profile(userId);

        when(authServiceClient.getUser(userId))
                .thenReturn(success(authUser));
        when(profileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile));

        UserResponse response = userService.getProfile(userId);

        assertEquals(userId, response.id());
        verify(authServiceClient).getUser(userId);
    }

    @Test
    void updateProfileDoesNotWriteWhenAuthServiceFails() {
        UUID userId = UUID.randomUUID();
        RuntimeException failure = new RuntimeException("auth-service unavailable");

        when(authServiceClient.getUser(userId)).thenThrow(failure);

        assertThrows(
                RuntimeException.class,
                () -> userService.updateProfile(
                        userId,
                        new UpdateProfileRequest("New name", "avatar.png")
                )
        );

        verifyNoInteractions(profileRepository);
    }

    @Test
    void inactiveUserCannotReadOwnProfile() {
        UUID userId = UUID.randomUUID();
        AuthUserResponse inactiveUser = new AuthUserResponse(
                userId,
                "customer",
                "customer@example.com",
                Set.of(UserRole.CUSTOMER),
                false
        );

        when(authServiceClient.getUser(userId))
                .thenReturn(success(inactiveUser));

        AppException exception = assertThrows(
                AppException.class,
                () -> userService.getProfile(userId)
        );

        assertEquals(ErrorCode.USER_DEACTIVATED, exception.getErrorCode());
        verify(profileRepository, never()).findByUserId(userId);
    }

    private ApiResponse<AuthUserResponse> success(AuthUserResponse result) {
        return new ApiResponse<>(200, "Success", result);
    }

    private AuthUserResponse activeUser(UUID userId) {
        return new AuthUserResponse(
                userId,
                "customer",
                "customer@example.com",
                Set.of(UserRole.CUSTOMER),
                true
        );
    }

    private UserProfile profile(UUID userId) {
        Instant now = Instant.now();
        return UserProfile.builder()
                .userId(userId)
                .name("Customer")
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
