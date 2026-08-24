package com.karius.productservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String productGroupCode,
        String name,
        String description,
        BigDecimal price,
        Integer stockQuantity,
        boolean isPublic,
        UUID ownerId,
        Integer currentVersion,
        Instant createdAt,
        Instant updatedAt
) {
}
