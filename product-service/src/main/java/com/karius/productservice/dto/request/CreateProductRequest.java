package com.karius.productservice.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateProductRequest(

        @NotBlank
        @Size(max = 150)
        String name,

        @Size(max = 2000)
        String description,

        @NotNull
        @DecimalMin("0.0")
        @Digits(integer = 12, fraction = 2)
        BigDecimal price,

        @NotNull
        @Min(0)
        @Max(1_000_000)
        Integer stockQuantity,

        boolean isPublic

) {
}
