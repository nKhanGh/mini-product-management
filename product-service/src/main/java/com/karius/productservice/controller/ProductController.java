package com.karius.productservice.controller;

import com.karius.productservice.common.response.PageResponse;
import com.karius.productservice.dto.request.ChangeVisibilityRequest;
import com.karius.productservice.dto.request.CreateProductRequest;
import com.karius.productservice.dto.request.CreateProductVersionRequest;
import com.karius.productservice.dto.request.UpdateProductRequest;
import com.karius.productservice.dto.response.ProductResponse;
import com.karius.productservice.dto.response.ProductVersionResponse;
import com.karius.productservice.dto.response.StockQuantityResponse;
import com.karius.productservice.repository.ProductRepository;
import com.karius.productservice.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(
            @Valid @RequestBody CreateProductRequest request,
            Authentication authentication
    ) {
        return productService.create(
                request,
                authentication
        );
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(
            @PathVariable UUID id,
            Authentication authentication
    ){
        return productService.getProduct(id, authentication);
    }

    @PutMapping("/{productId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ProductResponse update(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request,
            Authentication authentication
    ) {
        return productService.update(
                productId,
                request,
                authentication
        );
    }

    @PatchMapping("/{productId}/visibility")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ProductResponse changeVisibility(
            @PathVariable UUID productId,
            @RequestBody ChangeVisibilityRequest request,
            Authentication authentication
    ) {
        return productService.changeVisibility(
                productId,
                request,
                authentication
        );
    }

    @PostMapping("/{productId}/versions")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductVersionResponse createVersion(
            @PathVariable UUID productId,
            @Valid @RequestBody CreateProductVersionRequest request,
            Authentication authentication
    ) {
        return productService.createVersion(
                productId,
                request,
                authentication
        );
    }

    @GetMapping("/{productId}/versions")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public List<ProductVersionResponse> getVersions(
            @PathVariable UUID productId,
            Authentication authentication
    ) {
        return productService.getVersions(
                productId,
                authentication
        );
    }

    @DeleteMapping("/{productId}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID productId
    ) {
        productService.delete(productId);
    }

    @GetMapping
    public PageResponse<ProductResponse> getProducts(
            @RequestParam(required = false)
            String cursor,

            @RequestParam(defaultValue = "20")
            int size,

            Authentication authentication
    ) {

        return productService.getProducts(
                cursor,
                size,
                authentication
        );
    }

    @GetMapping("/{id}/stock")
    public StockQuantityResponse getStock(
            @PathVariable UUID id,
            Authentication authentication
    ){
        return productService.getStock(id, authentication);
    }


}
