package com.karius.cartservice.repository;

import com.karius.cartservice.entity.Cart;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository
        extends MongoRepository<Cart, UUID> {

    Optional<Cart> findByUserId(UUID userId);
}