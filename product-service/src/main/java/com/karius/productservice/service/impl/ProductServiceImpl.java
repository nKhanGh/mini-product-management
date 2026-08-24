package com.karius.productservice.service.impl;

import com.karius.productservice.dto.request.CreateProductRequest;
import com.karius.productservice.dto.response.ProductResponse;
import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.ProductVersion;
import com.karius.productservice.repository.ProductRepository;
import com.karius.productservice.repository.ProductVersionRepository;
import com.karius.productservice.security.CurrentUser;
import com.karius.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final ProductVersionRepository productVersionRepository;

    @Override
    public ProductResponse create(CreateProductRequest request, Authentication authentication) {
        CurrentUser currentUser =
                CurrentUser.from(authentication);

        Instant now = Instant.now();

        Product product = Product.builder()
                .id(UUID.randomUUID())
                .productGroupCode(
                        "PRD-" + UUID.randomUUID()
                                .toString()
                                .substring(0, 8)
                                .toUpperCase()
                )
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .stockQuantity(request.stockQuantity())
                .isPublic(false)
                .isDeleted(false)
                .ownerId(currentUser.userId())
                .currentVersion(1)
                .createdAt(now)
                .updatedAt(now)
                .build();

        product = productRepository.save(product);

        ProductVersion version = ProductVersion.builder()
                .id(UUID.randomUUID())
                .productId(product.getId())
                .productGroupCode(product.getProductGroupCode())
                .version(1)
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .createdBy(currentUser.userId())
                .createdAt(now)
                .build();

        productVersionRepository.save(version);

        return toResponse(product);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getProductGroupCode(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStockQuantity(),
                product.isPublic(),
                product.getOwnerId(),
                product.getCurrentVersion(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
