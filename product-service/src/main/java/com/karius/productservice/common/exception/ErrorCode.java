package com.karius.productservice.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    USER_ALREADY_EXISTS(
            "AUTH_001",
            "User already exists",
            HttpStatus.CONFLICT
    ),

    USER_NOT_FOUND(
            "AUTH_002",
            "User not found",
            HttpStatus.NOT_FOUND
    ),

    INVALID_CREDENTIALS(
            "AUTH_003",
            "Invalid email or password",
            HttpStatus.UNAUTHORIZED
    ),

    USER_DEACTIVATED(
            "AUTH_004",
            "User is deactivated",
            HttpStatus.FORBIDDEN
    ),

    INVALID_TOKEN(
            "AUTH_005",
            "Invalid or expired token",
            HttpStatus.UNAUTHORIZED
    ),

    INVALID_ROLE_OPERATION(
            "AUTH_007",
            "Invalid role operation",
            HttpStatus.BAD_REQUEST
    ),

    ACCESS_DENIED(
            "AUTH_006",
            "You do not have permission",
            HttpStatus.FORBIDDEN
    ),

    VALIDATION_FAILED(
            "COMMON_001",
            "Validation failed",
            HttpStatus.BAD_REQUEST
    ),

    BAD_REQUEST(
            "COMMON_002",
            "Bad request",
            HttpStatus.BAD_REQUEST
    ),

    CONFLICT(
            "COMMON_005",
            "The resource was changed by another request",
            HttpStatus.CONFLICT
    ),

    INTERNAL_SERVER_ERROR(
            "COMMON_999",
            "Internal server error",
            HttpStatus.INTERNAL_SERVER_ERROR
    ), PRODUCT_NOT_FOUND("PRODUCT_001", "Product not found" , HttpStatus.NOT_FOUND),

    PRODUCT_NOT_AVAILABLE(
            "PRODUCT_002",
            "Product is not available",
            HttpStatus.CONFLICT
    ),

    INSUFFICIENT_STOCK(
            "PRODUCT_003",
            "Insufficient stock",
            HttpStatus.CONFLICT
    ),

    STOCK_RESERVATION_CONFLICT(
            "PRODUCT_004",
            "Stock reservation conflict",
            HttpStatus.CONFLICT
    ),

    INVALID_CURSOR("COMMON_003", "Invalid cursor" ,  HttpStatus.BAD_REQUEST),
    INVALID_PAGE_SIZE("COMMON_004", "Invalid page size", HttpStatus.BAD_REQUEST );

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
