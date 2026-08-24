package com.karius.productservice.service;

import com.karius.productservice.common.response.PageResponse;
import com.karius.productservice.dto.request.ChangeVisibilityRequest;
import com.karius.productservice.dto.request.CreateProductRequest;
import com.karius.productservice.dto.request.CreateProductVersionRequest;
import com.karius.productservice.dto.request.UpdateProductRequest;
import com.karius.productservice.dto.response.ProductResponse;
import com.karius.productservice.dto.response.ProductVersionResponse;
import com.karius.productservice.dto.response.StockQuantityResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

public interface ProductService {
    ProductResponse create(CreateProductRequest request, Authentication authentication);
    PageResponse<ProductResponse> getProducts(
            String cursor,
            int size,
            Authentication authentication
    );
    ProductResponse getProduct(
            UUID productId,
            Authentication authentication
    );

    ProductResponse update(
            UUID productId,
            UpdateProductRequest request,
            Authentication authentication
    );

    ProductResponse changeVisibility(
            UUID productId,
            ChangeVisibilityRequest request,
            Authentication authentication
    );

    ProductVersionResponse createVersion(
            UUID productId,
            CreateProductVersionRequest request,
            Authentication authentication
    );

    List<ProductVersionResponse> getVersions(
            UUID productId,
            Authentication authentication
    );

    void delete(UUID productId);
    StockQuantityResponse getStock(
            UUID productId,
            Authentication authentication
    );
}
