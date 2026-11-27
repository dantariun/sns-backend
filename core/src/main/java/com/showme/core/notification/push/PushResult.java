package com.showme.core.notification.push;

public enum PushResult {
    SENT,
    INVALID_TOKEN,  // 앱 삭제 등으로 더 이상 유효하지 않은 토큰 — 회원 토큰을 지운다
    FAILED
}
