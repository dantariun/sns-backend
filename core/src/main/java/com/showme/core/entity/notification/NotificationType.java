package com.showme.core.entity.notification;

public enum NotificationType {
    FOLLOW,            // targetId = 팔로우한 회원
    POST_LIKE,         // targetId = 게시물
    COMMENT,           // targetId = 댓글, postId = 게시물
    REPLY,             // targetId = 답글, postId = 게시물
    COMMENT_LIKE,      // targetId = 댓글, postId = 게시물
    INQUIRY_ANSWERED   // targetId = 문의, actor 없음
}
