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
import com.karius.cartservice.enums.EventType;
import com.karius.cartservice.event.CartStockEvent;
import com.karius.cartservice.event.CartStockEventPublisher;
import com.karius.cartservice.repository.CartRepository;
import com.karius.cartservice.service.CartService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Deprecated(forRemoval = true)
@RequiredArgsConstructor
@Slf4j
public class CartServiceImpl implements CartService {
    private final CartRepository cartRepository;
    private final CartStockEventPublisher eventPublisher;
    private final ProductServiceClient productServiceClient;

    @Override
    public CartResponse addItem(
            AddCartItemRequest request,
            Authentication authentication
    ) {

        UUID userId =
                UUID.fromString(
                        authentication.getName()
                );

        ProductResponse product =
                getProduct(request.productId());

        // Cart chỉ nhận public product
        if (!product.isPublic()) {
            throw new AppException(
                    ErrorCode.PRODUCT_NOT_AVAILABLE
            );
        }

        if (
                product.stockQuantity()
                        < request.quantity()
        ) {
            throw new AppException(
                    ErrorCode.INSUFFICIENT_STOCK
            );
        }

        Cart cart =
                cartRepository
                        .findByUserId(userId)
                        .orElseGet(
                                () -> createCart(userId)
                        );

        CartItem existingItem =
                cart.getItems()
                        .stream()
                        .filter(item ->
                                item.getProductId()
                                        .equals(request.productId())
                        )
                        .findFirst()
                        .orElse(null);

        int oldQuantity =
                existingItem == null
                        ? 0
                        : existingItem.getQuantity();

        if (existingItem == null) {

            cart.getItems().add(
                    CartItem.builder()
                            .productId(product.id())
                            .productName(product.name())
                            .unitPrice(product.price())
                            .quantity(request.quantity())
                            .build()
            );

        } else {

            existingItem.setQuantity(
                    existingItem.getQuantity()
                            + request.quantity()
            );

            // refresh snapshot
            existingItem.setProductName(
                    product.name()
            );

            existingItem.setUnitPrice(
                    product.price()
            );
        }

        cart.setUpdatedAt(
                Instant.now()
        );

        cart = cartRepository.save(cart);

        CartStockEvent event =
                new CartStockEvent(
                        UUID.randomUUID(),
                        product.id(),
                        request.quantity(), // chỉ quantity vừa add
                        userId,
                        EventType.CART_ADD,
                        Instant.now()
                );

        try {

            eventPublisher.publishAdd(event);

        } catch (RuntimeException exception) {

            rollbackAdd(
                    cart,
                    product.id(),
                    oldQuantity
            );

            throw new AppException(
                    ErrorCode.SQS_PUBLISH_FAILED
            );
        }

        return toResponse(cart);
    }

    @Override
    public CartResponse removeItem(
            UUID productId,
            Authentication authentication
    ) {

        UUID userId =
                UUID.fromString(
                        authentication.getName()
                );

        Cart cart =
                cartRepository
                        .findByUserId(userId)
                        .orElseThrow(
                                () -> new AppException(
                                        ErrorCode.CART_NOT_FOUND
                                )
                        );

        CartItem item =
                cart.getItems()
                        .stream()
                        .filter(cartItem ->
                                cartItem.getProductId()
                                        .equals(productId)
                        )
                        .findFirst()
                        .orElseThrow(
                                () -> new AppException(
                                        ErrorCode.CART_ITEM_NOT_FOUND
                                )
                        );

        int quantityToRestore =
                item.getQuantity();

        cart.getItems().remove(item);

        cart.setUpdatedAt(
                Instant.now()
        );

        cart = cartRepository.save(cart);

        CartStockEvent event =
                new CartStockEvent(
                        UUID.randomUUID(),
                        productId,
                        quantityToRestore,
                        userId,
                        EventType.CART_REMOVE,
                        Instant.now()
                );

        try {

            eventPublisher.publishRemove(event);

        } catch (RuntimeException exception) {

            cart.getItems().add(item);
            cart.setUpdatedAt(Instant.now());

            cartRepository.save(cart);

            throw new AppException(
                    ErrorCode.SQS_PUBLISH_FAILED
            );
        }

        return toResponse(cart);
    }

    @Override
    public CartResponse getCart(
            Authentication authentication
    ) {

        UUID userId =
                UUID.fromString(
                        authentication.getName()
                );

        return cartRepository
                .findByUserId(userId)
                .map(this::toResponse)
                .orElseGet(
                        () -> new CartResponse(
                                userId,
                                List.of(),
                                BigDecimal.ZERO
                        )
                );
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

    private void rollbackAdd(
            Cart cart,
            UUID productId,
            int oldQuantity
    ) {

        CartItem item =
                cart.getItems()
                        .stream()
                        .filter(cartItem ->
                                cartItem.getProductId()
                                        .equals(productId)
                        )
                        .findFirst()
                        .orElse(null);

        if (item == null) {
            return;
        }

        if (oldQuantity == 0) {

            cart.getItems().remove(item);

        } else {

            item.setQuantity(oldQuantity);
        }

        cart.setUpdatedAt(
                Instant.now()
        );

        cartRepository.save(cart);
    }

    private ProductResponse getProduct(
            UUID productId
    ) {

        try {

            return productServiceClient
                    .getProduct(productId)
                    .getResult();

        } catch (FeignException.NotFound exception) {

            throw new AppException(
                    ErrorCode.PRODUCT_NOT_FOUND
            );

        } catch (FeignException.Forbidden exception) {

            throw new AppException(
                    ErrorCode.PRODUCT_NOT_AVAILABLE
            );

        } catch (FeignException exception) {

            throw new AppException(
                    ErrorCode.PRODUCT_SERVICE_UNAVAILABLE
            );
        }
    }

    private CartResponse toResponse(
            Cart cart
    ) {

        List<CartItemResponse> items =
                cart.getItems()
                        .stream()
                        .map(item -> {

                            BigDecimal subtotal =
                                    item.getUnitPrice()
                                            .multiply(
                                                    BigDecimal.valueOf(
                                                            item.getQuantity()
                                                    )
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

        BigDecimal total =
                items.stream()
                        .map(CartItemResponse::subtotal)
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        return new CartResponse(
                cart.getUserId(),
                items,
                total
        );
    }
}
