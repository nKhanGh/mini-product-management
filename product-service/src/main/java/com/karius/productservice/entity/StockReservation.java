package com.karius.productservice.entity;

import java.time.Instant;
import java.util.UUID;

public record StockReservation(
        UUID reservationId,
        Integer quantity,
        Instant createdAt
) {
}
