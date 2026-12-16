package com.picpaysimplificado.services;

import com.picpaysimplificado.dtos.NotificationDTO;
import com.picpaysimplificado.exceptions.NotificationServiceException;
import com.picpaysimplificado.infra.RabbitMQConfig;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {
    @Autowired
    private NotificationService notificationService;

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void consume(NotificationDTO notification) {
        try {
            this.notificationService.sendNotification(notification);
        } catch (NotificationServiceException exception) {
            throw new AmqpRejectAndDontRequeueException(exception);
        }
    }
}
