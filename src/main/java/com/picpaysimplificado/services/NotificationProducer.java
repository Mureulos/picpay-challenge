package com.picpaysimplificado.services;

import com.picpaysimplificado.domain.wallet.Wallet;
import com.picpaysimplificado.dtos.NotificationDTO;
import com.picpaysimplificado.infra.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class NotificationProducer {
    @Autowired
    private RabbitTemplate rabbitTemplate;

    public void sendNotification(Wallet wallet, String message) {
        NotificationDTO notification = new NotificationDTO(wallet.getEmail(), message);
        this.rabbitTemplate.convertAndSend(RabbitMQConfig.NOTIFICATION_QUEUE, notification);
    }
}
