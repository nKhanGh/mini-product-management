package com.karius.userservice.service;

import com.karius.userservice.dto.request.RoleChangeRequest;
import com.karius.userservice.dto.request.UpdateProfileRequest;
import com.karius.userservice.dto.response.UserResponse;
import com.karius.userservice.repository.UserProfileRepository;

import java.util.List;
import java.util.UUID;

public interface UserService {
    UserResponse getProfile(UUID userId);
    UserResponse updateProfile(UUID userId, UpdateProfileRequest request);
    List<UserResponse> getAllUsers();
    UserResponse changeRole(
            UUID userId,
            RoleChangeRequest request
    );
    public UserResponse deactivate(UUID userId);

}
