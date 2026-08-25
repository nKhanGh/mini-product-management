package com.karius.cartservice.event;

import com.karius.cartservice.entity.Cart;
import com.karius.cartservice.entity.CartItem;
import com.karius.cartservice.entity.CartStockReservation;
import com.karius.cartservice.enums.ReservationStatus;
import com.karius.cartservice.repository.CartRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StockResultHandlerTest {

    private final CartRepository cartRepository = mock(CartRepository.class);
    private final StockResultHandler handler =
            new StockResultHandler(cartRepository);

    @Test
    void confirmsPendingReservation() {
        Fixture fixture = fixture(ReservationStatus.PENDING, 2);
        when(cartRepository.findByUserId(fixture.userId()))
                .thenReturn(Optional.of(fixture.cart()));
        when(cartRepository.save(any(Cart.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        handler.handle(fixture.result(StockResultType.STOCK_RESERVED));

        assertEquals(
                ReservationStatus.RESERVED,
                fixture.item().getStockReservations().getFirst().status()
        );
        assertEquals(2, fixture.item().getQuantity());
    }

    @Test
    void rejectionRemovesOnlyUnreservedQuantity() {
        Fixture fixture = fixture(ReservationStatus.PENDING, 2);
        when(cartRepository.findByUserId(fixture.userId()))
                .thenReturn(Optional.of(fixture.cart()));
        when(cartRepository.save(any(Cart.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        handler.handle(fixture.result(StockResultType.STOCK_REJECTED));

        assertEquals(0, fixture.item().getQuantity());
        assertTrue(fixture.cart().getItems().isEmpty());
    }

    @Test
    void reserveThenReleaseResultKeepsRemoveIdempotent() {
        Fixture fixture = fixture(ReservationStatus.PENDING_RELEASE, 0);
        when(cartRepository.findByUserId(fixture.userId()))
                .thenReturn(Optional.of(fixture.cart()));
        when(cartRepository.save(any(Cart.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        handler.handle(fixture.result(StockResultType.STOCK_RESERVED));
        assertEquals(
                ReservationStatus.PENDING_RELEASE,
                fixture.item().getStockReservations().getFirst().status()
        );

        handler.handle(fixture.result(StockResultType.STOCK_RELEASED));
        assertTrue(fixture.cart().getItems().isEmpty());
    }

    private Fixture fixture(ReservationStatus status, int quantity) {
        UUID userId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        CartStockReservation reservation = new CartStockReservation(
                reservationId,
                2,
                status,
                Instant.now()
        );
        CartItem item = CartItem.builder()
                .productId(productId)
                .productName("Product")
                .unitPrice(BigDecimal.TEN)
                .quantity(quantity)
                .stockReservations(new ArrayList<>(List.of(reservation)))
                .build();
        Cart cart = Cart.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .items(new ArrayList<>(List.of(item)))
                .outboxEvents(new ArrayList<>())
                .build();
        return new Fixture(cart, item, userId, productId, reservationId);
    }

    private record Fixture(
            Cart cart,
            CartItem item,
            UUID userId,
            UUID productId,
            UUID reservationId
    ) {
        StockResultEvent result(StockResultType type) {
            return new StockResultEvent(
                    UUID.randomUUID(),
                    reservationId,
                    productId,
                    userId,
                    2,
                    type,
                    type == StockResultType.STOCK_REJECTED
                            ? "INSUFFICIENT_STOCK"
                            : null,
                    Instant.now()
            );
        }
    }
}
