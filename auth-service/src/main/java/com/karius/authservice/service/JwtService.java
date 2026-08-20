package com.karius.authservice.service;

import com.karius.authservice.entity.AuthUser;

public interface JwtService {

    String generateAccessToken(AuthUser user);

    String generateRefreshToken(AuthUser user);

    String validateRefreshTokenAndGetSubject(String token);
}