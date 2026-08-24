package com.karius.cartservice.service.impl;

import com.karius.cartservice.client.ProductServiceClient;
import com.karius.cartservice.client.StockReservationClient;
import com.karius.cartservice.common.exception.AppException;
import com.karius.cartservice.common.exception.ErrorCode;
import com.karius.cartservice.dto.request.AddCartItemRequest;
import com.karius.cartservice.dto.response.CartItemResponse;
import com.karius.cartservice.dto.response.CartResponse;
import com.karius.cartservice.dto.response.ProductResponse;
import com.karius.cartservice.entity.Cart;
import com.karius.cartservice.entity.CartItem;
import com.karius.cartservice.entity.CartStockReservation;
import com.karius.cartservice.repository.CartRepository;
import com.karius.cartservice.service.CartService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private static final int MAX_ITEM_QUANTITY = 1_000;

    private final CartRepository cartRepository;
    private final ProductServiceClient productServiceClient;
    private final StockReservationClient stockReservationClient;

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

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createCart(userId));
        CartItem item = findItem(cart, request.productId());
        validateCurrentItem(item);
        int oldQuantity = item == null ? 0 : item.getQuantity();
        int newQuantity;

        try {
            newQuantity = Math.addExact(oldQuantity, request.quantity());
        } catch (ArithmeticException exception) {
            throw new AppException(ErrorCode.CART_QUANTITY_LIMIT_EXCEEDED);
        }

        if (newQuantity > MAX_ITEM_QUANTITY) {
            throw new AppException(ErrorCode.CART_QUANTITY_LIMIT_EXCEEDED);
        }

        UUID reservationId = UUID.randomUUID();
        stockReservationClient.reserve(
                product.id(),
                reservationId,
                request.quantity()
        );

        try {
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
                item.setQuantity(newQuantity);
                item.setProductName(product.name());
                item.setUnitPrice(product.price());
                if (item.getStockReservations() == null) {
                    item.setStockReservations(new ArrayList<>());
                }
            }

            item.getStockReservations().add(
                    new CartStockReservation(reservationId, request.quantity())
            );
            cart.setUpdatedAt(Instant.now());
            return toResponse(cartRepository.save(cart));
        } catch (RuntimeException exception) {
            compensateReservation(product.id(), reservationId);
            if (exception instanceof AppException appException) {
                throw appException;
            }
            throw new AppException(ErrorCode.CART_UPDATE_CONFLICT);
        }
    }

    @Override
    public CartResponse removeItem(
            UUID productId,
            Authentication authentication
    ) {
        UUID userId = UUID.fromString(authentication.getName());
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CART_NOT_FOUND));
        CartItem item = findItem(cart, productId);

        if (item == null) {
            throw new AppException(ErrorCode.CART_ITEM_NOT_FOUND);
        }

        if (item.getStockReservations() == null) {
            throw new AppException(ErrorCode.CART_MIGRATION_REQUIRED);
        }

        if (!item.isPendingRemoval()) {
            item.setPendingRemoval(true);
            cart.setUpdatedAt(Instant.now());
            try {
                cart = cartRepository.save(cart);
            } catch (OptimisticLockingFailureException exception) {
                throw new AppException(ErrorCode.CART_UPDATE_CONFLICT);
            }
            item = findItem(cart, productId);
        }

        List<CartStockReservation> reservations =
                item.getStockReservations() == null
                        ? List.of()
                        : List.copyOf(item.getStockReservations());

        for (CartStockReservation reservation : reservations) {
            stockReservationClient.release(productId, reservation.reservationId());
        }

        cart.getItems().remove(item);
        cart.setUpdatedAt(Instant.now());

        try {
            return toResponse(cartRepository.save(cart));
        } catch (OptimisticLockingFailureException exception) {
            throw new AppException(ErrorCode.CART_UPDATE_CONFLICT);
        }
    }

    @Override
    public CartResponse getCart(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return cartRepository.findByUserId(userId)
                .map(this::toResponse)
                .orElseGet(() -> new CartResponse(
                        userId,
                        List.of(),
                        BigDecimal.ZERO
                ));
    }

    private void compensateReservation(
            UUID productId,
            UUID reservationId
    ) {
        try {
            stockReservationClient.release(productId, reservationId);
        } catch (AppException exception) {
            throw new AppException(ErrorCode.INVENTORY_SYNC_FAILED);
        }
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

    private Cart createCart(UUID userId) {
        Instant now = Instant.now();
        return Cart.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .items(new ArrayList<>())
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private CartItem findItem(Cart cart, UUID productId) {
        return cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElse(null);
    }

    private void validateCurrentItem(CartItem item) {
        if (item == null) {
            return;
        }
        if (item.isPendingRemoval()) {
            throw new AppException(ErrorCode.CART_UPDATE_CONFLICT);
        }
        if (item.getStockReservations() == null) {
            throw new AppException(ErrorCode.CART_MIGRATION_REQUIRED);
        }
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .filter(item -> !item.isPendingRemoval())
                .map(item -> {
                    BigDecimal subtotal = item.getUnitPrice().multiply(
                            BigDecimal.valueOf(item.getQuantity())
                    );
                    return new CartItemResponse(
                            item.getProductId(),
                            item.getProductName(),
                            item.getUnitPrice(),
                            item.getQuantity(),
                            subtotal
                    );
                })
                .toList();

        BigDecimal total = items.stream()
                .map(CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(cart.getUserId(), items, total);
    }
}
