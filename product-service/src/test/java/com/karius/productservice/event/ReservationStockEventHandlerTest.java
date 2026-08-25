package com.karius.productservice.event;

import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.StockReservation;
import com.karius.productservice.entity.StockReservationStatus;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationStockEventHandlerTest {

    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ReservationStockEventHandler handler =
            new ReservationStockEventHandler(mongoTemplate, productRepository);

    @Test
    void atomicReserveCompletesInOneUpdate() {
        CartStockEvent event = event(EventType.CART_ADD);
        when(mongoTemplate.updateFirst(
                any(Query.class),
                any(Update.class),
                eq(Product.class)
        )).thenReturn(result(1));

        handler.handle(event);

        verify(mongoTemplate, times(1)).updateFirst(
                any(Query.class),
                any(Update.class),
                eq(Product.class)
        );
    }

    @Test
    void insufficientStockPersistsRejectionResult() {
        CartStockEvent event = event(EventType.CART_ADD);
        Product product = Product.builder()
                .id(event.productId())
                .stockQuantity(0)
                .stockReservations(new ArrayList<>())
                .outboxEvents(new ArrayList<>())
                .build();
        when(mongoTemplate.updateFirst(
                any(Query.class),
                any(Update.class),
                eq(Product.class)
        )).thenReturn(result(0), result(1));
        when(productRepository.findById(event.productId()))
                .thenReturn(Optional.of(product));

        handler.handle(event);

        verify(mongoTemplate, times(2)).updateFirst(
                any(Query.class),
                any(Update.class),
                eq(Product.class)
        );
    }

    @Test
    void addAfterEarlyRemoveDoesNotDeductStock() {
        CartStockEvent event = event(EventType.CART_ADD);
        StockReservation cancelled = new StockReservation(
                event.reservationId(),
                event.userId(),
                event.quantity(),
                StockReservationStatus.CANCELLED,
                Instant.now(),
                Instant.now()
        );
        Product product = Product.builder()
                .id(event.productId())
                .stockQuantity(10)
                .stockReservations(new ArrayList<>(List.of(cancelled)))
                .outboxEvents(new ArrayList<>())
                .build();
        when(mongoTemplate.updateFirst(
                any(Query.class),
                any(Update.class),
                eq(Product.class)
        )).thenReturn(result(0));
        when(productRepository.findById(event.productId()))
                .thenReturn(Optional.of(product));

        handler.handle(event);

        verify(mongoTemplate, times(1)).updateFirst(
                any(Query.class),
                any(Update.class),
                eq(Product.class)
        );
    }

    private CartStockEvent event(EventType type) {
        return new CartStockEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                2,
                UUID.randomUUID(),
                type,
                Instant.now()
        );
    }

    private UpdateResult result(long modifiedCount) {
        UpdateResult result = mock(UpdateResult.class);
        when(result.getModifiedCount()).thenReturn(modifiedCount);
        return result;
    }
}
