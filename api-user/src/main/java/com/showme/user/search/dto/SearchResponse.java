package com.showme.user.search.dto;

import com.showme.user.post.dto.PostResponse;

import java.util.List;

/** type 이 ALL 이면 세 영역을 모두 채우고, 그 외에는 해당 영역만 채운다 (나머지는 빈 목록) */
public record SearchResponse(
        String keyword,
        List<UserResult> users,
        List<PostResponse> posts,
        List<TagResult> tags
) {
}
