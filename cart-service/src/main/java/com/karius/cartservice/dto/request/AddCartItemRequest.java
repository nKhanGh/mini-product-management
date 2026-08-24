package com.karius.cartservice.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddCartItemRequest(

        @NotNull
        UUID productId,

        @NotNull
        @Min(1)
        @Max(1_000)
        Integer quantity

) {
}
