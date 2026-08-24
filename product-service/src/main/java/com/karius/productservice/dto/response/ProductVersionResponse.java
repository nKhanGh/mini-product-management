package com.karius.productservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductVersionResponse(
        UUID id,
        UUID productId,
        Integer version,
        String name,
        String description,
        BigDecimal price,
        UUID createdBy,
        Instant createdAt
) {
}
