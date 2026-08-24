package com.karius.productservice.service.impl;

import com.karius.productservice.common.exception.AppException;
import com.karius.productservice.common.exception.ErrorCode;
import com.karius.productservice.common.response.PageResponse;
import com.karius.productservice.dto.request.*;
import com.karius.productservice.dto.response.ProductResponse;
import com.karius.productservice.dto.response.ProductVersionResponse;
import com.karius.productservice.dto.response.StockQuantityResponse;
import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.ProductVersion;
import com.karius.productservice.repository.ProductQueryRepository;
import com.karius.productservice.repository.ProductRepository;
import com.karius.productservice.repository.ProductVersionRepository;
import com.karius.productservice.security.CurrentUser;
import com.karius.productservice.service.ProductService;
import com.karius.productservice.service.model.ProductCursor;
import com.karius.productservice.utils.CursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final ProductVersionRepository productVersionRepository;
    private final ProductQueryRepository productQueryRepository;
    private final CursorCodec cursorCodec;

    @Override
    @Transactional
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
                .name(request.name().trim())
                .description(normalizeDescription(request.description()))
                .price(request.price())
                .stockQuantity(request.stockQuantity())
                .isPublic(request.isPublic())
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

        product.setName(request.name().trim());
        product.setDescription(normalizeDescription(request.description()));
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setUpdatedAt(Instant.now());

        product = productRepository.save(product);

        return toResponse(product);
    }

    @Override
    public StockQuantityResponse getStock(
            UUID productId,
            Authentication authentication
    ) {
        ProductResponse product = getProduct(productId, authentication);
        return new StockQuantityResponse(product.stockQuantity());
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
    @Transactional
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

        product.setName(request.name().trim());
        product.setDescription(normalizeDescription(request.description()));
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

    @Override
    public PageResponse<ProductResponse> getProducts(
            String cursor,
            int size,
            Authentication authentication
    ) {

        if (size < 1 || size > 100) {
            throw new AppException(
                    ErrorCode.INVALID_PAGE_SIZE
            );
        }

        CurrentUser currentUser =
                CurrentUser.from(authentication);

        ProductCursor productCursor =
                cursorCodec.decode(cursor);

        // lấy dư 1 record để biết còn trang sau không
        List<Product> products =
                productQueryRepository.findVisibleProducts(
                        currentUser,
                        productCursor,
                        size + 1
                );

        boolean hasNext =
                products.size() > size;

        if (hasNext) {
            products =
                    products.subList(
                            0,
                            size
                    );
        }

        String nextCursor = null;

        if (hasNext && !products.isEmpty()) {

            Product lastProduct =
                    products.getLast();

            nextCursor =
                    cursorCodec.encode(
                            new ProductCursor(
                                    lastProduct.getCreatedAt(),
                                    lastProduct.getId()
                            )
                    );
        }

        List<ProductResponse> content =
                products.stream()
                        .map(this::toResponse)
                        .toList();

        return PageResponse
                .<ProductResponse>builder()
                .content(content)
                .nextCursor(nextCursor)
                .hasNext(hasNext)
                .size(content.size())
                .build();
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

    private String normalizeDescription(String description) {
        return description == null ? null : description.trim();
    }


}
