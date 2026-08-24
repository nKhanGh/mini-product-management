package com.karius.productservice.repository;

import com.karius.productservice.entity.ProductVersion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface ProductVersionRepository
        extends MongoRepository<ProductVersion, UUID> {

    List<ProductVersion> findAllByProductIdOrderByVersionDesc(
            UUID productId
    );
}