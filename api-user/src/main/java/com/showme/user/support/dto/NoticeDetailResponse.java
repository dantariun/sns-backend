package com.showme.user.support.dto;

import com.showme.core.entity.notice.Notice;

import java.time.LocalDateTime;

public record NoticeDetailResponse(Long id, String title, String content, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static NoticeDetailResponse from(Notice n) {
        return new NoticeDetailResponse(n.getId(), n.getTitle(), n.getContent(), n.getCreatedAt(), n.getUpdatedAt());
    }
}
