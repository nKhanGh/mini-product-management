package com.karius.productservice.utils;

import com.karius.productservice.common.exception.AppException;
import com.karius.productservice.common.exception.ErrorCode;
import com.karius.productservice.service.model.ProductCursor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Component
public class CursorCodec {

    public String encode(ProductCursor cursor) {

        String value =
                cursor.createdAt().toEpochMilli()
                        + ":"
                        + cursor.id();

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        value.getBytes(StandardCharsets.UTF_8)
                );
    }

    public ProductCursor decode(String cursor) {

        if (cursor == null || cursor.isBlank()) {
            return null;
        }

        try {
            String decoded =
                    new String(
                            Base64.getUrlDecoder().decode(cursor),
                            StandardCharsets.UTF_8
                    );

            String[] parts = decoded.split(":", 2);

            return new ProductCursor(
                    Instant.ofEpochMilli(
                            Long.parseLong(parts[0])
                    ),
                    UUID.fromString(parts[1])
            );

        } catch (Exception exception) {
            throw new AppException(
                    ErrorCode.INVALID_CURSOR
            );
        }
    }
}