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
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class FcmConfig {
    private static final Logger log = LoggerFactory.getLogger(FcmConfig.class);

    @Value("${firebase.config.path}")
    private String configPath;

    @PostConstruct
    public void init() {
        try {
            if (FirebaseApp.getApps().isEmpty()) {
                // A file on disk (e.g. a Render secret file at /etc/secrets/...) wins over the classpath copy
                Path file = Path.of(configPath);
                InputStream stream = Files.isRegularFile(file)
                        ? Files.newInputStream(file)
                        : getClass().getClassLoader().getResourceAsStream(configPath);
                if (stream == null) {
                    log.warn("Firebase service account not found at '{}' — FCM push disabled. " +
                             "Place it in src/main/resources/ or set FIREBASE_CONFIG_PATH to its file path.", configPath);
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
