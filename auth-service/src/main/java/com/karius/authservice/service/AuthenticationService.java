package com.karius.authservice.service;

import com.karius.authservice.dto.request.LoginRequest;
import com.karius.authservice.dto.request.RegisterRequest;
import com.karius.authservice.service.model.TokenPair;

public interface AuthenticationService {

    TokenPair register(RegisterRequest request);

    TokenPair login(LoginRequest request);

    TokenPair refresh(String refreshToken);

    void logout(String refreshToken);
}
