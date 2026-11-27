package com.showme.user.chat.dto;

/**
 * /topic/chat/rooms/{roomId} 로 방송하는 이벤트.
 * MESSAGE: message 채움 / READ: readerId 가 lastReadMessageId 까지 읽음 (상대 화면의 읽음 표시 갱신)
 */
public record ChatEvent(String type, ChatMessageResponse message, Long readerId, Long lastReadMessageId) {

    public static ChatEvent message(ChatMessageResponse message) {
        return new ChatEvent("MESSAGE", message, null, null);
    }

    public static ChatEvent read(Long readerId, Long lastReadMessageId) {
        return new ChatEvent("READ", null, readerId, lastReadMessageId);
    }
}
