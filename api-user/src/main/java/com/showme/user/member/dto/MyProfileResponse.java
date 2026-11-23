package com.showme.user.member.dto;

import com.showme.core.entity.member.Member;

import java.time.LocalDateTime;

public record MyProfileResponse(
        Long id,
        String email,
        String nickname,
        String phoneNo,
        String bio,
        String profileImageUrl,
        long followersCount,
        long followingsCount,
        long postCount,
        LocalDateTime withdrawalRequestedAt,
        LocalDateTime createdAt
) {
    public static MyProfileResponse of(Member m, long followers, long followings, long posts) {
        return new MyProfileResponse(m.getId(), m.getLoginId(), m.getNickname(), m.getPhoneNo(), m.getBio(),
                m.getProfileImageUrl(), followers, followings, posts, m.getWithdrawalRequestedAt(), m.getCreatedAt());
    }
}
