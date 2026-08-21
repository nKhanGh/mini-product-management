package com.karius.authservice.repository;

import com.karius.authservice.entity.UserSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.Optional;

public interface UserSessionRepository
        extends MongoRepository<UserSession, String> {

    Optional<UserSession> findByRefreshTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
            String refreshTokenHash,
            Instant now
    );
}