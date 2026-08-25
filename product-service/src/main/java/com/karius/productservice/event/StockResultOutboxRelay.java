package com.karius.productservice.event;

import com.karius.productservice.configuration.SqsProperties;
import com.karius.productservice.entity.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockResultOutboxRelay {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;
    private final MongoTemplate mongoTemplate;

    @Scheduled(fixedDelayString = "${app.sqs.poll-delay-ms:1000}")
    public void publishPendingResults() {
        Query query = Query.query(Criteria.where("outboxEvents.0").exists(true));
        query.limit(100);

        for (Product product : mongoTemplate.find(query, Product.class)) {
            List<StockResultEvent> events = product.getOutboxEvents() == null
                    ? List.of()
                    : List.copyOf(product.getOutboxEvents());
            for (StockResultEvent event : events) {
                try {
                    publish(event);
                    acknowledge(product, event);
                } catch (Exception exception) {
                    log.error(
                            "Failed to relay stock result. resultEventId={}",
                            event.resultEventId(),
                            exception
                    );
                }
            }
        }
    }

    private void publish(StockResultEvent event) throws Exception {
        String queueUrl = sqsClient.getQueueUrl(builder ->
                builder.queueName(properties.stockResultQueueName())
        ).queueUrl();
        sqsClient.sendMessage(
                SendMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .messageBody(objectMapper.writeValueAsString(event))
                        .build()
        );
    }

    private void acknowledge(Product product, StockResultEvent event) {
        Query query = Query.query(
                Criteria.where("_id").is(product.getId())
                        .and("outboxEvents.resultEventId").is(event.resultEventId())
        );
        Update update = new Update()
                .pull(
                        "outboxEvents",
                        new Document("resultEventId", event.resultEventId())
                )
                .inc("lockVersion", 1);
        mongoTemplate.updateFirst(query, update, Product.class);
    }
}
