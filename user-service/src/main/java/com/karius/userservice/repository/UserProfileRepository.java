package com.karius.userservice.repository;

import com.karius.userservice.entity.UserProfile;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository
        extends MongoRepository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    List<UserProfile> findByUserIdIn(Collection<UUID> userIds);
}