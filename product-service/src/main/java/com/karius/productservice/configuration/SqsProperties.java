package com.karius.productservice.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties(prefix = "app.sqs")
public record SqsProperties(
        URI endpoint,
        String region,
        String accessKey,
        String secretKey,
        String cartAddQueueName,
        String cartRemoveQueueName,
        String stockResultQueueName,
        long pollDelayMs
) {
}
