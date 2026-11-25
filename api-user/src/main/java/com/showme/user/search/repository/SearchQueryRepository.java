package com.showme.user.search.repository;

import com.querydsl.core.Tuple;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.core.types.dsl.StringPath;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.entity.member.MemberStatus;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostVisibility;
import com.showme.core.entity.search.QSearchLog;
import com.showme.user.search.dto.SearchHistoryResponse;
import com.showme.user.search.dto.TagResult;
import com.showme.user.search.dto.UserResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

import static com.showme.core.entity.member.QMember.member;
import static com.showme.core.entity.post.QPost.post;
import static com.showme.core.entity.search.QSearchLog.searchLog;
import static com.showme.user.post.repository.PostQueryRepository.notBlockedWith;

@Repository
@RequiredArgsConstructor
public class SearchQueryRepository {

    private static final StringPath tag = Expressions.stringPath("tag");
    private static final QSearchLog newer = new QSearchLog("newer");

    private final JPAQueryFactory queryFactory;

    public List<UserResult> findUsers(Long me, String keyword, boolean prefixOnly, long offset, int limit) {
        BooleanExpression match = prefixOnly ? member.nickname.startsWith(keyword) : member.nickname.contains(keyword);
        return queryFactory
                .select(Projections.constructor(UserResult.class,
                        member.id, member.nickname, member.profileImageUrl, member.bio))
                .from(member)
                .where(match, member.status.eq(MemberStatus.ACTIVE), member.id.ne(me), notBlockedWith(me, member.id))
                // 정확히 일치하는 닉네임을 먼저 보여준다 (Hibernate 6 은 ORDER BY 에 비교식을 받지 않아 CASE 로 표현)
                .orderBy(new CaseBuilder().when(member.nickname.eq(keyword)).then(0).otherwise(1).asc(),
                        member.nickname.length().asc(), member.id.asc())
                .offset(offset)
                .limit(limit)
                .fetch();
    }

    /** exactTag 가 있으면 그 태그가 달린 글만, 없으면 본문 또는 태그에 keyword 가 포함된 글 */
    public List<Post> findPosts(Long me, String keyword, String exactTag, long offset, int limit) {
        BooleanExpression match = exactTag != null
                ? post.tags.any().eq(exactTag)
                : post.content.contains(keyword).or(post.tags.any().contains(keyword));
        return queryFactory.selectFrom(post)
                .join(member).on(member.id.eq(post.memberId))
                .where(match, publicPost(), member.status.ne(MemberStatus.WITHDRAWN), notBlockedWith(me, post.memberId))
                .orderBy(post.id.desc())
                .offset(offset)
                .limit(limit)
                .fetch();
    }

    /** 공개 게시물에 달린 태그만 집계해 게시물 수가 많은 순으로 */
    public List<TagResult> findTags(String keyword, boolean prefixOnly, long offset, int limit) {
        NumberExpression<Long> postCount = post.countDistinct();
        return queryFactory
                .select(Projections.constructor(TagResult.class, tag, postCount))
                .from(post)
                .join(post.tags, tag)
                .where(prefixOnly ? tag.startsWith(keyword) : tag.contains(keyword), publicPost())
                .groupBy(tag)
                .orderBy(postCount.desc(), tag.asc())
                .offset(offset)
                .limit(limit)
                .fetch();
    }

    /** 최근 N일간 검색한 사람 수 기준 — 한 사람이 반복 검색해 순위를 올릴 수 없다 */
    public List<Tuple> findPopularKeywords(LocalDateTime since, int limit) {
        NumberExpression<Long> searchers = searchLog.memberId.countDistinct();
        return queryFactory.select(searchLog.keyword, searchers)
                .from(searchLog)
                .where(searchLog.createdAt.goe(since))
                .groupBy(searchLog.keyword)
                .orderBy(searchers.desc(), searchLog.keyword.asc())
                .limit(limit)
                .fetch();
    }

    /** 같은 검색어는 가장 최근 기록 하나만 */
    public List<SearchHistoryResponse> findHistory(Long me, int limit) {
        return queryFactory
                .select(Projections.constructor(SearchHistoryResponse.class,
                        searchLog.id, searchLog.keyword, searchLog.createdAt))
                .from(searchLog)
                .where(searchLog.memberId.eq(me), searchLog.hiddenAt.isNull(),
                        JPAExpressions.selectOne().from(newer)
                                .where(newer.memberId.eq(me), newer.keyword.eq(searchLog.keyword),
                                        newer.hiddenAt.isNull(), newer.id.gt(searchLog.id))
                                .notExists())
                .orderBy(searchLog.id.desc())
                .limit(limit)
                .fetch();
    }

    public long hideKeyword(Long me, String keyword) {
        return queryFactory.update(searchLog)
                .set(searchLog.hiddenAt, LocalDateTime.now())
                .where(searchLog.memberId.eq(me), searchLog.keyword.eq(keyword), searchLog.hiddenAt.isNull())
                .execute();
    }

    public long hideAll(Long me) {
        return queryFactory.update(searchLog)
                .set(searchLog.hiddenAt, LocalDateTime.now())
                .where(searchLog.memberId.eq(me), searchLog.hiddenAt.isNull())
                .execute();
    }

    private static BooleanExpression publicPost() {
        return post.deletedAt.isNull().and(post.blinded.isFalse()).and(post.visibility.eq(PostVisibility.PUBLIC));
    }
}
