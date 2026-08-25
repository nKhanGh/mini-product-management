package com.karius.productservice.entity;

import com.karius.productservice.event.StockResultEvent;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Document(collection = "products")
@CompoundIndex(
        name = "idx_product_visibility",
        def = "{'ownerId': 1, 'isPublic': 1, 'isDeleted': 1}"
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    private UUID id;

    @Indexed(unique = true)
    private String productGroupCode;

    private String name;

    private String description;

    private BigDecimal price;

    private Integer stockQuantity;

    @Builder.Default
    private Set<UUID> processedStockEventIds =
            new HashSet<>();

    @Builder.Default
    private List<StockReservation> stockReservations =
            new ArrayList<>();

    @Builder.Default
    private List<StockResultEvent> outboxEvents =
            new ArrayList<>();

    private boolean isPublic;

    private boolean isDeleted;

    private UUID ownerId;

    private Integer currentVersion;

    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private Long lockVersion;
}
