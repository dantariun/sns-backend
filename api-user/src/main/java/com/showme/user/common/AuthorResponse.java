package com.showme.user.common;

import com.showme.core.entity.member.Member;

public record AuthorResponse(Long id, String nickname, String profileImageUrl) {

    public static AuthorResponse from(Member m) {
        return new AuthorResponse(m.getId(), m.getNickname(), m.getProfileImageUrl());
    }

    public static AuthorResponse unknown(Long id) {
        return new AuthorResponse(id, null, null);
    }
}
