package com.showme.user.support.service;

import com.showme.core.entity.notice.NoticeRead;
import com.showme.core.repository.notice.NoticeReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 별도 트랜잭션 — 중복 기록으로 실패해도 공지 조회 트랜잭션은 영향받지 않는다 */
@Component
@RequiredArgsConstructor
public class NoticeReadMarker {

    private final NoticeReadRepository noticeReadRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void mark(Long memberId, Long noticeId) {
        noticeReadRepository.saveAndFlush(NoticeRead.builder().memberId(memberId).noticeId(noticeId).build());
    }
}
