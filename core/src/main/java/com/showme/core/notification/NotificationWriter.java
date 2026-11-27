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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 알림 저장 + 푸시 발송의 단일 진입점.
 * 자기 자신·차단 관계·탈퇴 회원에게는 만들지 않고, 좋아요·팔로우를 껐다 켜는 반복으로 같은 알림이 쌓이지 않게 막는다.
 * 푸시는 커밋 이후에 보내 롤백된 알림이 발송되지 않게 한다.
 */
@Component
@RequiredArgsConstructor
public class NotificationWriter {

    private static final Set<NotificationType> DEDUPE_TYPES =
            EnumSet.of(NotificationType.FOLLOW, NotificationType.POST_LIKE, NotificationType.COMMENT_LIKE);
    private static final int DEDUPE_HOURS = 24;

    private final NotificationRepository notificationRepository;
    private final NotificationSettingRepository settingRepository;
    private final MemberRepository memberRepository;
    private final MemberBlockRepository blockRepository;
    private final PushDispatcher pushDispatcher;

    @Transactional
    public void write(Long receiverId, Long actorId, NotificationType type, Long targetId, Long postId) {
        if (actorId != null && actorId.equals(receiverId)) return;
        Member receiver = memberRepository.findById(receiverId).orElse(null);
        if (receiver == null || receiver.isWithdrawn()) return;
        if (actorId != null && blockRepository.existsBetween(receiverId, actorId)) return;
        if (actorId != null && DEDUPE_TYPES.contains(type)
                && notificationRepository.existsByReceiverIdAndActorIdAndTypeAndTargetIdAndCreatedAtAfter(
                        receiverId, actorId, type, targetId, LocalDateTime.now().minusHours(DEDUPE_HOURS))) {
            return;
        }

        notificationRepository.save(Notification.builder()
                .receiverId(receiverId).actorId(actorId).type(type).targetId(targetId).postId(postId)
                .build());

        if (receiver.getPushToken() == null || !settingOf(receiverId).allowsPush(type)) return;
        String actorNickname = actorId == null ? null
                : memberRepository.findById(actorId).map(Member::getNickname).orElse(null);
        Map<String, String> data = postId != null
                ? Map.of("type", type.name(), "targetId", String.valueOf(targetId), "postId", String.valueOf(postId))
                : Map.of("type", type.name(), "targetId", String.valueOf(targetId));
        afterCommit(receiverId, new PushMessage(receiver.getPushToken(), "ShowMe",
                NotificationMessages.of(type, actorNickname), data));
    }

    /** 채팅은 알림 목록에 남기지 않고 푸시만 보낸다 */
    @Transactional(readOnly = true)
    public void pushChat(Long receiverId, String senderNickname, String content, Long roomId) {
        Member receiver = memberRepository.findById(receiverId).orElse(null);
        if (receiver == null || receiver.getPushToken() == null || !settingOf(receiverId).isChatPush()) return;
        String body = content.length() > 80 ? content.substring(0, 80) + "…" : content;
        afterCommit(receiverId, new PushMessage(receiver.getPushToken(), senderNickname, body,
                Map.of("type", "CHAT", "roomId", String.valueOf(roomId))));
    }

    private NotificationSetting settingOf(Long memberId) {
        return settingRepository.findById(memberId).orElseGet(() -> NotificationSetting.defaultsFor(memberId));
    }

    private void afterCommit(Long receiverId, PushMessage message) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    pushDispatcher.dispatch(receiverId, message);
                }
            });
        } else {
            pushDispatcher.dispatch(receiverId, message);
        }
    }
}
