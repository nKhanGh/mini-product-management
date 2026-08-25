package com.karius.cartservice.event;

import com.karius.cartservice.entity.Cart;
import com.karius.cartservice.entity.CartItem;
import com.karius.cartservice.entity.CartStockReservation;
import com.karius.cartservice.enums.ReservationStatus;
import com.karius.cartservice.repository.CartRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockResultHandler {

    private static final int MAX_UPDATE_ATTEMPTS = 3;

    private final CartRepository cartRepository;

    public void handle(StockResultEvent event) {
        validate(event);

        for (int attempt = 1; attempt <= MAX_UPDATE_ATTEMPTS; attempt++) {
            Cart cart = cartRepository.findByUserId(event.userId()).orElse(null);
            if (cart == null) {
                return;
            }

            CartItem item = findItem(cart, event);
            if (item == null || item.getStockReservations() == null) {
                return;
            }

            int reservationIndex = findReservationIndex(item, event);
            if (reservationIndex < 0) {
                return;
            }

            applyResult(cart, item, reservationIndex, event);
            cart.setUpdatedAt(Instant.now());

            try {
                cartRepository.save(cart);
                return;
            } catch (OptimisticLockingFailureException exception) {
                if (attempt == MAX_UPDATE_ATTEMPTS) {
                    throw exception;
                }
            }
        }
    }

    private void applyResult(
            Cart cart,
            CartItem item,
            int reservationIndex,
            StockResultEvent event
    ) {
        CartStockReservation reservation =
                item.getStockReservations().get(reservationIndex);

        switch (event.resultType()) {
            case STOCK_RESERVED -> {
                if (reservation.status() == ReservationStatus.PENDING) {
                    item.getStockReservations().set(
                            reservationIndex,
                            reservation.withStatus(ReservationStatus.RESERVED)
                    );
                }
            }
            case STOCK_REJECTED -> {
                if (reservation.status() == ReservationStatus.PENDING) {
                    item.setQuantity(Math.max(
                            0,
                            item.getQuantity() - reservation.quantity()
                    ));
                }
                item.getStockReservations().remove(reservationIndex);
                log.info(
                        "Stock reservation rejected. reservationId={}, reason={}",
                        event.reservationId(),
                        event.reason()
                );
            }
            case STOCK_RELEASED ->
                    item.getStockReservations().remove(reservationIndex);
        }

        if (item.getStockReservations().isEmpty()) {
            if (cart.getItems() == null) {
                cart.setItems(new ArrayList<>());
            } else {
                cart.getItems().remove(item);
            }
        }
    }

    private CartItem findItem(Cart cart, StockResultEvent event) {
        if (cart.getItems() == null) {
            return null;
        }
        return cart.getItems().stream()
                .filter(item -> item.getProductId().equals(event.productId()))
                .findFirst()
                .orElse(null);
    }

    private int findReservationIndex(
            CartItem item,
            StockResultEvent event
    ) {
        for (int index = 0; index < item.getStockReservations().size(); index++) {
            if (item.getStockReservations().get(index).reservationId()
                    .equals(event.reservationId())) {
                return index;
            }
        }
        return -1;
    }

    private void validate(StockResultEvent event) {
        if (event.resultEventId() == null
                || event.reservationId() == null
                || event.productId() == null
                || event.userId() == null
                || event.quantity() == null
                || event.quantity() <= 0
                || event.resultType() == null) {
            throw new IllegalArgumentException("Invalid stock result event");
        }
    }
}
