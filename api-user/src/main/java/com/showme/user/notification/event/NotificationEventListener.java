package com.showme.user.notification.event;

import com.showme.core.notification.NotificationWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 좋아요·팔로우·댓글이 커밋된 뒤 별도 트랜잭션에서 알림을 만든다.
 * 알림 실패가 원래 요청을 되돌리지 않고, 롤백된 행동에 대한 알림도 생기지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationWriter notificationWriter;

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(NotificationEvent event) {
        try {
            notificationWriter.write(event.receiverId(), event.actorId(), event.type(), event.targetId(), event.postId());
        } catch (RuntimeException e) {
            log.warn("알림 생성 실패 event={}", event, e);
        }
    }
}
