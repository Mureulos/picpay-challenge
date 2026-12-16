package com.picpaysimplificado.exceptions;

public class NotificationServiceException extends RuntimeException {
    public NotificationServiceException() {
        super("Notification service is unavailable.");
    }
}
