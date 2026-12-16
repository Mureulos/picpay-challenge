package com.picpaysimplificado.services;

import com.picpaysimplificado.domain.user.User;
import com.picpaysimplificado.dtos.NotificationDTO;
import com.picpaysimplificado.exceptions.NotificationServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class NotificationService {
    @Autowired
    private RestClient restClient;

    public void sendNotification(User user, String message) {
        String email = user.getEmail();
        NotificationDTO notificationRequest = new NotificationDTO(email, message);

        String notificationEndpoint = "https://util.devi.tools/api/v1/notify";

        ResponseEntity<Void> notificationResponse;

        try {
            notificationResponse = this.restClient.post()
                    .uri(notificationEndpoint)
                    .body(notificationRequest)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {})
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new NotificationServiceException();
        }

        if (!notificationResponse.getStatusCode().is2xxSuccessful()) {
            throw new NotificationServiceException();
        }
    }
}
