package com.showme.core.repository.notice;

import com.showme.core.entity.notice.NoticeRead;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeReadRepository extends JpaRepository<NoticeRead, Long> {

    boolean existsByMemberIdAndNoticeId(Long memberId, Long noticeId);
}
