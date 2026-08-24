package com.karius.productservice.controller;

import com.karius.productservice.dto.request.ReserveStockRequest;
import com.karius.productservice.security.InternalServiceKeyVerifier;
import com.karius.productservice.service.StockReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/products/{productId}/stock-reservations")
@RequiredArgsConstructor
public class InternalStockController {

    public static final String INTERNAL_SERVICE_KEY_HEADER =
            "X-Internal-Service-Key";

    private final StockReservationService stockReservationService;
    private final InternalServiceKeyVerifier keyVerifier;

    @PutMapping("/{reservationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reserve(
            @PathVariable UUID productId,
            @PathVariable UUID reservationId,
            @Valid @RequestBody ReserveStockRequest request,
            @RequestHeader(
                    value = INTERNAL_SERVICE_KEY_HEADER,
                    required = false
            ) String internalServiceKey
    ) {
        keyVerifier.verify(internalServiceKey);
        stockReservationService.reserve(
                productId,
                reservationId,
                request.quantity()
        );
    }

    @DeleteMapping("/{reservationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(
            @PathVariable UUID productId,
            @PathVariable UUID reservationId,
            @RequestHeader(
                    value = INTERNAL_SERVICE_KEY_HEADER,
                    required = false
            ) String internalServiceKey
    ) {
        keyVerifier.verify(internalServiceKey);
        stockReservationService.release(productId, reservationId);
    }
}
