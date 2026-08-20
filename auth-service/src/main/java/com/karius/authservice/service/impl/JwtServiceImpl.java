package com.karius.authservice.service.impl;

import com.karius.authservice.common.exception.AppException;
import com.karius.authservice.common.exception.ErrorCode;
import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.service.JwtService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtServiceImpl implements JwtService {

    @Value("${jwt.signer-key}")
    private String signerKey;

    @Value("${jwt.access-duration}")
    private long accessDuration;

    @Value("${jwt.refresh-duration}")
    private long refreshDuration;

    @Override
    public String generateAccessToken(AuthUser user) {
        return generateToken(user, "access", accessDuration);
    }

    @Override
    public String generateRefreshToken(AuthUser user) {
        return generateToken(user, "refresh", refreshDuration);
    }

    private String generateToken(
            AuthUser user,
            String tokenType,
            long duration
    ) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .jwtID(UUID.randomUUID().toString())
                    .subject(user.getEmail())
                    .issueTime(new Date())
                    .expirationTime(
                            Date.from(
                                    Instant.now()
                                            .plus(duration, ChronoUnit.SECONDS)
                            )
                    )
                    .claim("userId", user.getId())
                    .claim("roles", user.getRoles())
                    .claim("token_type", tokenType)
                    .build();

            SignedJWT signedJWT = new SignedJWT(
                    new JWSHeader(JWSAlgorithm.HS512),
                    claims
            );

            signedJWT.sign(
                    new MACSigner(signerKey.getBytes())
            );

            return signedJWT.serialize();

        } catch (JOSEException exception) {
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public String validateRefreshTokenAndGetSubject(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);

            boolean verified = jwt.verify(
                    new MACVerifier(signerKey.getBytes())
            );

            if (!verified) {
                throw new AppException(ErrorCode.INVALID_TOKEN);
            }

            JWTClaimsSet claims = jwt.getJWTClaimsSet();

            if (claims.getExpirationTime() == null
                    || claims.getExpirationTime().before(new Date())) {
                throw new AppException(ErrorCode.INVALID_TOKEN);
            }

            String tokenType =
                    (String) claims.getClaim("token_type");

            if (!"refresh".equals(tokenType)) {
                throw new AppException(ErrorCode.INVALID_TOKEN);
            }

            return claims.getSubject();

        } catch (ParseException | JOSEException exception) {
            throw new AppException(ErrorCode.INVALID_TOKEN);
        }
    }
}