package com.karius.cartservice.entity;

import lombok.*;

import java.math.BigDecimal;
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
}