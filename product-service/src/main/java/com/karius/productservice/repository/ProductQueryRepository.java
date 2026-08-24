package com.karius.productservice.repository;

import com.karius.productservice.entity.Product;
import com.karius.productservice.security.CurrentUser;
import com.karius.productservice.service.model.ProductCursor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ProductQueryRepository {

    private final MongoTemplate mongoTemplate;

    public List<Product> findVisibleProducts(
            CurrentUser currentUser,
            ProductCursor cursor,
            int limit
    ) {

        List<Criteria> criteria = new ArrayList<>();

        // soft deleted product không được lấy
        criteria.add(
                Criteria.where("isDeleted").is(false)
        );

        // visibility
        if (currentUser.isAdmin()) {

            // ADMIN thấy tất cả non-deleted

        } else if (currentUser.isManager()) {

            // MANAGER:
            // public của tất cả
            // hoặc product của chính mình
            criteria.add(
                    new Criteria().orOperator(
                            Criteria.where("isPublic").is(true),
                            Criteria.where("ownerId")
                                    .is(currentUser.userId())
                    )
            );

        } else {

            // CUSTOMER chỉ thấy public
            criteria.add(
                    Criteria.where("isPublic").is(true)
            );
        }

        // cursor
        if (cursor != null) {

            criteria.add(
                    new Criteria().orOperator(

                            Criteria.where("createdAt")
                                    .lt(cursor.createdAt()),

                            new Criteria().andOperator(
                                    Criteria.where("createdAt")
                                            .is(cursor.createdAt()),

                                    Criteria.where("_id")
                                            .lt(cursor.id())
                            )
                    )
            );
        }

        Query query = new Query(
                new Criteria().andOperator(
                        criteria.toArray(Criteria[]::new)
                )
        );

        query.with(
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("_id")
                )
        );

        query.limit(limit);

        return mongoTemplate.find(
                query,
                Product.class
        );
    }
}