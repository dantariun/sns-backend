package com.showme.user.member.repository;

import com.querydsl.core.types.EntityPath;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.DateTimePath;
import com.querydsl.core.types.dsl.NumberPath;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.entity.post.PostVisibility;
import com.showme.user.member.dto.PostSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.showme.core.entity.post.QPost.post;
import static com.showme.core.entity.post.QPostBookmark.postBookmark;
import static com.showme.core.entity.post.QPostLike.postLike;

@Repository
@RequiredArgsConstructor
public class UserMemberQueryRepository {

    private final JPAQueryFactory queryFactory;

    public long countVisiblePosts(Long memberId) {
        Long count = queryFactory.select(post.count()).from(post)
                .where(post.memberId.eq(memberId), post.deletedAt.isNull(), post.blinded.isFalse())
                .fetchOne();
        return count != null ? count : 0L;
    }

    public Page<PostSummaryResponse> findLikedPosts(Long memberId, Pageable pageable) {
        return savedPosts(postLike, postLike.memberId, postLike.postId, postLike.createdAt, memberId, pageable);
    }

    public Page<PostSummaryResponse> findBookmarkedPosts(Long memberId, Pageable pageable) {
        return savedPosts(postBookmark, postBookmark.memberId, postBookmark.postId, postBookmark.createdAt, memberId, pageable);
    }

    /** 좋아요·북마크 목록 — 삭제·블라인드된 글과 남의 비공개 글은 숨긴다 */
    private Page<PostSummaryResponse> savedPosts(EntityPath<?> root, NumberPath<Long> ownerColumn, NumberPath<Long> postColumn,
                                                 DateTimePath<LocalDateTime> savedAt, Long memberId, Pageable pageable) {
        var visible = post.deletedAt.isNull()
                .and(post.blinded.isFalse())
                .and(post.visibility.eq(PostVisibility.PUBLIC).or(post.memberId.eq(memberId)));

        List<PostSummaryResponse> content = queryFactory
                .select(Projections.constructor(PostSummaryResponse.class,
                        post.id, post.memberId, post.content, post.likeCount, post.commentCount,
                        post.createdAt, savedAt))
                .from(root)
                .join(post).on(post.id.eq(postColumn))
                .where(ownerColumn.eq(memberId), visible)
                .orderBy(savedAt.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory.select(postColumn.count())
                .from(root)
                .join(post).on(post.id.eq(postColumn))
                .where(ownerColumn.eq(memberId), visible)
                .fetchOne();
        return new PageImpl<>(content, pageable, Optional.ofNullable(total).orElse(0L));
    }
}
