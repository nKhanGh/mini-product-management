package com.karius.productservice.controller;

import com.karius.productservice.dto.request.CreateProductRequest;
import com.karius.productservice.dto.response.ProductResponse;
import com.karius.productservice.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ProductResponse create(
            @Valid @RequestBody CreateProductRequest request,
            Authentication authentication
    ) {
        return productService.create(
                request,
                authentication
        );
    }

}
