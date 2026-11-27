package com.showme.user.chat.dto;

import com.showme.user.common.AuthorResponse;

import java.time.LocalDateTime;

public record ChatRoomResponse(
        Long id,
        AuthorResponse partner,
        String lastMessage,
        LocalDateTime lastMessageAt,
        long unreadCount
) {
}
