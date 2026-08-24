package com.karius.productservice.service;

import com.karius.productservice.common.exception.AppException;
import com.karius.productservice.common.exception.ErrorCode;
import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.StockReservation;
import com.karius.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockReservationService {

    private final MongoTemplate mongoTemplate;
    private final ProductRepository productRepository;

    public void reserve(
            UUID productId,
            UUID reservationId,
            int quantity
    ) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("_id").is(productId),
                Criteria.where("isDeleted").is(false),
                Criteria.where("isPublic").is(true),
                Criteria.where("stockQuantity").gte(quantity),
                Criteria.where("stockReservations.reservationId").ne(reservationId)
        ));

        StockReservation reservation = new StockReservation(
                reservationId,
                quantity,
                Instant.now()
        );

        Update update = new Update()
                .inc("stockQuantity", -quantity)
                .push("stockReservations", reservation)
                .set("updatedAt", Instant.now());

        if (mongoTemplate.updateFirst(query, update, Product.class)
                .getModifiedCount() == 1) {
            return;
        }

        Product product = getAvailableProduct(productId);
        StockReservation existing = findReservation(product, reservationId);

        if (existing != null) {
            if (existing.quantity() == quantity) {
                return;
            }
            throw new AppException(ErrorCode.STOCK_RESERVATION_CONFLICT);
        }

        if (product.getStockQuantity() < quantity) {
            throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
        }

        throw new AppException(ErrorCode.STOCK_RESERVATION_CONFLICT);
    }

    public void release(
            UUID productId,
            UUID reservationId
    ) {
        Product product = getProduct(productId);
        StockReservation reservation = findReservation(product, reservationId);

        if (reservation == null) {
            return;
        }

        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("_id").is(productId),
                Criteria.where("stockReservations").elemMatch(
                        Criteria.where("reservationId").is(reservationId)
                                .and("quantity").is(reservation.quantity())
                )
        ));

        Update update = new Update()
                .inc("stockQuantity", reservation.quantity())
                .pull("stockReservations", Query.query(
                        Criteria.where("reservationId").is(reservationId)
                ).getQueryObject())
                .set("updatedAt", Instant.now());

        if (mongoTemplate.updateFirst(query, update, Product.class)
                .getModifiedCount() == 1) {
            return;
        }

        Product current = getProduct(productId);
        if (findReservation(current, reservationId) == null) {
            return;
        }

        throw new AppException(ErrorCode.STOCK_RESERVATION_CONFLICT);
    }

    private Product getAvailableProduct(UUID productId) {
        Product product = getProduct(productId);
        if (product.isDeleted() || !product.isPublic()) {
            throw new AppException(ErrorCode.PRODUCT_NOT_AVAILABLE);
        }
        return product;
    }

    private Product getProduct(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    private StockReservation findReservation(
            Product product,
            UUID reservationId
    ) {
        List<StockReservation> reservations = product.getStockReservations();
        if (reservations == null) {
            return null;
        }
        return reservations.stream()
                .filter(item -> reservationId.equals(item.reservationId()))
                .findFirst()
                .orElse(null);
    }
}
