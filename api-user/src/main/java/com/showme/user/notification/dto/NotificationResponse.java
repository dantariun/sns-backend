package com.showme.user.notification.dto;

import com.showme.core.entity.notification.NotificationType;
import com.showme.user.common.AuthorResponse;

import java.time.LocalDateTime;

/** actor 는 시스템 알림이면 null */
public record NotificationResponse(
        Long id,
        NotificationType type,
        AuthorResponse actor,
        Long targetId,
        Long postId,
        String message,
        boolean read,
        LocalDateTime createdAt
) {
}
