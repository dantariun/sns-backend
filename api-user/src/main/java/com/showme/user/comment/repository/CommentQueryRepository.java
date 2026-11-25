package com.showme.user.comment.repository;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.entity.post.PostComment;
import com.showme.core.entity.post.QPostComment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.showme.core.entity.post.QCommentLike.commentLike;
import static com.showme.core.entity.post.QPostComment.postComment;
import static com.showme.user.post.repository.PostQueryRepository.notBlockedWith;

@Repository
@RequiredArgsConstructor
public class CommentQueryRepository {

    private static final QPostComment reply = new QPostComment("reply");

    private final JPAQueryFactory queryFactory;

    /**
     * 최상위 댓글, 오래된 순 커서 (id > cursor), size + 1 건.
     * 삭제된 댓글은 살아 있는 답글이 있을 때만 자리를 남긴다.
     */
    public List<PostComment> findTopLevel(Long me, Long postId, Long cursor, int size) {
        BooleanExpression aliveOrHasReplies = postComment.deletedAt.isNull()
                .or(JPAExpressions.selectOne().from(reply)
                        .where(reply.parentId.eq(postComment.id), reply.deletedAt.isNull()).exists());

        return queryFactory.selectFrom(postComment)
                .where(postComment.postId.eq(postId),
                        postComment.parentId.isNull(),
                        aliveOrHasReplies,
                        notBlockedWith(me, postComment.memberId),
                        after(cursor))
                .orderBy(postComment.id.asc())
                .limit(size + 1L)
                .fetch();
    }

    public List<PostComment> findReplies(Long me, Long parentId, Long cursor, int size) {
        return queryFactory.selectFrom(postComment)
                .where(postComment.parentId.eq(parentId),
                        postComment.deletedAt.isNull(),
                        notBlockedWith(me, postComment.memberId),
                        after(cursor))
                .orderBy(postComment.id.asc())
                .limit(size + 1L)
                .fetch();
    }

    /** 부모 id → 살아 있는 답글 수 */
    public Map<Long, Long> countReplies(Collection<Long> parentIds) {
        if (parentIds.isEmpty()) return Map.of();
        return queryFactory.select(postComment.parentId, postComment.count())
                .from(postComment)
                .where(postComment.parentId.in(parentIds), postComment.deletedAt.isNull())
                .groupBy(postComment.parentId)
                .fetch().stream()
                .collect(Collectors.toMap(t -> t.get(postComment.parentId), t -> t.get(postComment.count())));
    }

    public Set<Long> findLikedCommentIds(Long me, Collection<Long> commentIds) {
        if (commentIds.isEmpty()) return Set.of();
        return new HashSet<>(queryFactory.select(commentLike.commentId).from(commentLike)
                .where(commentLike.memberId.eq(me), commentLike.commentId.in(commentIds)).fetch());
    }

    private static BooleanExpression after(Long cursor) {
        return cursor != null ? postComment.id.gt(cursor) : null;
    }
}
