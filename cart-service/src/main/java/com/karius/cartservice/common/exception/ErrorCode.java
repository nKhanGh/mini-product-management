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

    SQS_PUBLISH_FAILED(
            "CART_007",
            "Unable to publish stock event",
            HttpStatus.SERVICE_UNAVAILABLE
    ),

    CART_UPDATE_CONFLICT(
            "CART_008",
            "Cart was updated concurrently; please retry",
            HttpStatus.CONFLICT
    ),

    CART_MIGRATION_REQUIRED(
            "CART_009",
            "Cart contains legacy stock data and must be rebuilt",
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
