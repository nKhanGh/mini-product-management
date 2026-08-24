package com.karius.authservice.service;

import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.service.model.IssuedAccessToken;

public interface JwtService {

    IssuedAccessToken generateAccessToken(AuthUser user);
}
