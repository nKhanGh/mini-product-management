package com.karius.authservice.service;

import com.karius.authservice.entity.AuthUser;

public interface JwtService {

    String generateAccessToken(AuthUser user);
}