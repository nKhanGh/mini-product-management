package com.karius.authservice.repository;

import com.karius.authservice.entity.UserSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository
        extends MongoRepository<UserSession, UUID> {

    Optional<UserSession> findByRefreshTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
            String refreshTokenHash,
            Instant now
    );

    List<UserSession> findAllByUserIdAndRevokedAtIsNull(UUID userId);

    boolean existsByUserIdAndAccessTokenIdAndRevokedAtIsNullAndAccessTokenExpiresAtAfter(
            UUID userId,
            String accessTokenId,
            Instant now
    );
}
