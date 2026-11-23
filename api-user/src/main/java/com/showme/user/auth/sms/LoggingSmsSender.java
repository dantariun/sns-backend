package com.showme.user.auth.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** 실제 SMS 업체 연동 전까지 쓰는 구현 — 발송 대신 로그로 남긴다. 업체 구현은 @Primary 로 추가한다 */
@Slf4j
@Component
public class LoggingSmsSender implements SmsSender {

    @Override
    public void send(String phoneNo, String message) {
        log.info("[SMS] to={} message={}", mask(phoneNo), message);
    }

    private static String mask(String phoneNo) {
        return phoneNo.length() > 4 ? "*".repeat(phoneNo.length() - 4) + phoneNo.substring(phoneNo.length() - 4) : phoneNo;
    }
}
