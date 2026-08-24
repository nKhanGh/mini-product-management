package com.karius.productservice.service;

import com.karius.productservice.common.exception.AppException;
import com.karius.productservice.common.exception.ErrorCode;
import com.karius.productservice.dto.request.CreateProductRequest;
import com.karius.productservice.dto.response.ProductResponse;
import com.karius.productservice.entity.Product;
import com.karius.productservice.entity.ProductVersion;
import com.karius.productservice.repository.ProductQueryRepository;
import com.karius.productservice.repository.ProductRepository;
import com.karius.productservice.repository.ProductVersionRepository;
import com.karius.productservice.service.impl.ProductServiceImpl;
import com.karius.productservice.utils.CursorCodec;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductServiceImplTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductVersionRepository versionRepository = mock(ProductVersionRepository.class);
    private final ProductServiceImpl service = new ProductServiceImpl(
            productRepository,
            versionRepository,
            mock(ProductQueryRepository.class),
            mock(CursorCodec.class)
    );

    @Test
    void createHonorsVisibilityAndNormalizesText() {
        UUID managerId = UUID.randomUUID();
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(versionRepository.save(any(ProductVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = service.create(
                new CreateProductRequest(
                        "  Product  ",
                        "  Description  ",
                        BigDecimal.TEN,
                        5,
                        true
                ),
                authentication(managerId, "ROLE_MANAGER")
        );

        assertThat(response.name()).isEqualTo("Product");
        assertThat(response.description()).isEqualTo("Description");
        assertThat(response.isPublic()).isTrue();
    }

    @Test
    void stockEndpointDoesNotExposePrivateProductToCustomer() {
        UUID productId = UUID.randomUUID();
        Product product = product(productId, false, false);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> service.getStock(
                productId,
                authentication(UUID.randomUUID(), "ROLE_CUSTOMER")
        )).isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
    }

    @Test
    void stockEndpointTreatsDeletedProductAsNotFound() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product(productId, true, true)));

        assertThatThrownBy(() -> service.getStock(
                productId,
                authentication(UUID.randomUUID(), "ROLE_ADMIN")
        )).isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }

    private Product product(
            UUID productId,
            boolean isPublic,
            boolean isDeleted
    ) {
        return Product.builder()
                .id(productId)
                .productGroupCode("PRD-TEST")
                .name("Product")
                .price(BigDecimal.TEN)
                .stockQuantity(5)
                .isPublic(isPublic)
                .isDeleted(isDeleted)
                .ownerId(UUID.randomUUID())
                .currentVersion(1)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private Authentication authentication(UUID userId, String role) {
        return new UsernamePasswordAuthenticationToken(
                userId.toString(),
                null,
                List.of(new SimpleGrantedAuthority(role))
        );
    }
}
