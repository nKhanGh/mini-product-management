package com.karius.cartservice.client;

import com.karius.cartservice.common.response.ApiResponse;
import com.karius.cartservice.dto.response.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(
        name = "product-service",
        url = "${services.product.url}"
)
public interface ProductServiceClient {

    @GetMapping("/products/{productId}")
    ApiResponse<ProductResponse> getProduct(
            @PathVariable("productId") UUID productId
    );
}