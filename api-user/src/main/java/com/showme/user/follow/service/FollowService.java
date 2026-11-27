package com.showme.user.follow.service;

import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberPath;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.common.PageResponse;
import com.showme.core.entity.follow.Follow;
import com.showme.core.entity.follow.QFollow;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.member.MemberStatus;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.follow.FollowRepository;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.user.follow.dto.FollowMemberResponse;
import com.showme.user.member.service.UserMemberService;
import com.showme.core.entity.notification.NotificationType;
import com.showme.user.notification.event.NotificationEvent;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static com.showme.core.entity.follow.QFollow.follow;
import static com.showme.core.entity.member.QMember.member;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FollowService {

    private static final QFollow myFollow = new QFollow("myFollow");

    private final FollowRepository followRepository;
    private final MemberBlockRepository blockRepository;
    private final UserMemberService memberService;
    private final JPAQueryFactory queryFactory;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void follow(Long me, Long targetId) {
        if (me.equals(targetId)) throw new BusinessException(ErrorCode.CANNOT_FOLLOW_SELF);
        Member target = memberService.findVisibleMember(me, targetId);
        if (target.isSuspended()) throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        if (blockRepository.existsByBlockerIdAndBlockedId(me, targetId)) {
            throw new BusinessException(ErrorCode.BLOCKED_RELATION);
        }
        if (followRepository.existsByFollowerIdAndFollowingId(me, targetId)) {
            throw new BusinessException(ErrorCode.ALREADY_FOLLOWING);
        }
        try {
            followRepository.saveAndFlush(Follow.builder().followerId(me).followingId(targetId).build());
        } catch (DataIntegrityViolationException e) {
            // 동시에 두 번 누른 경우 유니크 제약이 막아준다
            throw new BusinessException(ErrorCode.ALREADY_FOLLOWING);
        }
        eventPublisher.publishEvent(new NotificationEvent(targetId, me, NotificationType.FOLLOW, me, null));
    }

    @Transactional
    public void unfollow(Long me, Long targetId) {
        if (followRepository.deleteByFollowerIdAndFollowingId(me, targetId) == 0) {
            throw new BusinessException(ErrorCode.NOT_FOLLOWING);
        }
    }

    /** targetId 를 팔로우하는 회원들 */
    public PageResponse<FollowMemberResponse> getFollowers(Long me, Long targetId, Pageable pageable) {
        memberService.findVisibleMember(me, targetId);
        return list(follow.followerId, follow.followingId.eq(targetId), me, pageable);
    }

    /** targetId 가 팔로우하는 회원들 */
    public PageResponse<FollowMemberResponse> getFollowings(Long me, Long targetId, Pageable pageable) {
        memberService.findVisibleMember(me, targetId);
        return list(follow.followingId, follow.followerId.eq(targetId), me, pageable);
    }

    // 탈퇴 회원은 목록에서 제외한다
    private PageResponse<FollowMemberResponse> list(NumberPath<Long> joinColumn, BooleanExpression filter,
                                                    Long me, Pageable pageable) {
        BooleanExpression iFollow = JPAExpressions.selectOne().from(myFollow)
                .where(myFollow.followerId.eq(me), myFollow.followingId.eq(member.id))
                .exists();

        List<FollowMemberResponse> content = queryFactory
                .select(Projections.constructor(FollowMemberResponse.class,
                        member.id, member.nickname, member.profileImageUrl, iFollow, follow.createdAt))
                .from(follow)
                .join(member).on(member.id.eq(joinColumn))
                .where(filter, member.status.ne(MemberStatus.WITHDRAWN))
                .orderBy(follow.createdAt.desc(), follow.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory.select(follow.count())
                .from(follow)
                .join(member).on(member.id.eq(joinColumn))
                .where(filter, member.status.ne(MemberStatus.WITHDRAWN))
                .fetchOne();
        return PageResponse.of(new PageImpl<>(content, pageable, Optional.ofNullable(total).orElse(0L)));
    }
}
