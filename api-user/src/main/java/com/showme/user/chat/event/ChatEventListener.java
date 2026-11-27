package com.showme.user.chat.event;

import com.showme.core.notification.NotificationWriter;
import com.showme.user.chat.dto.ChatEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** 메시지가 DB 에 커밋된 뒤에만 방송·푸시한다 — 받은 메시지가 나중에 사라지는 일이 없게 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatEventListener {

    public static final String ROOM_TOPIC = "/topic/chat/rooms/";

    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationWriter notificationWriter;

    @TransactionalEventListener
    public void onSent(ChatMessageSentEvent event) {
        messagingTemplate.convertAndSend(ROOM_TOPIC + event.message().roomId(), ChatEvent.message(event.message()));
        try {
            notificationWriter.pushChat(event.receiverId(), event.senderNickname(),
                    event.message().content(), event.message().roomId());
        } catch (RuntimeException e) {
            log.warn("채팅 푸시 실패 roomId={}", event.message().roomId(), e);
        }
    }

    @TransactionalEventListener
    public void onRead(ChatReadEvent event) {
        messagingTemplate.convertAndSend(ROOM_TOPIC + event.roomId(),
                ChatEvent.read(event.readerId(), event.lastReadMessageId()));
    }
}
