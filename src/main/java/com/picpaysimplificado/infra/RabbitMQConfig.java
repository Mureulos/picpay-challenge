package com.picpaysimplificado.infra;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    public static final String NOTIFICATION_QUEUE = "notifications";
    public static final String NOTIFICATION_RETRY_QUEUE = "notifications.retry";
    public static final int RETRY_DELAY_MS = 10000;

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(NOTIFICATION_RETRY_QUEUE)
                .build();
    }

    @Bean
    public Queue notificationRetryQueue() {
        return QueueBuilder.durable(NOTIFICATION_RETRY_QUEUE)
                .ttl(RETRY_DELAY_MS)
                .deadLetterExchange("")
                .deadLetterRoutingKey(NOTIFICATION_QUEUE)
                .build();
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
