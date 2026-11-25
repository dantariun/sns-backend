package com.showme.user.comment.dto;

import com.showme.core.entity.post.PostComment;
import com.showme.user.common.AuthorResponse;

import java.time.LocalDateTime;

/**
 * 삭제된 댓글(답글이 남아 자리를 지키는 경우)과 남이 쓴 블라인드 댓글은 content·author 를 비운다.
 * replyCount 는 최상위 댓글에만 의미가 있다.
 */
public record CommentResponse(
        Long id,
        Long parentId,
        AuthorResponse author,
        String content,
        int likeCount,
        long replyCount,
        boolean liked,
        boolean mine,
        boolean deleted,
        boolean blinded,
        LocalDateTime createdAt
) {
    public static CommentResponse of(PostComment c, AuthorResponse author, long replyCount, boolean liked, Long me) {
        boolean mine = c.isOwnedBy(me);
        boolean hidden = c.isDeleted() || (c.isBlinded() && !mine);
        return new CommentResponse(c.getId(), c.getParentId(),
                c.isDeleted() ? null : author,
                hidden ? null : c.getContent(),
                c.getLikeCount(), replyCount, liked, mine, c.isDeleted(), c.isBlinded(), c.getCreatedAt());
    }
}
