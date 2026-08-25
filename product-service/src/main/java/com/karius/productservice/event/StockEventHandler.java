package com.karius.productservice.event;

import com.karius.productservice.entity.Product;
import com.karius.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Deprecated(forRemoval = true)
@RequiredArgsConstructor
public class StockEventHandler {

    private final MongoTemplate mongoTemplate;
    private final ProductRepository productRepository;

    public void handle(CartStockEvent event) {

        validate(event);

        switch (event.eventType()) {

            case CART_ADD ->
                    deductStock(event);

            case CART_REMOVE ->
                    restoreStock(event);
        }
    }

    private void deductStock(
            CartStockEvent event
    ) {

        Query query = new Query();

        query.addCriteria(
                new Criteria().andOperator(
                        Criteria.where("_id")
                                .is(event.productId()),

                        Criteria.where("isDeleted")
                                .is(false),

                        Criteria.where("stockQuantity")
                                .gte(event.quantity()),

                        Criteria.where("processedStockEventIds")
                                .ne(event.eventId())
                )
        );

        Update update = new Update()
                .inc(
                        "stockQuantity",
                        -event.quantity()
                )
                .addToSet(
                        "processedStockEventIds",
                        event.eventId()
                )
                .set(
                        "updatedAt",
                        Instant.now()
                );

        long modified =
                mongoTemplate
                        .updateFirst(
                                query,
                                update,
                                Product.class
                        )
                        .getModifiedCount();

        if (modified == 1) {

            log.info(
                    "Stock deducted. eventId={}, productId={}, quantity={}",
                    event.eventId(),
                    event.productId(),
                    event.quantity()
            );

            return;
        }

        handleFailedDeduction(event);
    }

    private void restoreStock(
            CartStockEvent event
    ) {

        Query query = new Query();

        query.addCriteria(
                new Criteria().andOperator(
                        Criteria.where("_id")
                                .is(event.productId()),

                        Criteria.where("processedStockEventIds")
                                .ne(event.eventId())
                )
        );

        Update update = new Update()
                .inc(
                        "stockQuantity",
                        event.quantity()
                )
                .addToSet(
                        "processedStockEventIds",
                        event.eventId()
                )
                .set(
                        "updatedAt",
                        Instant.now()
                );

        long modified =
                mongoTemplate
                        .updateFirst(
                                query,
                                update,
                                Product.class
                        )
                        .getModifiedCount();

        if (modified == 1) {

            log.info(
                    "Stock restored. eventId={}, productId={}, quantity={}",
                    event.eventId(),
                    event.productId(),
                    event.quantity()
            );

            return;
        }

        if (isAlreadyProcessed(event)) {

            log.info(
                    "Duplicate stock event ignored. eventId={}",
                    event.eventId()
            );

            return;
        }

        throw new IllegalStateException(
                "Cannot restore stock for product "
                        + event.productId()
        );
    }

    private void handleFailedDeduction(
            CartStockEvent event
    ) {

        Product product =
                productRepository
                        .findById(event.productId())
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "Product not found: "
                                                + event.productId()
                                )
                        );

        if (containsEvent(
                product.getProcessedStockEventIds(),
                event.eventId()
        )) {

            log.info(
                    "Duplicate stock event ignored. eventId={}",
                    event.eventId()
            );

            return;
        }

        if (
                product.getStockQuantity()
                        < event.quantity()
        ) {

            throw new IllegalStateException(
                    "Insufficient stock. productId="
                            + event.productId()
                            + ", requested="
                            + event.quantity()
                            + ", available="
                            + product.getStockQuantity()
            );
        }

        throw new IllegalStateException(
                "Cannot deduct stock for product "
                        + event.productId()
        );
    }

    private boolean isAlreadyProcessed(
            CartStockEvent event
    ) {

        return productRepository
                .findById(event.productId())
                .map(product ->
                        containsEvent(
                                product.getProcessedStockEventIds(),
                                event.eventId()
                        )
                )
                .orElse(false);
    }

    private boolean containsEvent(
            Set<UUID> events,
            UUID eventId
    ) {

        return events != null
                && events.contains(eventId);
    }

    private void validate(
            CartStockEvent event
    ) {

        if (
                event.eventId() == null
                        || event.productId() == null
                        || event.quantity() == null
                        || event.quantity() <= 0
                        || event.eventType() == null
        ) {
            throw new IllegalArgumentException(
                    "Invalid cart stock event"
            );
        }
    }
}
