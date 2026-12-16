package com.picpaysimplificado.services;

import com.picpaysimplificado.domain.user.User;
import com.picpaysimplificado.dtos.NotificationDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class NotificationService {
    @Autowired
    private RestClient restClient;

    public void sendNotification(User user, String message) throws Exception {
        String email = user.getEmail();
        NotificationDTO notificationRequest = new NotificationDTO(email, message);

        String notificationEndpoint = "https://util.devi.tools/api/v1/notify";

        ResponseEntity<Void> notificationResponse = this.restClient.post()
                .uri(notificationEndpoint)
                .body(notificationRequest)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {})
                .toBodilessEntity();

        if (!notificationResponse.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Failed to send notification");
        }
    }
}
