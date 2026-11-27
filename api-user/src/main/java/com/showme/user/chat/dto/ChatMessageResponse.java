package com.showme.user.chat.dto;

import com.showme.core.entity.chat.ChatMessage;

import java.time.LocalDateTime;

public record ChatMessageResponse(Long id, Long roomId, Long senderId, String content, LocalDateTime createdAt) {

    public static ChatMessageResponse from(ChatMessage m) {
        return new ChatMessageResponse(m.getId(), m.getRoomId(), m.getSenderId(), m.getContent(), m.getCreatedAt());
    }
}
