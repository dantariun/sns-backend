package com.showme.user.member.dto;

import com.showme.core.entity.member.Member;

/** 타인 프로필 — following: 내가 이 회원을 팔로우 중, blocked: 내가 이 회원을 차단 중 */
public record MemberProfileResponse(
        Long id,
        String nickname,
        String bio,
        String profileImageUrl,
        long followersCount,
        long followingsCount,
        long postCount,
        boolean following,
        boolean blocked
) {
    public static MemberProfileResponse of(Member m, long followers, long followings, long posts,
                                           boolean following, boolean blocked) {
        return new MemberProfileResponse(m.getId(), m.getNickname(), m.getBio(), m.getProfileImageUrl(),
                followers, followings, posts, following, blocked);
    }
}
