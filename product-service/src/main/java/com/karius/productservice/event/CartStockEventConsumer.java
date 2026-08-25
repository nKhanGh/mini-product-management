package com.karius.productservice.event;

import com.karius.productservice.configuration.SqsProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class CartStockEventConsumer {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;
    private final ReservationStockEventHandler stockEventHandler;

    @Scheduled(
            fixedDelayString =
                    "${app.sqs.poll-delay-ms:1000}"
    )
    public void pollQueues() {

        poll(
                properties.cartAddQueueName(),
                EventType.CART_ADD
        );

        poll(
                properties.cartRemoveQueueName(),
                EventType.CART_REMOVE
        );
    }

    private void poll(
            String queueName,
            EventType expectedType
    ) {
        try {
            String queueUrl =
                    sqsClient.getQueueUrl(
                            builder ->
                                    builder.queueName(
                                            queueName
                                    )
                    ).queueUrl();

            var response =
                    sqsClient.receiveMessage(
                            ReceiveMessageRequest.builder()
                                    .queueUrl(queueUrl)
                                    .maxNumberOfMessages(10)
                                    .visibilityTimeout(30)
                                    .build()
                    );

            for (
                    Message message :
                    response.messages()
            ) {

                processMessage(
                        queueUrl,
                        message,
                        expectedType
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed polling SQS queue={}",
                    queueName,
                    exception
            );
        }
    }

    private void processMessage(
            String queueUrl,
            Message message,
            EventType expectedType
    ) {

        CartStockEvent event = null;

        try {

            event =
                    objectMapper.readValue(
                            message.body(),
                            CartStockEvent.class
                    );

            if (
                    event.eventType()
                            != expectedType
            ) {
                throw new IllegalArgumentException(
                        "Unexpected event type"
                );
            }

            stockEventHandler.handle(event);

            deleteMessage(
                    queueUrl,
                    message
            );

        } catch (Exception exception) {

            log.error(
                    "Failed processing stock event. eventId={}, messageId={}",
                    event != null
                            ? event.eventId()
                            : null,
                    message.messageId(),
                    exception
            );

            // KHÔNG delete
            // hết visibility timeout message sẽ quay lại
        }
    }

    private void deleteMessage(
            String queueUrl,
            Message message
    ) {

        sqsClient.deleteMessage(
                DeleteMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .receiptHandle(
                                message.receiptHandle()
                        )
                        .build()
        );
    }
}