package com.karius.productservice.event;

import java.time.Instant;
import java.util.UUID;

public record CartStockEvent(
        UUID eventId,
        UUID reservationId,
        UUID productId,
        Integer quantity,
        UUID userId,
        EventType eventType,
        Instant occurredAt
) {
}
