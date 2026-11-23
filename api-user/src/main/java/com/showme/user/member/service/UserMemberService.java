package com.showme.user.member.service;

import com.showme.core.common.PageResponse;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.member.MemberBlock;
import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportStatus;
import com.showme.core.entity.report.ReportTargetType;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.auth.MemberRefreshTokenRepository;
import com.showme.core.repository.follow.FollowRepository;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.report.ReportRepository;
import com.showme.user.member.dto.*;
import com.showme.user.member.repository.UserMemberQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserMemberService {

    private final MemberRepository memberRepository;
    private final FollowRepository followRepository;
    private final MemberBlockRepository blockRepository;
    private final MemberRefreshTokenRepository refreshTokenRepository;
    private final ReportRepository reportRepository;
    private final UserMemberQueryRepository queryRepository;
    private final PasswordEncoder passwordEncoder;

    public MyProfileResponse getMyProfile(Long me) {
        Member m = findMember(me);
        return MyProfileResponse.of(m, followRepository.countByFollowingId(me),
                followRepository.countByFollowerId(me), queryRepository.countVisiblePosts(me));
    }

    /** 탈퇴했거나 나를 차단한 회원은 존재하지 않는 것으로 응답한다 */
    public MemberProfileResponse getProfile(Long me, Long targetId) {
        Member target = findVisibleMember(me, targetId);
        return MemberProfileResponse.of(target,
                followRepository.countByFollowingId(targetId),
                followRepository.countByFollowerId(targetId),
                queryRepository.countVisiblePosts(targetId),
                followRepository.existsByFollowerIdAndFollowingId(me, targetId),
                blockRepository.existsByBlockerIdAndBlockedId(me, targetId));
    }

    @Transactional
    public void updateProfile(Long me, UpdateProfileRequest request) {
        Member m = findMember(me);
        if (request.nickname() != null && !request.nickname().equals(m.getNickname())
                && memberRepository.existsByNickname(request.nickname())) {
            throw new BusinessException(ErrorCode.DUPLICATE_NICKNAME);
        }
        m.updateProfile(request.nickname(), request.bio(), request.profileImageUrl());
    }

    @Transactional
    public void changePassword(Long me, ChangePasswordRequest request) {
        Member m = findMember(me);
        if (!passwordEncoder.matches(request.currentPassword(), m.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_PASSWORD);
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BusinessException(ErrorCode.SAME_PASSWORD);
        }
        m.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
        // 비밀번호가 바뀌면 다른 기기의 세션은 끊는다
        refreshTokenRepository.deleteByMemberId(me);
    }

    /** 30일 유예 탈퇴 신청. 유예 중에는 로그인해 취소할 수 있다 */
    @Transactional
    public void requestWithdrawal(Long me) {
        Member m = findMember(me);
        if (m.isWithdrawalPending()) return;
        m.requestWithdrawal();
        refreshTokenRepository.deleteByMemberId(me);
    }

    @Transactional
    public void cancelWithdrawal(Long me) {
        Member m = findMember(me);
        if (!m.isWithdrawalPending()) throw new BusinessException(ErrorCode.WITHDRAWAL_NOT_REQUESTED);
        m.cancelWithdrawal();
    }

    public PageResponse<PostSummaryResponse> getLikedPosts(Long me, Pageable pageable) {
        return PageResponse.of(queryRepository.findLikedPosts(me, pageable));
    }

    public PageResponse<PostSummaryResponse> getBookmarkedPosts(Long me, Pageable pageable) {
        return PageResponse.of(queryRepository.findBookmarkedPosts(me, pageable));
    }

    /** 차단하면 양방향 팔로우를 함께 끊는다 */
    @Transactional
    public void block(Long me, Long targetId) {
        if (me.equals(targetId)) throw new BusinessException(ErrorCode.CANNOT_BLOCK_SELF);
        findMember(targetId);
        if (blockRepository.existsByBlockerIdAndBlockedId(me, targetId)) {
            throw new BusinessException(ErrorCode.ALREADY_BLOCKED);
        }
        blockRepository.save(MemberBlock.builder().blockerId(me).blockedId(targetId).build());
        followRepository.deleteByFollowerIdAndFollowingId(me, targetId);
        followRepository.deleteByFollowerIdAndFollowingId(targetId, me);
    }

    @Transactional
    public void unblock(Long me, Long targetId) {
        if (blockRepository.deleteByBlockerIdAndBlockedId(me, targetId) == 0) {
            throw new BusinessException(ErrorCode.NOT_BLOCKED);
        }
    }

    @Transactional
    public void report(Long me, Long targetId, String reason) {
        if (me.equals(targetId)) throw new BusinessException(ErrorCode.CANNOT_REPORT_SELF);
        findMember(targetId);
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
                me, ReportTargetType.MEMBER, targetId, ReportStatus.PENDING)) {
            throw new BusinessException(ErrorCode.ALREADY_REPORTED);
        }
        reportRepository.save(Report.builder()
                .targetType(ReportTargetType.MEMBER)
                .targetId(targetId)
                .reporterId(me)
                .reason(reason)
                .build());
    }

    public Member findVisibleMember(Long me, Long targetId) {
        Member target = findMember(targetId);
        if (target.isWithdrawn() || blockRepository.existsByBlockerIdAndBlockedId(targetId, me)) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return target;
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }
}
