package com.showme.user.chat.event;

import com.showme.user.chat.dto.ChatMessageResponse;

public record ChatMessageSentEvent(ChatMessageResponse message, Long receiverId, String senderNickname) {
}
