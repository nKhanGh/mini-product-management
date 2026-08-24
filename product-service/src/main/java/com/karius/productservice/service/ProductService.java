package com.karius.productservice.service;

import com.karius.productservice.dto.request.CreateProductRequest;
import com.karius.productservice.dto.response.ProductResponse;
import org.springframework.security.core.Authentication;

public interface ProductService {
    ProductResponse create(CreateProductRequest request, Authentication authentication);
}
