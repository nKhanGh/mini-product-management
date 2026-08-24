package com.karius.authservice.repository;

import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.enums.UserRole;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface AuthUserRepository extends MongoRepository<AuthUser, UUID> {

    Optional<AuthUser> findByEmailIgnoreCase(String email);

    Optional<AuthUser> findById(UUID id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    long countByRolesContainingAndActiveTrue(UserRole role);
}
