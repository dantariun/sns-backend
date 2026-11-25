package com.showme.user.post.repository;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberPath;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.entity.member.MemberStatus;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostVisibility;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.showme.core.entity.follow.QFollow.follow;
import static com.showme.core.entity.member.QMember.member;
import static com.showme.core.entity.member.QMemberBlock.memberBlock;
import static com.showme.core.entity.post.QPost.post;
import static com.showme.core.entity.post.QPostBookmark.postBookmark;
import static com.showme.core.entity.post.QPostHidden.postHidden;
import static com.showme.core.entity.post.QPostLike.postLike;

@Repository
@RequiredArgsConstructor
public class PostQueryRepository {

    private final JPAQueryFactory queryFactory;

    /** 내가 팔로우하는 회원 + 내 글. 최신순 커서 (id < cursor), size + 1 건 */
    public List<Post> findFollowingFeed(Long me, Long cursor, int size) {
        BooleanExpression authors = post.memberId.eq(me).or(post.memberId.in(
                JPAExpressions.select(follow.followingId).from(follow).where(follow.followerId.eq(me))));

        return queryFactory.selectFrom(post)
                .join(member).on(member.id.eq(post.memberId))
                .where(authors, visibleTo(me), member.status.ne(MemberStatus.WITHDRAWN), before(cursor))
                .orderBy(post.id.desc())
                .limit(size + 1L)
                .fetch();
    }

    /** 특정 회원의 게시물. 본인이면 비공개·블라인드 글도 포함 */
    public List<Post> findByAuthor(Long me, Long authorId, Long cursor, int size) {
        return queryFactory.selectFrom(post)
                .where(post.memberId.eq(authorId), visibleTo(me), before(cursor))
                .orderBy(post.id.desc())
                .limit(size + 1L)
                .fetch();
    }

    /**
     * 추천 피드 — 최근 7일 공개 글 중 내가 팔로우하지 않는 회원의 글을 반응순으로.
     * 관심 없음 처리한 글, 차단 관계, 정지·탈퇴 회원의 글은 제외한다.
     */
    public List<Post> findRecommendFeed(Long me, Pageable pageable) {
        return queryFactory.selectFrom(post)
                .join(member).on(member.id.eq(post.memberId))
                .where(post.deletedAt.isNull(),
                        post.blinded.isFalse(),
                        post.visibility.eq(PostVisibility.PUBLIC),
                        post.memberId.ne(me),
                        post.createdAt.goe(LocalDateTime.now().minusDays(7)),
                        member.status.eq(MemberStatus.ACTIVE),
                        post.memberId.notIn(JPAExpressions.select(follow.followingId).from(follow)
                                .where(follow.followerId.eq(me))),
                        JPAExpressions.selectOne().from(postHidden)
                                .where(postHidden.memberId.eq(me), postHidden.postId.eq(post.id)).notExists(),
                        notBlockedWith(me, post.memberId))
                .orderBy(post.likeCount.desc(), post.commentCount.desc(), post.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public Set<Long> findLikedPostIds(Long me, Collection<Long> postIds) {
        if (postIds.isEmpty()) return Set.of();
        return new HashSet<>(queryFactory.select(postLike.postId).from(postLike)
                .where(postLike.memberId.eq(me), postLike.postId.in(postIds)).fetch());
    }

    public Set<Long> findBookmarkedPostIds(Long me, Collection<Long> postIds) {
        if (postIds.isEmpty()) return Set.of();
        return new HashSet<>(queryFactory.select(postBookmark.postId).from(postBookmark)
                .where(postBookmark.memberId.eq(me), postBookmark.postId.in(postIds)).fetch());
    }

    /** 삭제되지 않았고, 내 글이거나 공개·비블라인드 글 */
    public static BooleanExpression visibleTo(Long me) {
        return post.deletedAt.isNull().and(post.memberId.eq(me)
                .or(post.blinded.isFalse().and(post.visibility.eq(PostVisibility.PUBLIC))));
    }

    public static BooleanExpression notBlockedWith(Long me, NumberPath<Long> other) {
        return JPAExpressions.selectOne().from(memberBlock)
                .where(memberBlock.blockerId.eq(me).and(memberBlock.blockedId.eq(other))
                        .or(memberBlock.blockerId.eq(other).and(memberBlock.blockedId.eq(me))))
                .notExists();
    }

    private static BooleanExpression before(Long cursor) {
        return cursor != null ? post.id.lt(cursor) : null;
    }
}
