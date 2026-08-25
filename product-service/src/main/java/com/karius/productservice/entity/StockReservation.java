package com.karius.productservice.entity;

import java.time.Instant;
import java.util.UUID;

public record StockReservation(
        UUID reservationId,
        UUID userId,
        Integer quantity,
        StockReservationStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
