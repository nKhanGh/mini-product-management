package com.karius.cartservice.entity;

import java.util.UUID;

public record CartStockReservation(
        UUID reservationId,
        Integer quantity
) {
}
