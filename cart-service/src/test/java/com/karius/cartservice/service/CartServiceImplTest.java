package com.karius.cartservice.service;

import com.karius.cartservice.client.ProductServiceClient;
import com.karius.cartservice.client.StockReservationClient;
import com.karius.cartservice.common.exception.AppException;
import com.karius.cartservice.common.exception.ErrorCode;
import com.karius.cartservice.common.response.ApiResponse;
import com.karius.cartservice.dto.request.AddCartItemRequest;
import com.karius.cartservice.dto.response.CartResponse;
import com.karius.cartservice.dto.response.ProductResponse;
import com.karius.cartservice.entity.Cart;
import com.karius.cartservice.entity.CartItem;
import com.karius.cartservice.entity.CartStockReservation;
import com.karius.cartservice.repository.CartRepository;
import com.karius.cartservice.service.impl.CartServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CartServiceImplTest {

    private final CartRepository cartRepository = mock(CartRepository.class);
    private final ProductServiceClient productServiceClient = mock(ProductServiceClient.class);
    private final StockReservationClient stockReservationClient = mock(StockReservationClient.class);
    private final Authentication authentication = mock(Authentication.class);
    private final CartServiceImpl service = new CartServiceImpl(
            cartRepository,
            productServiceClient,
            stockReservationClient
    );

    @Test
    void addReservesStockBeforePersistingTheCart() {
        UUID userId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        when(authentication.getName()).thenReturn(userId.toString());
        when(productServiceClient.getProduct(productId))
                .thenReturn(productResponse(productId));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CartResponse response = service.addItem(
                new AddCartItemRequest(productId, 2),
                authentication
        );

        assertThat(response.items()).singleElement()
                .satisfies(item -> assertThat(item.quantity()).isEqualTo(2));
        verify(stockReservationClient).reserve(
                org.mockito.ArgumentMatchers.eq(productId),
                any(UUID.class),
                org.mockito.ArgumentMatchers.eq(2)
        );
    }

    @Test
    void addReleasesReservationWhenCartSaveConflicts() {
        UUID userId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        when(authentication.getName()).thenReturn(userId.toString());
        when(productServiceClient.getProduct(productId))
                .thenReturn(productResponse(productId));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class)))
                .thenThrow(new OptimisticLockingFailureException("conflict"));

        assertThatThrownBy(() -> service.addItem(
                new AddCartItemRequest(productId, 2),
                authentication
        )).isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CART_UPDATE_CONFLICT);

        verify(stockReservationClient).release(
                org.mockito.ArgumentMatchers.eq(productId),
                any(UUID.class)
        );
    }

    @Test
    void removeMarksItemPendingBeforeReleasingStock() {
        UUID userId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        Cart cart = cart(userId, CartItem.builder()
                .productId(productId)
                .productName("Product")
                .unitPrice(BigDecimal.TEN)
                .quantity(2)
                .stockReservations(new ArrayList<>(List.of(
                        new CartStockReservation(reservationId, 2)
                )))
                .build());

        when(authentication.getName()).thenReturn(userId.toString());
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CartResponse response = service.removeItem(productId, authentication);

        assertThat(response.items()).isEmpty();
        verify(stockReservationClient).release(productId, reservationId);
    }

    @Test
    void rejectsLegacyItemsInsteadOfSilentlyLosingReservedStock() {
        UUID userId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        CartItem legacyItem = CartItem.builder()
                .productId(productId)
                .productName("Legacy")
                .unitPrice(BigDecimal.ONE)
                .quantity(1)
                .stockReservations(null)
                .build();

        when(authentication.getName()).thenReturn(userId.toString());
        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.of(cart(userId, legacyItem)));

        assertThatThrownBy(() -> service.removeItem(productId, authentication))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CART_MIGRATION_REQUIRED);

        verify(stockReservationClient, never()).release(any(), any());
    }

    private ApiResponse<ProductResponse> productResponse(UUID productId) {
        return ApiResponse.<ProductResponse>builder()
                .code(200)
                .result(new ProductResponse(
                        productId,
                        "Product",
                        "Description",
                        BigDecimal.TEN,
                        10,
                        true
                ))
                .build();
    }

    private Cart cart(UUID userId, CartItem item) {
        return Cart.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .items(new ArrayList<>(List.of(item)))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }
}
