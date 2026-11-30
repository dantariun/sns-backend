package com.showme.admin.member;

import com.showme.admin.member.dto.SuspendRequest;
import com.showme.admin.member.repository.AdminMemberQueryRepository;
import com.showme.admin.member.service.AdminMemberService;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.member.MemberSanction;
import com.showme.core.entity.member.MemberStatus;
import com.showme.core.entity.member.SanctionType;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.member.MemberSanctionRepository;
import com.showme.core.repository.post.PostRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.showme.admin.support.Fixtures.assertError;
import static com.showme.admin.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminMemberServiceTest {

    static final long MEMBER = 5L, ADMIN = 1L;

    @Mock MemberRepository memberRepository;
    @Mock MemberSanctionRepository sanctionRepository;
    @Mock PostRepository postRepository;
    @Mock AdminMemberQueryRepository queryRepository;
    @InjectMocks AdminMemberService service;

    @Test
    void 기간을_정해_정지하면_기한과_제재_이력이_남는다() {
        Member m = member(MEMBER);
        given(memberRepository.findById(MEMBER)).willReturn(Optional.of(m));

        service.suspend(MEMBER, new SuspendRequest("스팸", 7), ADMIN);

        assertThat(m.getStatus()).isEqualTo(MemberStatus.SUSPENDED);
        assertThat(m.getSuspendedUntil()).isCloseTo(LocalDateTime.now().plusDays(7), within(5, java.time.temporal.ChronoUnit.SECONDS));
        ArgumentCaptor<MemberSanction> sanction = ArgumentCaptor.forClass(MemberSanction.class);
        verify(sanctionRepository).save(sanction.capture());
        assertThat(sanction.getValue().getType()).isEqualTo(SanctionType.SUSPEND);
        assertThat(sanction.getValue().getAdminId()).isEqualTo(ADMIN);
    }

    @Test
    void 기간을_생략하면_무기한_정지다() {
        Member m = member(MEMBER);
        given(memberRepository.findById(MEMBER)).willReturn(Optional.of(m));

        service.suspend(MEMBER, new SuspendRequest("스팸", null), ADMIN);

        assertThat(m.isSuspended()).isTrue();
        assertThat(m.getSuspendedUntil()).isNull();
    }

    @Test
    void 잘못된_상태_전이는_거부하고_이력도_남기지_않는다() {
        Member withdrawn = member(MEMBER);
        withdrawn.withdraw();
        given(memberRepository.findById(MEMBER)).willReturn(Optional.of(withdrawn));
        assertError(() -> service.suspend(MEMBER, new SuspendRequest("x", null), ADMIN), ErrorCode.MEMBER_ALREADY_WITHDRAWN);
        assertError(() -> service.releaseSuspension(MEMBER, null, ADMIN), ErrorCode.MEMBER_NOT_SUSPENDED);

        Member active = member(MEMBER);
        given(memberRepository.findById(MEMBER)).willReturn(Optional.of(active));
        assertError(() -> service.restore(MEMBER, null, ADMIN), ErrorCode.MEMBER_NOT_WITHDRAWN);

        verify(sanctionRepository, never()).save(any());
    }

    @Test
    void 강제_탈퇴_후_복구하면_정상_회원으로_돌아온다() {
        Member m = member(MEMBER);
        given(memberRepository.findById(MEMBER)).willReturn(Optional.of(m));

        service.forceWithdraw(MEMBER, "약관 위반", ADMIN);
        assertThat(m.getStatus()).isEqualTo(MemberStatus.WITHDRAWN);
        service.restore(MEMBER, null, ADMIN);
        assertThat(m.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(m.getDeletedAt()).isNull();
    }
}
