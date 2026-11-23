package com.showme.user.follow.dto;

import java.time.LocalDateTime;

/** following: 조회하는 내가 이 회원을 팔로우 중인지 (맞팔 버튼 표시용) */
public record FollowMemberResponse(
        Long id,
        String nickname,
        String profileImageUrl,
        boolean following,
        LocalDateTime followedAt
) {
}
