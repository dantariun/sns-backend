package com.showme.core.notification.push;

import java.util.Map;

/** data 는 앱이 알림을 눌렀을 때 이동할 화면 정보 (type, targetId 등) */
public record PushMessage(String token, String title, String body, Map<String, String> data) {
}
