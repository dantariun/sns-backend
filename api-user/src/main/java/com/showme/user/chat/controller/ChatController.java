package com.showme.user.chat.controller;

import com.showme.core.common.ApiResponse;
import com.showme.core.common.CursorResponse;
import com.showme.core.common.PageResponse;
import com.showme.user.chat.dto.*;
import com.showme.user.chat.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "채팅")
@RestController
@RequestMapping("/chat/rooms")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @Operation(summary = "DM 채팅방 열기", description = "이미 있으면 기존 방 id, 없으면 새로 만든다. 차단 관계면 불가")
    @PostMapping
    public ApiResponse<Long> open(@AuthenticationPrincipal Long me, @Valid @RequestBody OpenRoomRequest request) {
        return ApiResponse.ok(chatService.openRoom(me, request.targetId()));
    }

    @Operation(summary = "채팅방 목록", description = "최근 대화순, 방별 미읽음 수 포함")
    @GetMapping
    public ApiResponse<PageResponse<ChatRoomResponse>> rooms(
            @AuthenticationPrincipal Long me, @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(chatService.rooms(me, pageable));
    }

    @Operation(summary = "전체 미읽음 메시지 수")
    @GetMapping("/unread-count")
    public ApiResponse<ChatUnreadResponse> unreadCount(@AuthenticationPrincipal Long me) {
        return ApiResponse.ok(new ChatUnreadResponse(chatService.totalUnread(me)));
    }

    @Operation(summary = "메시지 목록", description = "최신순 커서")
    @GetMapping("/{roomId}/messages")
    public ApiResponse<CursorResponse<ChatMessageResponse>> messages(
            @AuthenticationPrincipal Long me, @PathVariable Long roomId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(chatService.messages(me, roomId, cursor, size));
    }

    @Operation(summary = "메시지 보내기 (REST)", description = "WebSocket 을 쓸 수 없을 때. 보낸 메시지는 구독자에게 똑같이 방송된다")
    @PostMapping("/{roomId}/messages")
    public ApiResponse<ChatMessageResponse> send(@AuthenticationPrincipal Long me, @PathVariable Long roomId,
                                                 @Valid @RequestBody SendMessageRequest request) {
        return ApiResponse.ok(chatService.send(me, roomId, request.content()));
    }

    @Operation(summary = "읽음 처리", description = "방의 마지막 메시지까지 읽음. 상대에게 READ 이벤트 방송")
    @PatchMapping("/{roomId}/read")
    public ApiResponse<Void> read(@AuthenticationPrincipal Long me, @PathVariable Long roomId) {
        chatService.read(me, roomId);
        return ApiResponse.ok();
    }
}
