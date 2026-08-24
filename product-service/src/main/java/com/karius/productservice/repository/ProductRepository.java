package com.karius.productservice.repository;

import com.karius.productservice.dto.request.StockQuantityProjection;
import com.karius.productservice.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository
        extends MongoRepository<Product, UUID> {

    Page<Product> findAllByIsPublicTrueAndIsDeletedFalse(
            Pageable pageable
    );

    Page<Product> findAllByIsDeletedFalse(
            Pageable pageable
    );

    @Query("""
        {
          'isDeleted': false,
          '$or': [
            { 'isPublic': true },
            { 'ownerId': ?0 }
          ]
        }
        """)
    Page<Product> findVisibleForManager(
            UUID ownerId,
            Pageable pageable
    );

    @Query(
            value = "{ '_id': ?0 }",
            fields = "{ 'stockQuantity': 1, '_id': 0 }"
    )
    Optional<StockQuantityProjection> findStockQuantityById(UUID productId);
}