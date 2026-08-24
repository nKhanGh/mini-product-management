package com.karius.cartservice.client;

import com.karius.cartservice.common.response.ApiResponse;
import com.karius.cartservice.dto.request.ReserveStockRequest;
import com.karius.cartservice.dto.response.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.UUID;

@FeignClient(
        name = "product-service",
        url = "${services.product.url}"
)
public interface ProductServiceClient {

    @GetMapping("/products/{productId}")
    ApiResponse<ProductResponse> getProduct(
            @PathVariable("productId") UUID productId
    );

    @PutMapping("/internal/products/{productId}/stock-reservations/{reservationId}")
    void reserveStock(
            @PathVariable("productId") UUID productId,
            @PathVariable("reservationId") UUID reservationId,
            @RequestHeader("X-Internal-Service-Key") String internalServiceKey,
            @RequestBody ReserveStockRequest request
    );

    @DeleteMapping("/internal/products/{productId}/stock-reservations/{reservationId}")
    void releaseStock(
            @PathVariable("productId") UUID productId,
            @PathVariable("reservationId") UUID reservationId,
            @RequestHeader("X-Internal-Service-Key") String internalServiceKey
    );
}
