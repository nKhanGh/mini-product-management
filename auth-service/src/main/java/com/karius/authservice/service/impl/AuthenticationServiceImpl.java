package com.karius.authservice.service.impl;

import com.karius.authservice.common.exception.AppException;
import com.karius.authservice.common.exception.ErrorCode;
import com.karius.authservice.dto.request.LoginRequest;
import com.karius.authservice.dto.request.RegisterRequest;
import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.entity.UserSession;
import com.karius.authservice.enums.UserRole;
import com.karius.authservice.repository.AuthUserRepository;
import com.karius.authservice.repository.UserSessionRepository;
import com.karius.authservice.service.AuthenticationService;
import com.karius.authservice.service.JwtService;
import com.karius.authservice.service.model.TokenPair;
import com.karius.authservice.service.model.IssuedAccessToken;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl
        implements AuthenticationService {

    private final AuthUserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MongoTemplate mongoTemplate;

    @Value("${jwt.refresh-duration}")
    private long refreshDuration;

    @Override
    public TokenPair register(RegisterRequest request) {

        String email = normalizeEmail(request.email());
        String username = request.username().trim();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new AppException(ErrorCode.USER_ALREADY_EXISTS);
        }

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new AppException(ErrorCode.USER_ALREADY_EXISTS);
        }

        AuthUser user = AuthUser.builder()
                .username(username)
                .email(email)
                .password(
                        passwordEncoder.encode(request.password())
                )
                .roles(new HashSet<>(Set.of(UserRole.CUSTOMER)))
                .active(true)
                .build();

        try {
            user = userRepository.save(user);
        } catch (DuplicateKeyException exception) {
            throw new AppException(ErrorCode.USER_ALREADY_EXISTS);
        }

        return createSession(user);
    }

    @Override
    public TokenPair login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        AuthUser user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(
                        () -> new AppException(
                                ErrorCode.INVALID_CREDENTIALS
                        )
                );
        boolean matches = passwordEncoder.matches(
                request.password(),
                user.getPassword()
        );

        if (!matches) {
            throw new AppException(
                    ErrorCode.INVALID_CREDENTIALS
            );
        }

        if (!user.isActive()) {
            throw new AppException(
                    ErrorCode.USER_DEACTIVATED
            );
        }

        return createSession(user);
    }

    @Override
    public TokenPair refresh(String refreshToken) {

        String refreshTokenHash =
                hashRefreshToken(refreshToken);

        UserSession oldSession = consumeRefreshSession(refreshTokenHash);

        AuthUser user = userRepository
                .findById(oldSession.getUserId())
                .orElseThrow(
                        () -> new AppException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        if (!user.isActive()) {
            throw new AppException(
                    ErrorCode.USER_DEACTIVATED
            );
        }

        return createSession(user);
    }

    @Override
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }

        String refreshTokenHash = hashRefreshToken(refreshToken);
        Query query = Query.query(
                Criteria.where("refreshTokenHash")
                        .is(refreshTokenHash)
                        .and("revokedAt")
                        .is(null)
        );

        mongoTemplate.updateFirst(
                query,
                new Update().set("revokedAt", Instant.now()),
                UserSession.class
        );
    }

    private UserSession consumeRefreshSession(String refreshTokenHash) {
        Instant now = Instant.now();
        Query query = Query.query(
                Criteria.where("refreshTokenHash")
                        .is(refreshTokenHash)
                        .and("revokedAt")
                        .is(null)
                        .and("expiresAt")
                        .gt(now)
        );

        UserSession session = mongoTemplate.findAndModify(
                query,
                new Update().set("revokedAt", now),
                FindAndModifyOptions.options().returnNew(false),
                UserSession.class
        );

        if (session == null) {
            throw new AppException(ErrorCode.INVALID_TOKEN);
        }

        return session;
    }

    private String generateRefreshToken() {

        byte[] bytes = new byte[48];

        new SecureRandom().nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private TokenPair createSession(AuthUser user) {

        IssuedAccessToken accessToken =
                jwtService.generateAccessToken(user);

        String refreshToken =
                generateRefreshToken();

        String refreshTokenHash =
                hashRefreshToken(refreshToken);

        Instant expiresAt =
                Instant.now().plusSeconds(
                        refreshDuration
                );

        UserSession session =
                UserSession.builder()
                        .userId(user.getId())
                        .refreshTokenHash(refreshTokenHash)
                        .accessTokenId(accessToken.tokenId())
                        .accessTokenExpiresAt(accessToken.expiresAt())
                        .expiresAt(expiresAt)
                        .revokedAt(null)
                        .build();

        userSessionRepository.save(session);

        return new TokenPair(
                accessToken.value(),
                refreshToken,
                expiresAt
        );
    }

    private String hashRefreshToken(String token) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
