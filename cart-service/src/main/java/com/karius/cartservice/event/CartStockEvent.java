package com.karius.cartservice.event;

import com.karius.cartservice.enums.EventType;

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
    public CartStockEvent(
            UUID eventId,
            UUID productId,
            Integer quantity,
            UUID userId,
            EventType eventType,
            Instant occurredAt
    ) {
        this(
                eventId,
                eventId,
                productId,
                quantity,
                userId,
                eventType,
                occurredAt
        );
    }
}
