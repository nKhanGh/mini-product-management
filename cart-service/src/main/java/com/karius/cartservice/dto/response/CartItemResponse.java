package com.karius.cartservice.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemResponse(
        UUID productId,
        String productName,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal subtotal,
        String reservationStatus
) {
    public CartItemResponse(
            UUID productId,
            String productName,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal subtotal
    ) {
        this(
                productId,
                productName,
                unitPrice,
                quantity,
                subtotal,
                "LEGACY"
        );
    }
}
