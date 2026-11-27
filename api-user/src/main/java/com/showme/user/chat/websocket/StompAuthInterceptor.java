package com.showme.user.chat.websocket;

import com.showme.user.chat.event.ChatEventListener;
import com.showme.user.chat.service.ChatService;
import com.showme.user.jwt.UserJwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * STOMP 프레임 단위 인가.
 * CONNECT: Authorization 헤더의 JWT 검증 / SUBSCRIBE: 채팅방 참여자만 그 방 토픽 구독 / SEND: 인증된 연결만
 */
@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_QUEUE_PREFIX = "/user/queue/";

    private final UserJwtProvider jwtProvider;
    private final ChatService chatService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) return message;

        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            accessor.setUser(new StompPrincipal(authenticate(accessor.getFirstNativeHeader("Authorization"))));
        } else if (command == StompCommand.SUBSCRIBE) {
            authorizeSubscribe(accessor);
        } else if (command == StompCommand.SEND && !(accessor.getUser() instanceof StompPrincipal)) {
            throw new MessageDeliveryException("인증이 필요합니다.");
        }
        return message;
    }

    private Long authenticate(String header) {
        if (header == null || !header.startsWith(BEARER_PREFIX)) throw new MessageDeliveryException("인증이 필요합니다.");
        String token = header.substring(BEARER_PREFIX.length());
        if (!jwtProvider.isValidAccessToken(token)) throw new MessageDeliveryException("유효하지 않은 토큰입니다.");
        return jwtProvider.extractMemberId(token);
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        if (!(accessor.getUser() instanceof StompPrincipal principal)) throw new MessageDeliveryException("인증이 필요합니다.");
        String destination = accessor.getDestination();
        if (destination == null) throw new MessageDeliveryException("구독 경로가 없습니다.");
        if (destination.startsWith(USER_QUEUE_PREFIX)) return;
        if (!destination.startsWith(ChatEventListener.ROOM_TOPIC)) throw new MessageDeliveryException("구독할 수 없는 경로입니다.");

        Long roomId;
        try {
            roomId = Long.parseLong(destination.substring(ChatEventListener.ROOM_TOPIC.length()));
        } catch (NumberFormatException e) {
            throw new MessageDeliveryException("구독할 수 없는 경로입니다.");
        }
        if (!chatService.isParticipant(principal.memberId(), roomId)) {
            throw new MessageDeliveryException("채팅방에 접근 권한이 없습니다.");
        }
    }
}
