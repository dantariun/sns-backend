package com.showme.core.notification.push;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Firebase 를 쓰지 않는 환경(로컬·관리자 API) — 발송 대신 로그로 남긴다 */
@Slf4j
@Component
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingPushSender implements PushSender {

    @Override
    public PushResult send(PushMessage message) {
        log.info("[PUSH] title={} body={} data={}", message.title(), message.body(), message.data());
        return PushResult.SENT;
    }
}
