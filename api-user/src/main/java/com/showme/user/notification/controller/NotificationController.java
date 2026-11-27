package com.showme.user.notification.controller;

import com.showme.core.common.ApiResponse;
import com.showme.core.common.CursorResponse;
import com.showme.user.notification.dto.*;
import com.showme.user.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "알림")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "알림 목록", description = "최신순 커서. 문구는 조회 시점의 닉네임으로 만든다")
    @GetMapping
    public ApiResponse<CursorResponse<NotificationResponse>> list(
            @AuthenticationPrincipal Long me,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiResponse.ok(notificationService.list(me, cursor, size));
    }

    @Operation(summary = "미읽음 알림 수")
    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountResponse> unreadCount(@AuthenticationPrincipal Long me) {
        return ApiResponse.ok(new UnreadCountResponse(notificationService.unreadCount(me)));
    }

    @Operation(summary = "알림 읽음 처리")
    @PatchMapping("/{id}/read")
    public ApiResponse<Void> read(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        notificationService.read(me, id);
        return ApiResponse.ok();
    }

    @Operation(summary = "모두 읽음 처리", description = "처리한 건수 반환")
    @PatchMapping("/read-all")
    public ApiResponse<Integer> readAll(@AuthenticationPrincipal Long me) {
        return ApiResponse.ok(notificationService.readAll(me));
    }

    @Operation(summary = "푸시 수신 설정 조회")
    @GetMapping("/settings")
    public ApiResponse<NotificationSettingResponse> setting(@AuthenticationPrincipal Long me) {
        return ApiResponse.ok(notificationService.getSetting(me));
    }

    @Operation(summary = "푸시 수신 설정 변경", description = "앱 내 알림 목록에는 설정과 관계없이 쌓인다")
    @PutMapping("/settings")
    public ApiResponse<NotificationSettingResponse> updateSetting(@AuthenticationPrincipal Long me,
                                                                  @Valid @RequestBody NotificationSettingRequest request) {
        return ApiResponse.ok(notificationService.updateSetting(me, request));
    }
}
