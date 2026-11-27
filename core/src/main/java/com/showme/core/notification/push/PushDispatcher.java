package com.showme.core.notification.push;

import com.showme.core.repository.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 푸시는 응답 지연을 막기 위해 별도 스레드에서 보낸다 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PushDispatcher {

    private final PushSender pushSender;
    private final MemberRepository memberRepository;

    @Async("pushExecutor")
    @Transactional
    public void dispatch(Long receiverId, PushMessage message) {
        try {
            if (pushSender.send(message) == PushResult.INVALID_TOKEN) {
                memberRepository.clearPushToken(receiverId, message.token());
            }
        } catch (RuntimeException e) {
            log.warn("푸시 발송 중 오류 receiverId={}", receiverId, e);
        }
    }
}
