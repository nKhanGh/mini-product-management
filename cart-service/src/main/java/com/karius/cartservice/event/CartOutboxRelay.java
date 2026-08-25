package com.karius.cartservice.event;

import com.karius.cartservice.configuration.SqsProperties;
import com.karius.cartservice.entity.Cart;
import com.karius.cartservice.enums.EventType;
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
public class CartOutboxRelay {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;
    private final MongoTemplate mongoTemplate;

    @Scheduled(fixedDelayString = "${app.sqs.poll-delay-ms:1000}")
    public void publishPendingEvents() {
        Query query = Query.query(Criteria.where("outboxEvents.0").exists(true));
        query.limit(100);

        for (Cart cart : mongoTemplate.find(query, Cart.class)) {
            List<CartStockEvent> events = cart.getOutboxEvents() == null
                    ? List.of()
                    : List.copyOf(cart.getOutboxEvents());
            for (CartStockEvent event : events) {
                try {
                    publish(event);
                    acknowledge(cart, event);
                } catch (Exception exception) {
                    log.error(
                            "Failed to relay cart stock event. eventId={}",
                            event.eventId(),
                            exception
                    );
                }
            }
        }
    }

    private void publish(CartStockEvent event) throws Exception {
        String queueName = event.eventType() == EventType.CART_ADD
                ? properties.cartAddQueueName()
                : properties.cartRemoveQueueName();
        String queueUrl = sqsClient.getQueueUrl(builder ->
                builder.queueName(queueName)
        ).queueUrl();

        sqsClient.sendMessage(
                SendMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .messageBody(objectMapper.writeValueAsString(event))
                        .build()
        );
    }

    private void acknowledge(Cart cart, CartStockEvent event) {
        Query query = Query.query(
                Criteria.where("_id").is(cart.getId())
                        .and("outboxEvents.eventId").is(event.eventId())
        );
        Update update = new Update().pull(
                "outboxEvents",
                new Document("eventId", event.eventId())
        ).inc("lockVersion", 1);
        mongoTemplate.updateFirst(query, update, Cart.class);
    }
}
