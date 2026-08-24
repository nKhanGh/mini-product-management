package com.karius.cartservice.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    INVALID_TOKEN(
            "AUTH_005",
            "Invalid or expired token",
            HttpStatus.UNAUTHORIZED
    ),

    VALIDATION_FAILED(
            "COMMON_001",
            "Validation failed",
            HttpStatus.BAD_REQUEST
    ),

    ACCESS_DENIED(
            "AUTH_006",
            "You do not have permission",
            HttpStatus.FORBIDDEN
    ),

    BAD_REQUEST(
            "COMMON_002",
            "Bad request",
            HttpStatus.BAD_REQUEST
    ),

    CONFLICT(
            "COMMON_003",
            "The resource was changed by another request",
            HttpStatus.CONFLICT
    ),

    INTERNAL_SERVER_ERROR(
            "COMMON_999",
            "Internal server error",
            HttpStatus.INTERNAL_SERVER_ERROR
    ),

    CART_NOT_FOUND(
            "CART_001",
            "Cart not found",
            HttpStatus.NOT_FOUND
    ),

    CART_ITEM_NOT_FOUND(
            "CART_002",
            "Cart item not found",
            HttpStatus.NOT_FOUND
    ),

    INSUFFICIENT_STOCK(
            "CART_003",
            "Insufficient stock",
            HttpStatus.BAD_REQUEST
    ),

    PRODUCT_NOT_FOUND(
            "CART_004",
            "Product not found",
            HttpStatus.NOT_FOUND
    ),

    PRODUCT_NOT_AVAILABLE(
            "CART_005",
            "Product is not available",
            HttpStatus.BAD_REQUEST
    ),

    PRODUCT_SERVICE_UNAVAILABLE(
            "CART_006",
            "Product service unavailable",
            HttpStatus.BAD_GATEWAY
    ),

    CART_QUANTITY_LIMIT_EXCEEDED(
            "CART_008",
            "A cart item cannot exceed 1000 units",
            HttpStatus.BAD_REQUEST
    ),

    CART_UPDATE_CONFLICT(
            "CART_009",
            "Cart was changed by another request; please retry",
            HttpStatus.CONFLICT
    ),

    INVENTORY_SYNC_FAILED(
            "CART_010",
            "Unable to synchronize inventory; please retry",
            HttpStatus.SERVICE_UNAVAILABLE
    ),

    CART_MIGRATION_REQUIRED(
            "CART_011",
            "This cart predates stock reservations and must be reset",
            HttpStatus.CONFLICT
    );

    private final String code;
    private final String message;
    private final HttpStatus status;

    ErrorCode(
            String code,
            String message,
            HttpStatus status
    ) {
        this.code = code;
        this.message = message;
        this.status = status;
    }
}
