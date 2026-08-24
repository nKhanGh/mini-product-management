package com.karius.cartservice.client;

import com.karius.cartservice.common.exception.AppException;
import com.karius.cartservice.common.exception.ErrorCode;
import com.karius.cartservice.dto.request.ReserveStockRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StockReservationClient {

    private final ProductServiceClient productServiceClient;

    @Value("${security.internal-service-key:}")
    private String internalServiceKey;

    public void reserve(
            UUID productId,
            UUID reservationId,
            int quantity
    ) {
        try {
            productServiceClient.reserveStock(
                    productId,
                    reservationId,
                    internalServiceKey,
                    new ReserveStockRequest(quantity)
            );
        } catch (feign.FeignException.NotFound exception) {
            throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
        } catch (feign.FeignException.Conflict exception) {
            throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
        } catch (feign.FeignException exception) {
            throw new AppException(ErrorCode.PRODUCT_SERVICE_UNAVAILABLE);
        }
    }

    public void release(
            UUID productId,
            UUID reservationId
    ) {
        try {
            productServiceClient.releaseStock(
                    productId,
                    reservationId,
                    internalServiceKey
            );
        } catch (feign.FeignException exception) {
            throw new AppException(ErrorCode.INVENTORY_SYNC_FAILED);
        }
    }
}
