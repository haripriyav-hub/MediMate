package com.medimate.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import java.io.InputStream;

@Configuration
public class FcmConfig {
    private static final Logger log = LoggerFactory.getLogger(FcmConfig.class);

    @Value("${firebase.config.path}")
    private String configPath;

    @PostConstruct
    public void init() {
        try {
            if (FirebaseApp.getApps().isEmpty()) {
                InputStream stream = getClass().getClassLoader().getResourceAsStream(configPath);
                if (stream == null) {
                    log.warn("firebase-service-account.json not found — FCM push disabled. " +
                             "Place it in src/main/resources/ to enable notifications.");
                    return;
                }
                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(stream))
                        .build();
                FirebaseApp.initializeApp(options);
                log.info("Firebase initialized successfully");
            }
        } catch (Exception e) {
            log.warn("Firebase init failed (FCM disabled): {}", e.getMessage());
        }
    }
}
