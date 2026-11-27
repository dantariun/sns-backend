package com.showme.core.notification.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

@Slf4j
@Component
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")
public class FcmPushSender implements PushSender {

    private static final String APP_NAME = "showme";

    private final FirebaseMessaging messaging;

    public FcmPushSender(@Value("${firebase.service-account-path}") String serviceAccountPath) throws IOException {
        FirebaseApp app = FirebaseApp.getApps().stream()
                .filter(a -> a.getName().equals(APP_NAME))
                .findFirst()
                .orElseGet(() -> initialize(serviceAccountPath));
        this.messaging = FirebaseMessaging.getInstance(app);
    }

    @Override
    public PushResult send(PushMessage message) {
        try {
            messaging.send(Message.builder()
                    .setToken(message.token())
                    .setNotification(Notification.builder().setTitle(message.title()).setBody(message.body()).build())
                    .putAllData(message.data())
                    .build());
            return PushResult.SENT;
        } catch (FirebaseMessagingException e) {
            MessagingErrorCode code = e.getMessagingErrorCode();
            if (code == MessagingErrorCode.UNREGISTERED || code == MessagingErrorCode.INVALID_ARGUMENT) {
                return PushResult.INVALID_TOKEN;
            }
            log.warn("FCM 발송 실패 code={} message={}", code, e.getMessage());
            return PushResult.FAILED;
        }
    }

    private static FirebaseApp initialize(String path) {
        try (InputStream in = new FileInputStream(path)) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(in))
                    .build();
            return FirebaseApp.initializeApp(options, APP_NAME);
        } catch (IOException e) {
            throw new IllegalStateException("Firebase 서비스 계정 파일을 읽을 수 없습니다: " + path, e);
        }
    }
}
