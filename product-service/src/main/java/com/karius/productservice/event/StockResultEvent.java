package com.karius.productservice.event;

import java.time.Instant;
import java.util.UUID;

public record StockResultEvent(
        UUID resultEventId,
        UUID reservationId,
        UUID productId,
        UUID userId,
        Integer quantity,
        StockResultType resultType,
        String reason,
        Instant occurredAt
) {
}
