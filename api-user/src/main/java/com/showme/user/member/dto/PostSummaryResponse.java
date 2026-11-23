package com.showme.user.member.dto;

import java.time.LocalDateTime;

/** 그리드·목록용 게시물 요약. savedAt 은 좋아요·북마크한 시각 */
public record PostSummaryResponse(
        Long id,
        Long authorId,
        String content,
        int likeCount,
        int commentCount,
        LocalDateTime createdAt,
        LocalDateTime savedAt
) {
}
