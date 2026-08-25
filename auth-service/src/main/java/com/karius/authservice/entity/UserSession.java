package com.karius.authservice.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "user_sessions")
public class UserSession {

    @Id
    @Builder.Default
    private UUID id = UUID.randomUUID();

    @Indexed
    private UUID userId;

    @Indexed(unique = true)
    private String refreshTokenHash;

    @Indexed(unique = true)
    private String accessTokenId;

    @Indexed
    private Instant accessTokenExpiresAt;

    @Indexed(expireAfter = "0s")
    private Instant expiresAt;

    private Instant revokedAt;
}
