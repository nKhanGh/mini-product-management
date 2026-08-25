package com.karius.cartservice.entity;

import com.karius.cartservice.event.CartStockEvent;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Document(collection = "carts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cart {

    @Id
    private UUID id;

    @Indexed(unique = true)
    private UUID userId;

    @Builder.Default
    private List<CartItem> items = new ArrayList<>();

    @Builder.Default
    private List<CartStockEvent> outboxEvents = new ArrayList<>();

    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private Long lockVersion;
}
