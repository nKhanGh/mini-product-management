package com.karius.authservice.service.impl;

import com.karius.authservice.common.exception.AppException;
import com.karius.authservice.common.exception.ErrorCode;
import com.karius.authservice.entity.AuthUser;
import com.karius.authservice.service.JwtService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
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

    @Value("${jwt.issuer:mini-product-auth}")
    private String issuer;

    @Value("${jwt.audience:mini-product-api}")
    private String audience;

    @Override
    public String generateAccessToken(AuthUser user) {
        return generateToken(user, "access", accessDuration);
    }

    private String generateToken(
            AuthUser user,
            String tokenType,
            long duration
    ) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .jwtID(UUID.randomUUID().toString())
                    .issuer(issuer)
                    .audience(audience)
                    .subject(user.getId().toString())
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
                    new MACSigner(signerKey.getBytes(StandardCharsets.UTF_8))
            );

            return signedJWT.serialize();

        } catch (JOSEException exception) {
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }
}
