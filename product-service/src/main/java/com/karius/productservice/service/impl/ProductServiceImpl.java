package com.karius.productservice.service.impl;

import com.karius.productservice.common.exception.AppException;
import com.karius.productservice.common.exception.ErrorCode;
import com.karius.productservice.dto.request.ChangeVisibilityRequest;
import com.karius.productservice.dto.request.CreateProductRequest;
import com.karius.productservice.dto.request.CreateProductVersionRequest;
import com.karius.productservice.dto.request.UpdateProductRequest;
import com.karius.productservice.dto.response.ProductResponse;
import com.karius.productservice.dto.response.ProductVersionResponse;
import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.ProductVersion;
import com.karius.productservice.repository.ProductRepository;
import com.karius.productservice.repository.ProductVersionRepository;
import com.karius.productservice.security.CurrentUser;
import com.karius.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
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

//    public Page<ProductResponse> getProducts(
//            Pageable pageable,
//            Authentication authentication
//    ) {
//
//        CurrentUser user =
//                CurrentUser.from(authentication);
//
//        Page<Product> products;
//
//        if (user.isAdmin()) {
//
//            products =
//                    productRepository
//                            .findAllByIsDeletedFalse(pageable);
//
//        } else if (user.isManager()) {
//
//            products =
//                    productRepository
//                            .findVisibleForManager(
//                                    user.userId(),
//                                    pageable
//                            );
//
//        } else {
//
//            products =
//                    productRepository
//                            .findAllByIsPublicTrueAndIsDeletedFalse(
//                                    pageable
//                            );
//        }
//
//        return products.map(this::toResponse);
//    }

    @Override
    public ProductResponse getProduct(
            UUID productId,
            Authentication authentication
    ) {

        Product product =
                getExistingProduct(productId);

        CurrentUser user =
                CurrentUser.from(authentication);

        if (user.isAdmin()) {
            return toResponse(product);
        }

        if (product.isPublic()) {
            return toResponse(product);
        }

        if (
                user.isManager()
                        && product.getOwnerId().equals(user.userId())
        ) {
            return toResponse(product);
        }

        throw new AppException(
                ErrorCode.ACCESS_DENIED
        );
    }

    @Override
    public ProductResponse update(
            UUID productId,
            UpdateProductRequest request,
            Authentication authentication
    ) {

        Product product =
                getExistingProduct(productId);

        CurrentUser user =
                CurrentUser.from(authentication);

        checkCanManage(product, user);

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setUpdatedAt(Instant.now());

        product = productRepository.save(product);

        return toResponse(product);
    }

    @Override
    public ProductResponse changeVisibility(
            UUID productId,
            ChangeVisibilityRequest request,
            Authentication authentication
    ) {

        Product product =
                getExistingProduct(productId);

        CurrentUser user =
                CurrentUser.from(authentication);

        checkCanManage(product, user);

        product.setPublic(request.isPublic());
        product.setUpdatedAt(Instant.now());

        return toResponse(
                productRepository.save(product)
        );
    }
    
    @Override
    public ProductVersionResponse createVersion(
            UUID productId,
            CreateProductVersionRequest request,
            Authentication authentication
    ) {

        Product product =
                getExistingProduct(productId);

        CurrentUser user =
                CurrentUser.from(authentication);

        checkCanManage(product, user);

        int nextVersion =
                product.getCurrentVersion() + 1;

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());

        product.setCurrentVersion(nextVersion);
        product.setUpdatedAt(Instant.now());

        // @Version lockVersion sẽ bảo vệ concurrent update
        product = productRepository.save(product);

        ProductVersion version =
                ProductVersion.builder()
                        .id(UUID.randomUUID())
                        .productId(product.getId())
                        .productGroupCode(
                                product.getProductGroupCode()
                        )
                        .version(nextVersion)
                        .name(product.getName())
                        .description(product.getDescription())
                        .price(product.getPrice())
                        .createdBy(user.userId())
                        .createdAt(Instant.now())
                        .build();

        version =
                productVersionRepository.save(version);

        return toVersionResponse(version);
    }

    @Override
    public List<ProductVersionResponse> getVersions(
            UUID productId,
            Authentication authentication
    ) {

        Product product =
                getExistingProduct(productId);

        CurrentUser user =
                CurrentUser.from(authentication);

        checkCanManage(product, user);

        return productVersionRepository
                .findAllByProductIdOrderByVersionDesc(
                        productId
                )
                .stream()
                .map(this::toVersionResponse)
                .toList();
    }

    @Override
    public void delete(UUID productId) {

        Product product =
                getExistingProduct(productId);

        product.setDeleted(true);
        product.setPublic(false);
        product.setUpdatedAt(Instant.now());

        productRepository.save(product);
    }

    private ProductVersionResponse toVersionResponse(ProductVersion version) {
        return new ProductVersionResponse(
                version.getId(),
                version.getProductId(),
                version.getVersion(),
                version.getName(),
                version.getDescription(),
                version.getPrice(),
                version.getCreatedBy(),
                version.getCreatedAt()
        );
    }

    private Product getExistingProduct(UUID productId) {

        Product product =
                productRepository
                        .findById(productId)
                        .orElseThrow(
                                () -> new AppException(
                                        ErrorCode.PRODUCT_NOT_FOUND
                                )
                        );

        if (product.isDeleted()) {
            throw new AppException(
                    ErrorCode.PRODUCT_NOT_FOUND
            );
        }

        return product;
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

    private void checkCanManage(
            Product product,
            CurrentUser user
    ) {

        if (user.isAdmin()) {
            return;
        }

        if (
                user.isManager()
                        && product.getOwnerId().equals(user.userId())
        ) {
            return;
        }

        throw new AppException(
                ErrorCode.ACCESS_DENIED
        );
    }


}
