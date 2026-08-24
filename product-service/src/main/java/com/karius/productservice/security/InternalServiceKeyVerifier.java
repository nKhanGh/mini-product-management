package com.karius.productservice.security;

import com.karius.productservice.common.exception.AppException;
import com.karius.productservice.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalServiceKeyVerifier {

    private final byte[] expectedKey;

    public InternalServiceKeyVerifier(
            @Value("${security.internal-service-key:}") String expectedKey
    ) {
        this.expectedKey = expectedKey.getBytes(StandardCharsets.UTF_8);
    }

    public void verify(String providedKey) {
        byte[] provided = providedKey == null
                ? new byte[0]
                : providedKey.getBytes(StandardCharsets.UTF_8);

        if (expectedKey.length == 0
                || !MessageDigest.isEqual(expectedKey, provided)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }
    }
}
