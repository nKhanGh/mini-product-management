package com.karius.productservice.service;

import com.karius.productservice.common.exception.AppException;
import com.karius.productservice.common.exception.ErrorCode;
import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.StockReservation;
import com.karius.productservice.repository.ProductRepository;
import com.mongodb.client.result.UpdateResult;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StockReservationServiceTest {

    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final StockReservationService service = new StockReservationService(
            mongoTemplate,
            productRepository
    );

    @Test
    void reserveIsIdempotentForTheSameReservationAndQuantity() {
        UUID productId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        Product product = availableProduct(2);
        product.setStockReservations(List.of(new StockReservation(
                reservationId,
                3,
                Instant.now()
        )));

        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class),
                org.mockito.ArgumentMatchers.eq(Product.class)))
                .thenReturn(UpdateResult.acknowledged(0, 0L, null));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        service.reserve(productId, reservationId, 3);
    }

    @Test
    void reserveRejectsWhenAvailableStockIsTooLow() {
        UUID productId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class),
                org.mockito.ArgumentMatchers.eq(Product.class)))
                .thenReturn(UpdateResult.acknowledged(0, 0L, null));
        when(productRepository.findById(productId))
                .thenReturn(Optional.of(availableProduct(2)));

        assertThatThrownBy(() -> service.reserve(productId, reservationId, 3))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_STOCK);
    }

    @Test
    void releaseDoesNotIncreaseStockForAnUnknownReservation() {
        UUID productId = UUID.randomUUID();

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(availableProduct(10)));

        service.release(productId, UUID.randomUUID());

        verify(mongoTemplate, never()).updateFirst(
                any(Query.class),
                any(Update.class),
                org.mockito.ArgumentMatchers.eq(Product.class)
        );
    }

    private Product availableProduct(int stock) {
        return Product.builder()
                .id(UUID.randomUUID())
                .stockQuantity(stock)
                .isPublic(true)
                .isDeleted(false)
                .stockReservations(new ArrayList<>())
                .build();
    }
}
