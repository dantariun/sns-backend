package com.showme.user.post.dto;

import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostVisibility;
import com.showme.user.common.AuthorResponse;

import java.time.LocalDateTime;
import java.util.List;

public record PostResponse(
        Long id,
        AuthorResponse author,
        String content,
        List<String> mediaUrls,
        List<String> tags,
        PostVisibility visibility,
        int likeCount,
        int commentCount,
        boolean liked,
        boolean bookmarked,
        boolean mine,
        boolean blinded,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PostResponse of(Post p, AuthorResponse author, boolean liked, boolean bookmarked, Long me) {
        return new PostResponse(p.getId(), author, p.getContent(), List.copyOf(p.getMediaUrls()),
                List.copyOf(p.getTags()), p.getVisibility(), p.getLikeCount(), p.getCommentCount(),
                liked, bookmarked, p.isOwnedBy(me), p.isBlinded(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
