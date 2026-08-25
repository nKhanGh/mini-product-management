package com.karius.productservice.event;

import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.StockReservation;
import com.karius.productservice.entity.StockReservationStatus;
import com.karius.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationStockEventHandler {

    private final MongoTemplate mongoTemplate;
    private final ProductRepository productRepository;

    public void handle(CartStockEvent event) {
        validate(event);
        switch (event.eventType()) {
            case CART_ADD -> reserve(event);
            case CART_REMOVE -> release(event);
        }
    }

    private void reserve(CartStockEvent event) {
        Instant now = Instant.now();
        StockReservation reservation = new StockReservation(
                event.reservationId(),
                event.userId(),
                event.quantity(),
                StockReservationStatus.RESERVED,
                now,
                now
        );
        StockResultEvent reserved = result(
                event,
                StockResultType.STOCK_RESERVED,
                null,
                now
        );

        Query reserveQuery = Query.query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(event.productId()),
                        Criteria.where("isDeleted").is(false),
                        Criteria.where("stockQuantity").gte(event.quantity()),
                        Criteria.where("stockReservations.reservationId")
                                .ne(event.reservationId())
                )
        );
        Update reserveUpdate = new Update()
                .inc("stockQuantity", -event.quantity())
                .inc("lockVersion", 1)
                .push("stockReservations", reservation)
                .push("outboxEvents", reserved)
                .set("updatedAt", now);

        if (mongoTemplate.updateFirst(
                reserveQuery,
                reserveUpdate,
                Product.class
        ).getModifiedCount() == 1) {
            return;
        }

        Product product = getProduct(event.productId());
        StockReservation existing = findReservation(product, event.reservationId());
        if (existing != null) {
            return;
        }

        String reason = product.isDeleted()
                ? "PRODUCT_NOT_AVAILABLE"
                : "INSUFFICIENT_STOCK";
        StockReservation rejected = new StockReservation(
                event.reservationId(),
                event.userId(),
                event.quantity(),
                StockReservationStatus.REJECTED,
                now,
                now
        );
        StockResultEvent rejectedResult = result(
                event,
                StockResultType.STOCK_REJECTED,
                reason,
                now
        );
        Query rejectQuery = Query.query(
                Criteria.where("_id").is(event.productId())
                        .and("stockReservations.reservationId")
                        .ne(event.reservationId())
        );
        Update rejectUpdate = new Update()
                .inc("lockVersion", 1)
                .push("stockReservations", rejected)
                .push("outboxEvents", rejectedResult)
                .set("updatedAt", now);
        mongoTemplate.updateFirst(rejectQuery, rejectUpdate, Product.class);
    }

    private void release(CartStockEvent event) {
        Instant now = Instant.now();
        StockResultEvent released = result(
                event,
                StockResultType.STOCK_RELEASED,
                null,
                now
        );
        Criteria reservedReservation = Criteria.where("stockReservations")
                .elemMatch(
                        Criteria.where("reservationId").is(event.reservationId())
                                .and("status").is(StockReservationStatus.RESERVED)
                );
        Query releaseReservedQuery = Query.query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(event.productId()),
                        reservedReservation
                )
        );
        Update releaseReservedUpdate = new Update()
                .inc("stockQuantity", event.quantity())
                .inc("lockVersion", 1)
                .set("stockReservations.$.status", StockReservationStatus.RELEASED)
                .set("stockReservations.$.updatedAt", now)
                .push("outboxEvents", released)
                .set("updatedAt", now);

        if (mongoTemplate.updateFirst(
                releaseReservedQuery,
                releaseReservedUpdate,
                Product.class
        ).getModifiedCount() == 1) {
            return;
        }

        Product product = getProduct(event.productId());
        StockReservation existing = findReservation(product, event.reservationId());
        if (existing == null) {
            cancelUnknownReservation(event, released, now);
            return;
        }

        if (existing.status() == StockReservationStatus.REJECTED) {
            cancelRejectedReservation(event, released, now);
        }
    }

    private void cancelUnknownReservation(
            CartStockEvent event,
            StockResultEvent released,
            Instant now
    ) {
        StockReservation cancelled = new StockReservation(
                event.reservationId(),
                event.userId(),
                event.quantity(),
                StockReservationStatus.CANCELLED,
                now,
                now
        );
        Query query = Query.query(
                Criteria.where("_id").is(event.productId())
                        .and("stockReservations.reservationId")
                        .ne(event.reservationId())
        );
        Update update = new Update()
                .inc("lockVersion", 1)
                .push("stockReservations", cancelled)
                .push("outboxEvents", released)
                .set("updatedAt", now);
        mongoTemplate.updateFirst(query, update, Product.class);
    }

    private void cancelRejectedReservation(
            CartStockEvent event,
            StockResultEvent released,
            Instant now
    ) {
        Criteria rejectedReservation = Criteria.where("stockReservations")
                .elemMatch(
                        Criteria.where("reservationId").is(event.reservationId())
                                .and("status").is(StockReservationStatus.REJECTED)
                );
        Query query = Query.query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(event.productId()),
                        rejectedReservation
                )
        );
        Update update = new Update()
                .inc("lockVersion", 1)
                .set("stockReservations.$.status", StockReservationStatus.CANCELLED)
                .set("stockReservations.$.updatedAt", now)
                .push("outboxEvents", released)
                .set("updatedAt", now);
        mongoTemplate.updateFirst(query, update, Product.class);
    }

    private Product getProduct(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new IllegalStateException(
                        "Product not found: " + productId
                ));
    }

    private StockReservation findReservation(Product product, UUID reservationId) {
        if (product.getStockReservations() == null) {
            return null;
        }
        return product.getStockReservations().stream()
                .filter(reservation ->
                        reservation.reservationId().equals(reservationId)
                )
                .findFirst()
                .orElse(null);
    }

    private StockResultEvent result(
            CartStockEvent event,
            StockResultType type,
            String reason,
            Instant now
    ) {
        return new StockResultEvent(
                UUID.randomUUID(),
                event.reservationId(),
                event.productId(),
                event.userId(),
                event.quantity(),
                type,
                reason,
                now
        );
    }

    private void validate(CartStockEvent event) {
        if (event.eventId() == null
                || event.reservationId() == null
                || event.productId() == null
                || event.userId() == null
                || event.quantity() == null
                || event.quantity() <= 0
                || event.eventType() == null) {
            throw new IllegalArgumentException("Invalid cart stock event");
        }
    }
}
