package com.picpaysimplificado.services;

import com.picpaysimplificado.dtos.NotificationDTO;
import com.picpaysimplificado.exceptions.NotificationServiceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationConsumerTest {
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationConsumer notificationConsumer;

    private final NotificationDTO notification = new NotificationDTO("ana@email.com", "You received a new transaction");

    @Test
    void shouldSendNotificationWhenServiceIsAvailable() {
        assertThatCode(() -> notificationConsumer.consume(notification)).doesNotThrowAnyException();

        verify(notificationService).sendNotification(notification);
    }

    @Test
    void shouldRejectMessageToRetryQueueWhenServiceFails() {
        doThrow(new NotificationServiceException()).when(notificationService).sendNotification(notification);

        assertThatThrownBy(() -> notificationConsumer.consume(notification))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    }
}
