package com.karius.cartservice.service;

import com.karius.cartservice.dto.request.AddCartItemRequest;
import com.karius.cartservice.dto.response.CartResponse;
import org.springframework.security.core.Authentication;

import java.util.UUID;

public interface CartService {
    CartResponse addItem(
            AddCartItemRequest request,
            Authentication authentication
    );
    CartResponse removeItem(
            UUID productId,
            Authentication authentication
    );

    CartResponse getCart(
            Authentication authentication
    );
}
