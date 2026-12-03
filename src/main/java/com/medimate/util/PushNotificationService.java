package com.medimate.util;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PushNotificationService {
    private static final Logger log = LoggerFactory.getLogger(PushNotificationService.class);

    public boolean sendNotification(String fcmToken, String title, String body) {
        if (fcmToken == null || fcmToken.isBlank()) {
            log.warn("No FCM token — skipping push");
            return false;
        }
        if (!isEnabled()) {
            log.warn("Firebase not initialized — skipping push");
            return false;
        }
        try {
            Message message = Message.builder()
                    .setToken(fcmToken)
                    .setNotification(Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build())
                    .putData("type", "medicine_reminder")
                    .build();
            String response = FirebaseMessaging.getInstance().send(message);
            log.info("FCM sent: {}", response);
            return true;
        } catch (FirebaseMessagingException e) {
            log.error("FCM error: {}", e.getMessage());
            return false;
        }
    }

    public boolean isEnabled() {
        return !FirebaseApp.getApps().isEmpty();
    }
}
