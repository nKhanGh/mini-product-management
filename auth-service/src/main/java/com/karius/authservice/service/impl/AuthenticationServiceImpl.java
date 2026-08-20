package com.karius.authservice.service.impl;

import com.karius.authservice.common.exception.AppException;
import com.karius.authservice.common.exception.ErrorCode;
import com.karius.authservice.dto.request.LoginRequest;
import com.karius.authservice.dto.request.RegisterRequest;
import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.enums.UserRole;
import com.karius.authservice.repository.AuthUserRepository;
import com.karius.authservice.service.AuthenticationService;
import com.karius.authservice.service.JwtService;
import com.karius.authservice.service.model.TokenPair;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl
        implements AuthenticationService {

    private final AuthUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    public TokenPair register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new AppException(ErrorCode.USER_ALREADY_EXISTS);
        }

        if (userRepository.existsByUsername(request.username())) {
            throw new AppException(ErrorCode.USER_ALREADY_EXISTS);
        }

        AuthUser user = AuthUser.builder()
                .username(request.username())
                .email(request.email())
                .password(
                        passwordEncoder.encode(request.password())
                )
                .roles(Set.of(UserRole.CUSTOMER))
                .active(true)
                .build();

        user = userRepository.save(user);

        return generateTokenPair(user);
    }

    @Override
    public TokenPair login(LoginRequest request) {

        AuthUser user = userRepository
                .findByEmail(request.email())
                .orElseThrow(
                        () -> new AppException(
                                ErrorCode.USER_NOT_FOUND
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

        return generateTokenPair(user);
    }

    @Override
    public TokenPair refresh(String refreshToken) {

        String email =
                jwtService.validateRefreshTokenAndGetSubject(
                        refreshToken
                );

        AuthUser user = userRepository
                .findByEmail(email)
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

        return generateTokenPair(user);
    }

    private TokenPair generateTokenPair(AuthUser user) {

        String accessToken =
                jwtService.generateAccessToken(user);

        String refreshToken =
                jwtService.generateRefreshToken(user);

        return new TokenPair(
                accessToken,
                refreshToken
        );
    }
}