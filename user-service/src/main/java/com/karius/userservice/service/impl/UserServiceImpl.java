package com.karius.userservice.service.impl;

import com.karius.userservice.client.AuthServiceClient;
import com.karius.userservice.common.exception.AppException;
import com.karius.userservice.common.exception.ErrorCode;
import com.karius.userservice.dto.request.RoleChangeRequest;
import com.karius.userservice.dto.request.UpdateProfileRequest;
import com.karius.userservice.dto.response.AuthUserResponse;
import com.karius.userservice.dto.response.UserResponse;
import com.karius.userservice.entity.UserProfile;
import com.karius.userservice.repository.UserProfileRepository;
import com.karius.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserProfileRepository profileRepository;
    private final AuthServiceClient authServiceClient;

    @Override
    public UserResponse getProfile(UUID userId) {
        AuthUserResponse authUser =
                authServiceClient
                        .getUser(userId)
                        .getResult();

        ensureActive(authUser);

        UserProfile profile =
                profileRepository
                        .findByUserId(userId)
                        .orElseGet(() -> createProfile(userId));
        return map(authUser, profile);
    }

    @Override
    public UserResponse updateProfile(
            UUID userId,
            UpdateProfileRequest request
    ) {

        AuthUserResponse authUser =
                authServiceClient
                        .getUser(userId)
                        .getResult();

        ensureActive(authUser);

        UserProfile profile =
                profileRepository
                        .findByUserId(userId)
                        .orElseGet(() -> createProfile(userId));

        profile.setName(request.name());
        profile.setAvatar(request.avatar());
        profile.setUpdatedAt(Instant.now());

        profileRepository.save(profile);

        return map(authUser, profile);
    }

    @Override
    public List<UserResponse> getAllUsers() {

        List<AuthUserResponse> authUsers =
                authServiceClient
                        .getUsers()
                        .getResult();

        List<UUID> userIds =
                authUsers.stream()
                        .map(AuthUserResponse::id)
                        .toList();

        Map<UUID, UserProfile> profiles =
                profileRepository
                        .findByUserIdIn(userIds)
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        UserProfile::getUserId,
                                        Function.identity()
                                )
                        );

        return authUsers.stream()
                .map(user ->
                        map(
                                user,
                                profiles.get(user.id())
                        )
                )
                .toList();
    }

    @Override
    public UserResponse changeRole(
            UUID userId,
            RoleChangeRequest request
    ) {
        AuthUserResponse authUser =
                authServiceClient
                        .changeRole(userId, request)
                        .getResult();
        UserProfile profile =
                profileRepository
                        .findByUserId(userId)
                        .orElse(null);

        return map(authUser, profile);
    }

    @Override
    public UserResponse deactivate(UUID userId) {

        AuthUserResponse authUser =
                authServiceClient
                        .deactivate(userId)
                        .getResult();

        UserProfile profile =
                profileRepository
                        .findByUserId(userId)
                        .orElse(null);

        return map(authUser, profile);
    }

    private UserProfile createProfile(UUID userId) {

        Instant now = Instant.now();
        return profileRepository.save(
                UserProfile.builder()
                        .userId(userId)
                        .createdAt(now)
                        .updatedAt(now)
                        .build()
        );
    }

    private void ensureActive(AuthUserResponse user) {
        if (!user.active()) {
            throw new AppException(ErrorCode.USER_DEACTIVATED);
        }
    }

    private UserResponse map(
            AuthUserResponse user,
            UserProfile profile
    ) {

        return new UserResponse(
                user.id(),
                user.username(),
                user.email(),
                profile != null ? profile.getName() : null,
                profile != null ? profile.getAvatar() : null,
                user.roles(),
                user.active()
        );
    }
}
