package com.showme.user.chat.controller;

import com.showme.core.exception.BusinessException;
import com.showme.user.chat.dto.SendMessageRequest;
import com.showme.user.chat.service.ChatService;
import com.showme.user.chat.websocket.StompPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

/** SEND /pub/chat/{roomId} {"content": "..."} — 저장 후 /topic/chat/rooms/{roomId} 로 방송된다 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatStompController {

    private final ChatService chatService;

    @MessageMapping("/chat/{roomId}")
    public void send(@DestinationVariable Long roomId, @Payload SendMessageRequest request, Principal principal) {
        chatService.send(((StompPrincipal) principal).memberId(), roomId, request.content());
    }

    @MessageExceptionHandler(BusinessException.class)
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public Map<String, Object> handleBusiness(BusinessException e) {
        return Map.of("success", false, "message", e.getMessage());
    }

    @MessageExceptionHandler(Exception.class)
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public Map<String, Object> handleUnexpected(Exception e) {
        log.error("STOMP 처리 오류", e);
        return Map.of("success", false, "message", "메시지를 처리하지 못했습니다.");
    }
}
