package com.karius.cartservice.entity;

import com.karius.cartservice.enums.ReservationStatus;

import java.time.Instant;
import java.util.UUID;

public record CartStockReservation(
        UUID reservationId,
        Integer quantity,
        ReservationStatus status,
        Instant createdAt
) {
    public CartStockReservation withStatus(ReservationStatus nextStatus) {
        return new CartStockReservation(
                reservationId,
                quantity,
                nextStatus,
                createdAt
        );
    }
}
