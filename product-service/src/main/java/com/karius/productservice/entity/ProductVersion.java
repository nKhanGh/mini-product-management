package com.karius.productservice.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "product_versions")
@CompoundIndex(
        name = "uk_product_version",
        def = "{'productId': 1, 'version': 1}",
        unique = true
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductVersion {

    @Id
    private UUID id;

    private UUID productId;

    private String productGroupCode;

    private Integer version;

    private String name;

    private String description;

    private BigDecimal price;

    private UUID createdBy;

    private Instant createdAt;
}