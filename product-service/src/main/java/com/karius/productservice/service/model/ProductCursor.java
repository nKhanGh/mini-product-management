package com.karius.productservice.service.model;

import java.time.Instant;
import java.util.UUID;

public record ProductCursor(
        Instant createdAt,
        UUID id
) {
}