package com.showme.core.entity;

import com.showme.core.entity.auth.SmsVerification;
import com.showme.core.entity.chat.ChatParticipant;
import com.showme.core.entity.chat.ChatRoom;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.member.MemberStatus;
import com.showme.core.entity.notification.NotificationSetting;
import com.showme.core.entity.notification.NotificationType;
import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportAction;
import com.showme.core.entity.report.ReportStatus;
import com.showme.core.entity.report.ReportTargetType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** 엔티티에 담긴 도메인 규칙 */
class DomainRuleTest {

    @Nested
    class 회원 {

        Member member = Member.builder().loginId("a@test.com").nickname("a").passwordHash("x").build();

        @Test
        void 기한이_지난_정지는_만료로_본다() {
            member.suspend(LocalDateTime.now().minusMinutes(1));
            assertThat(member.isSuspensionExpired()).isTrue();
        }

        @Test
        void 무기한_정지는_만료되지_않는다() {
            member.suspend(null);
            assertThat(member.isSuspensionExpired()).isFalse();
        }

        @Test
        void 복구하면_정지_기한까지_초기화된다() {
            member.suspend(LocalDateTime.now().plusDays(3));
            member.withdraw();
            member.restore();
            assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
            assertThat(member.getSuspendedUntil()).isNull();
            assertThat(member.getDeletedAt()).isNull();
        }
    }

    @Nested
    class SMS_인증 {

        SmsVerification v = SmsVerification.builder()
                .phoneNo("01011112222").code("123456").expiresAt(LocalDateTime.now().plusMinutes(3)).build();

        @Test
        void 다섯_번_틀리면_잠긴다() {
            for (int i = 0; i < SmsVerification.MAX_FAIL_COUNT - 1; i++) v.increaseFailCount();
            assertThat(v.isLocked()).isFalse();
            v.increaseFailCount();
            assertThat(v.isLocked()).isTrue();
        }
    }

    @Nested
    class 신고 {

        Report report = Report.builder().targetType(ReportTargetType.FEED).targetId(1L).reporterId(2L).reason("r").build();

        @Test
        void 기각하면_DISMISSED_그_외_처리는_PROCESSED() {
            report.process(ReportAction.DISMISS, null, 9L);
            assertThat(report.getStatus()).isEqualTo(ReportStatus.DISMISSED);

            Report other = Report.builder().targetType(ReportTargetType.FEED).targetId(1L).reporterId(2L).reason("r").build();
            other.process(ReportAction.WARNING, "memo", 9L);
            assertThat(other.getStatus()).isEqualTo(ReportStatus.PROCESSED);
            assertThat(other.getProcessedBy()).isEqualTo(9L);
            assertThat(other.isPending()).isFalse();
        }
    }

    @Nested
    class 채팅 {

        @Test
        void 방은_두_회원_순서와_관계없이_같은_쌍으로_저장된다() {
            ChatRoom room = ChatRoom.between(9L, 3L);
            assertThat(room.getMemberAId()).isEqualTo(3L);
            assertThat(room.getMemberBId()).isEqualTo(9L);
            assertThat(room.partnerOf(3L)).isEqualTo(9L);
            assertThat(room.hasMember(5L)).isFalse();
        }

        @Test
        void 읽음_위치는_뒤로_되돌아가지_않는다() {
            ChatParticipant p = ChatParticipant.builder().roomId(1L).memberId(1L).build();
            p.readUpTo(10L);
            p.readUpTo(7L);
            assertThat(p.getLastReadMessageId()).isEqualTo(10L);
        }
    }

    @Nested
    class 알림_설정 {

        @Test
        void 좋아요_설정은_게시물_좋아요와_댓글_좋아요에_함께_적용된다() {
            NotificationSetting s = NotificationSetting.defaultsFor(1L);
            s.update(true, false, true, true, true);
            assertThat(s.allowsPush(NotificationType.POST_LIKE)).isFalse();
            assertThat(s.allowsPush(NotificationType.COMMENT_LIKE)).isFalse();
            assertThat(s.allowsPush(NotificationType.COMMENT)).isTrue();
        }
    }
}
