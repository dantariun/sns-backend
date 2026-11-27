package com.showme.user.chat.event;

public record ChatReadEvent(Long roomId, Long readerId, Long lastReadMessageId) {
}
