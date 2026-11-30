package com.showme.core.notification;

import com.showme.core.entity.member.Member;
import com.showme.core.entity.notification.Notification;
import com.showme.core.entity.notification.NotificationSetting;
import com.showme.core.entity.notification.NotificationType;
import com.showme.core.notification.push.PushDispatcher;
import com.showme.core.notification.push.PushMessage;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.notification.NotificationRepository;
import com.showme.core.repository.notification.NotificationSettingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationWriterTest {

    static final long RECEIVER = 1L, ACTOR = 2L, POST = 10L;

    @Mock NotificationRepository notificationRepository;
    @Mock NotificationSettingRepository settingRepository;
    @Mock MemberRepository memberRepository;
    @Mock MemberBlockRepository blockRepository;
    @Mock PushDispatcher pushDispatcher;
    @InjectMocks NotificationWriter writer;

    Member receiver;

    @BeforeEach
    void setUp() {
        receiver = member(RECEIVER, "에이미");
        receiver.updatePushToken("receiver-token");
    }

    @Test
    void 자기_자신의_행동에는_알림을_만들지_않는다() {
        writer.write(RECEIVER, RECEIVER, NotificationType.POST_LIKE, POST, POST);

        verifyNoInteractions(notificationRepository, pushDispatcher);
    }

    @Test
    void 탈퇴한_회원에게는_알림을_만들지_않는다() {
        receiver.withdraw();
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(receiver));

        writer.write(RECEIVER, ACTOR, NotificationType.FOLLOW, ACTOR, null);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void 차단_관계면_알림을_만들지_않는다() {
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(receiver));
        given(blockRepository.existsBetween(RECEIVER, ACTOR)).willReturn(true);

        writer.write(RECEIVER, ACTOR, NotificationType.FOLLOW, ACTOR, null);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void 좋아요를_취소했다가_다시_눌러도_같은_알림이_쌓이지_않는다() {
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(receiver));
        given(notificationRepository.existsByReceiverIdAndActorIdAndTypeAndTargetIdAndCreatedAtAfter(
                eq(RECEIVER), eq(ACTOR), eq(NotificationType.POST_LIKE), eq(POST), any())).willReturn(true);

        writer.write(RECEIVER, ACTOR, NotificationType.POST_LIKE, POST, POST);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void 댓글은_중복_검사_없이_매번_알림을_만든다() {
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(receiver));
        given(memberRepository.findById(ACTOR)).willReturn(Optional.of(member(ACTOR, "벤자민")));

        writer.write(RECEIVER, ACTOR, NotificationType.COMMENT, 100L, POST);

        verify(notificationRepository, never())
                .existsByReceiverIdAndActorIdAndTypeAndTargetIdAndCreatedAtAfter(any(), any(), any(), any(), any());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void 알림을_저장하고_트랜잭션이_없으면_즉시_푸시한다() {
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(receiver));
        given(memberRepository.findById(ACTOR)).willReturn(Optional.of(member(ACTOR, "벤자민")));

        writer.write(RECEIVER, ACTOR, NotificationType.POST_LIKE, POST, POST);

        ArgumentCaptor<PushMessage> push = ArgumentCaptor.forClass(PushMessage.class);
        verify(pushDispatcher).dispatch(eq(RECEIVER), push.capture());
        assertThat(push.getValue().token()).isEqualTo("receiver-token");
        assertThat(push.getValue().body()).isEqualTo("벤자민님이 회원님의 게시물을 좋아합니다.");
        assertThat(push.getValue().data()).containsEntry("type", "POST_LIKE").containsEntry("postId", "10");
    }

    @Test
    void 푸시를_끈_유형은_목록에만_남기고_푸시하지_않는다() {
        NotificationSetting setting = NotificationSetting.defaultsFor(RECEIVER);
        setting.update(true, false, true, true, true);
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(receiver));
        given(settingRepository.findById(RECEIVER)).willReturn(Optional.of(setting));

        writer.write(RECEIVER, ACTOR, NotificationType.POST_LIKE, POST, POST);

        verify(notificationRepository).save(any(Notification.class));
        verifyNoInteractions(pushDispatcher);
    }

    @Test
    void 푸시_토큰이_없으면_목록에만_남긴다() {
        Member noToken = member(RECEIVER, "에이미");
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(noToken));

        writer.write(RECEIVER, ACTOR, NotificationType.FOLLOW, ACTOR, null);

        verify(notificationRepository).save(any(Notification.class));
        verifyNoInteractions(pushDispatcher);
    }

    @Test
    void 시스템_알림은_발신자_없이_만든다() {
        given(memberRepository.findById(RECEIVER)).willReturn(Optional.of(receiver));

        writer.write(RECEIVER, null, NotificationType.INQUIRY_ANSWERED, 5L, null);

        verifyNoInteractions(blockRepository);
        ArgumentCaptor<PushMessage> push = ArgumentCaptor.forClass(PushMessage.class);
        verify(pushDispatcher).dispatch(eq(RECEIVER), push.capture());
        assertThat(push.getValue().body()).isEqualTo("문의하신 내용에 답변이 등록되었습니다.");
    }

    private static Member member(long id, String nickname) {
        Member m = Member.builder().loginId(id + "@test.com").nickname(nickname).passwordHash("x").build();
        ReflectionTestUtils.setField(m, "id", id);
        return m;
    }
}
