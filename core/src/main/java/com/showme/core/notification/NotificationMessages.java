package com.showme.core.notification;

import com.showme.core.entity.notification.NotificationType;

/** 알림 문구 — 목록 응답과 푸시가 같은 문구를 쓴다 */
public final class NotificationMessages {

    private NotificationMessages() {
    }

    public static String of(NotificationType type, String actorNickname) {
        String actor = actorNickname != null ? actorNickname : "알 수 없는 사용자";
        return switch (type) {
            case FOLLOW -> actor + "님이 회원님을 팔로우하기 시작했습니다.";
            case POST_LIKE -> actor + "님이 회원님의 게시물을 좋아합니다.";
            case COMMENT -> actor + "님이 회원님의 게시물에 댓글을 남겼습니다.";
            case REPLY -> actor + "님이 회원님의 댓글에 답글을 남겼습니다.";
            case COMMENT_LIKE -> actor + "님이 회원님의 댓글을 좋아합니다.";
            case INQUIRY_ANSWERED -> "문의하신 내용에 답변이 등록되었습니다.";
        };
    }
}
