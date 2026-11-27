package com.showme.user.notification.event;

import com.showme.core.entity.notification.NotificationType;

public record NotificationEvent(Long receiverId, Long actorId, NotificationType type, Long targetId, Long postId) {
}
