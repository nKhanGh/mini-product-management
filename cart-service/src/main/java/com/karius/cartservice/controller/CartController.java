package com.karius.cartservice.controller;

import com.karius.cartservice.dto.request.AddCartItemRequest;
import com.karius.cartservice.dto.response.CartResponse;
import com.karius.cartservice.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @PostMapping("/items")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CartResponse addItem(
            @Valid @RequestBody AddCartItemRequest request,
            Authentication authentication
    ) {

        return cartService.addItem(
                request,
                authentication
        );
    }

//    @GetMapping
//    @PreAuthorize("hasRole('CUSTOMER')")
//    public CartResponse getCart(
//            Authentication authentication
//    ) {
//        return cartService.getCart(authentication);
//    }
//
//    @DeleteMapping("/items/{productId}")
//    @PreAuthorize("hasRole('CUSTOMER')")
//    public CartResponse removeItem(
//            @PathVariable UUID productId,
//            Authentication authentication
//    ) {
//
//        return cartService.removeItem(
//                productId,
//                authentication
//        );
//    }
}