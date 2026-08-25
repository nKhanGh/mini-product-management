package com.karius.cartservice.service.impl;

import com.karius.cartservice.client.ProductServiceClient;
import com.karius.cartservice.common.exception.AppException;
import com.karius.cartservice.common.exception.ErrorCode;
import com.karius.cartservice.dto.request.AddCartItemRequest;
import com.karius.cartservice.dto.response.CartItemResponse;
import com.karius.cartservice.dto.response.CartResponse;
import com.karius.cartservice.dto.response.ProductResponse;
import com.karius.cartservice.entity.Cart;
import com.karius.cartservice.entity.CartItem;
import com.karius.cartservice.entity.CartStockReservation;
import com.karius.cartservice.enums.EventType;
import com.karius.cartservice.enums.ReservationStatus;
import com.karius.cartservice.event.CartStockEvent;
import com.karius.cartservice.repository.CartRepository;
import com.karius.cartservice.service.CartService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Primary
@RequiredArgsConstructor
public class SagaCartServiceImpl implements CartService {

    private static final int MAX_ITEM_QUANTITY = 1_000;

    private final CartRepository cartRepository;
    private final ProductServiceClient productServiceClient;

    @Override
    public CartResponse addItem(
            AddCartItemRequest request,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());
        ProductResponse product = getProduct(request.productId());

        if (!product.isPublic()) {
            throw new AppException(ErrorCode.PRODUCT_NOT_AVAILABLE);
        }

        // This is only a fail-fast check. Product owns the authoritative,
        // atomic stock decision when it consumes the reservation command.
        if (product.stockQuantity() < request.quantity()) {
            throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
        }

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createCart(userId));
        normalize(cart);

        CartItem item = findItem(cart, product.id());
        int oldQuantity = item == null || item.getQuantity() == null
                ? 0
                : item.getQuantity();
        int newQuantity;

        try {
            newQuantity = Math.addExact(oldQuantity, request.quantity());
        } catch (ArithmeticException exception) {
            throw new AppException(ErrorCode.BAD_REQUEST);
        }

        if (newQuantity > MAX_ITEM_QUANTITY) {
            throw new AppException(ErrorCode.BAD_REQUEST);
        }

        if (item != null && hasPendingRelease(item)) {
            throw new AppException(ErrorCode.CART_UPDATE_CONFLICT);
        }

        UUID reservationId = UUID.randomUUID();
        Instant now = Instant.now();

        if (item == null) {
            item = CartItem.builder()
                    .productId(product.id())
                    .productName(product.name())
                    .unitPrice(product.price())
                    .quantity(request.quantity())
                    .stockReservations(new ArrayList<>())
                    .build();
            cart.getItems().add(item);
        } else {
            normalize(item);
            item.setQuantity(newQuantity);
            item.setProductName(product.name());
            item.setUnitPrice(product.price());
        }

        item.getStockReservations().add(
                new CartStockReservation(
                        reservationId,
                        request.quantity(),
                        ReservationStatus.PENDING,
                        now
                )
        );
        cart.getOutboxEvents().add(
                new CartStockEvent(
                        reservationId,
                        reservationId,
                        product.id(),
                        request.quantity(),
                        userId,
                        EventType.CART_ADD,
                        now
                )
        );
        cart.setUpdatedAt(now);

        return toResponse(saveCart(cart));
    }

    @Override
    public CartResponse removeItem(
            UUID productId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CART_NOT_FOUND));
        normalize(cart);

        CartItem item = findItem(cart, productId);
        if (item == null || item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new AppException(ErrorCode.CART_ITEM_NOT_FOUND);
        }

        normalize(item);
        if (item.getStockReservations().isEmpty()) {
            throw new AppException(ErrorCode.CART_MIGRATION_REQUIRED);
        }

        Instant now = Instant.now();
        List<CartStockReservation> updatedReservations = new ArrayList<>();

        for (CartStockReservation reservation : item.getStockReservations()) {
            if (reservation.status() == ReservationStatus.PENDING_RELEASE) {
                updatedReservations.add(reservation);
                continue;
            }

            updatedReservations.add(
                    reservation.withStatus(ReservationStatus.PENDING_RELEASE)
            );
            cart.getOutboxEvents().add(
                    new CartStockEvent(
                            UUID.randomUUID(),
                            reservation.reservationId(),
                            productId,
                            reservation.quantity(),
                            userId,
                            EventType.CART_REMOVE,
                            now
                    )
            );
        }

        item.setStockReservations(updatedReservations);
        item.setQuantity(0);
        cart.setUpdatedAt(now);

        return toResponse(saveCart(cart));
    }

    @Override
    public CartResponse getCart(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return cartRepository.findByUserId(userId)
                .map(cart -> {
                    normalize(cart);
                    return toResponse(cart);
                })
                .orElseGet(() -> new CartResponse(
                        userId,
                        List.of(),
                        BigDecimal.ZERO
                ));
    }

    private Cart saveCart(Cart cart) {
        try {
            return cartRepository.save(cart);
        } catch (OptimisticLockingFailureException | DuplicateKeyException exception) {
            throw new AppException(ErrorCode.CART_UPDATE_CONFLICT);
        }
    }

    private Cart createCart(UUID userId) {
        Instant now = Instant.now();
        return Cart.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .items(new ArrayList<>())
                .outboxEvents(new ArrayList<>())
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private void normalize(Cart cart) {
        if (cart.getItems() == null) {
            cart.setItems(new ArrayList<>());
        }
        if (cart.getOutboxEvents() == null) {
            cart.setOutboxEvents(new ArrayList<>());
        }
    }

    private void normalize(CartItem item) {
        if (item.getStockReservations() == null) {
            item.setStockReservations(new ArrayList<>());
        }
        if (item.getQuantity() == null) {
            item.setQuantity(0);
        }
    }

    private CartItem findItem(Cart cart, UUID productId) {
        return cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElse(null);
    }

    private boolean hasPendingRelease(CartItem item) {
        normalize(item);
        return item.getStockReservations().stream()
                .anyMatch(reservation ->
                        reservation.status() == ReservationStatus.PENDING_RELEASE
                );
    }

    private ProductResponse getProduct(UUID productId) {
        try {
            return productServiceClient.getProduct(productId).getResult();
        } catch (FeignException.NotFound exception) {
            throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
        } catch (FeignException.Forbidden exception) {
            throw new AppException(ErrorCode.PRODUCT_NOT_AVAILABLE);
        } catch (FeignException exception) {
            throw new AppException(ErrorCode.PRODUCT_SERVICE_UNAVAILABLE);
        }
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .filter(item -> item.getQuantity() != null && item.getQuantity() > 0)
                .map(item -> {
                    BigDecimal subtotal = item.getUnitPrice().multiply(
                            BigDecimal.valueOf(item.getQuantity())
                    );
                    return new CartItemResponse(
                            item.getProductId(),
                            item.getProductName(),
                            item.getUnitPrice(),
                            item.getQuantity(),
                            subtotal,
                            aggregateStatus(item)
                    );
                })
                .toList();

        BigDecimal total = items.stream()
                .map(CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(cart.getUserId(), items, total);
    }

    private String aggregateStatus(CartItem item) {
        normalize(item);
        if (item.getStockReservations().isEmpty()) {
            return "LEGACY";
        }
        boolean pending = item.getStockReservations().stream()
                .anyMatch(reservation -> reservation.status() == ReservationStatus.PENDING);
        return pending ? "PENDING" : "CONFIRMED";
    }
}
