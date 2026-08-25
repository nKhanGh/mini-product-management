package com.karius.cartservice.event;

import com.karius.cartservice.common.exception.AppException;
import com.karius.cartservice.common.exception.ErrorCode;
import com.karius.cartservice.configuration.SqsProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import tools.jackson.databind.ObjectMapper;

@Deprecated(forRemoval = true)
@RequiredArgsConstructor
@Slf4j
public class CartStockEventPublisher {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;

    public void publishAdd(
            CartStockEvent event
    ) {
        publish(
                properties.cartAddQueueName(),
                event
        );
    }

    public void publishRemove(
            CartStockEvent event
    ) {
        publish(
                properties.cartRemoveQueueName(),
                event
        );
    }

    private void publish(
            String queueName,
            CartStockEvent event
    ) {

        try {
            String queueUrl =
                    sqsClient.getQueueUrl(
                            GetQueueUrlRequest.builder()
                                    .queueName(queueName)
                                    .build()
                    ).queueUrl();

            String body =
                    objectMapper.writeValueAsString(event);

            sqsClient.sendMessage(
                    SendMessageRequest.builder()
                            .queueUrl(queueUrl)
                            .messageBody(body)
                            .build()
            );

        } catch (Exception exception) {
            log.error(
                    "Failed to publish SQS event. queue={}",
                    queueName,
                    exception
            );
            throw new AppException(
                    ErrorCode.SQS_PUBLISH_FAILED
            );
        }
    }
}
