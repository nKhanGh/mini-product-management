package com.karius.cartservice.service;

import com.karius.cartservice.dto.request.AddCartItemRequest;
import com.karius.cartservice.dto.response.CartResponse;
import org.springframework.security.core.Authentication;

public interface CartService {
    CartResponse addItem(
            AddCartItemRequest request,
            Authentication authentication
    );
}
