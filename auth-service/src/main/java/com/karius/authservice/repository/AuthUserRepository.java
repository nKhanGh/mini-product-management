package com.karius.authservice.repository;

import com.karius.authservice.entity.AuthUser;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface AuthUserRepository extends MongoRepository<AuthUser, UUID> {

    Optional<AuthUser> findByEmail(String email);

    Optional<AuthUser> findById(UUID id);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);
}