package com.karius.cartservice.event;

import com.karius.cartservice.configuration.SqsProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockResultConsumer {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;
    private final StockResultHandler resultHandler;

    @Scheduled(fixedDelayString = "${app.sqs.poll-delay-ms:1000}")
    public void poll() {
        String queueUrl = null;
        try {
            queueUrl = sqsClient.getQueueUrl(builder ->
                    builder.queueName(properties.stockResultQueueName())
            ).queueUrl();
            var response = sqsClient.receiveMessage(
                    ReceiveMessageRequest.builder()
                            .queueUrl(queueUrl)
                            .maxNumberOfMessages(10)
                            .visibilityTimeout(30)
                            .build()
            );

            for (Message message : response.messages()) {
                process(queueUrl, message);
            }
        } catch (Exception exception) {
            log.error(
                    "Failed polling stock result queue={}",
                    properties.stockResultQueueName(),
                    exception
            );
        }
    }

    private void process(String queueUrl, Message message) {
        StockResultEvent event = null;
        try {
            event = objectMapper.readValue(message.body(), StockResultEvent.class);
            resultHandler.handle(event);
            sqsClient.deleteMessage(
                    DeleteMessageRequest.builder()
                            .queueUrl(queueUrl)
                            .receiptHandle(message.receiptHandle())
                            .build()
            );
        } catch (Exception exception) {
            log.error(
                    "Failed processing stock result. resultEventId={}, messageId={}",
                    event == null ? null : event.resultEventId(),
                    message.messageId(),
                    exception
            );
        }
    }
}
