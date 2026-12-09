package com.devaihub.backend.services;

import com.devaihub.backend.dto.NotificationResponse;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationWebSocketService(
            SimpMessagingTemplate messagingTemplate
    ) {
        this.messagingTemplate = messagingTemplate;
    }

    public void sendNotification(
            Long userId,
            NotificationResponse notification
    ) {
        messagingTemplate.convertAndSend(
                "/topic/users/" + userId + "/notifications",
                notification
        );
    }
}