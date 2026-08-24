package com.karius.cartservice.entity;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {

    private UUID productId;

    private String productName;

    private BigDecimal unitPrice;

    private Integer quantity;

    @Builder.Default
    private List<CartStockReservation> stockReservations =
            new ArrayList<>();

    private boolean pendingRemoval;
}
