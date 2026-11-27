package com.showme.user.support.service;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.common.PageResponse;
import com.showme.core.entity.faq.FaqCategory;
import com.showme.core.entity.inquiry.Inquiry;
import com.showme.core.entity.notice.Notice;
import com.showme.core.entity.notice.NoticeRead;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.inquiry.InquiryRepository;
import com.showme.core.repository.notice.NoticeReadRepository;
import com.showme.core.repository.notice.NoticeRepository;
import com.showme.user.support.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.showme.core.entity.faq.QFaq.faq;
import static com.showme.core.entity.notice.QNotice.notice;
import static com.showme.core.entity.notice.QNoticeRead.noticeRead;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupportService {

    private final NoticeRepository noticeRepository;
    private final NoticeReadRepository noticeReadRepository;
    private final InquiryRepository inquiryRepository;
    private final NoticeReadMarker noticeReadMarker;
    private final JPAQueryFactory queryFactory;

    // ── 공지사항 ───────────────────────────────────────────────

    public PageResponse<NoticeSummaryResponse> notices(Long me, Pageable pageable) {
        List<Notice> rows = queryFactory.selectFrom(notice)
                .where(visibleNotice())
                .orderBy(notice.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
        Long total = queryFactory.select(notice.count()).from(notice).where(visibleNotice()).fetchOne();

        Set<Long> readIds = rows.isEmpty() ? Set.of() : new HashSet<>(queryFactory.select(noticeRead.noticeId)
                .from(noticeRead)
                .where(noticeRead.memberId.eq(me), noticeRead.noticeId.in(rows.stream().map(Notice::getId).toList()))
                .fetch());

        List<NoticeSummaryResponse> content = rows.stream()
                .map(n -> new NoticeSummaryResponse(n.getId(), n.getTitle(), readIds.contains(n.getId()), n.getCreatedAt()))
                .toList();
        return PageResponse.of(new PageImpl<>(content, pageable, Optional.ofNullable(total).orElse(0L)));
    }

    /** 상세를 열면 읽음 처리한다 */
    @Transactional
    public NoticeDetailResponse notice(Long me, Long noticeId) {
        Notice n = noticeRepository.findByIdAndDeletedAtIsNull(noticeId)
                .filter(Notice::isPublished)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTICE_NOT_FOUND));
        if (!noticeReadRepository.existsByMemberIdAndNoticeId(me, noticeId)) {
            try {
                noticeReadMarker.mark(me, noticeId);
            } catch (DataIntegrityViolationException ignored) {
                // 같은 공지를 동시에 열어 이미 기록된 경우
            }
        }
        return NoticeDetailResponse.from(n);
    }

    public long unreadNoticeCount(Long me) {
        Long count = queryFactory.select(notice.count()).from(notice)
                .where(visibleNotice(), JPAExpressions.selectOne().from(noticeRead)
                        .where(noticeRead.memberId.eq(me), noticeRead.noticeId.eq(notice.id)).notExists())
                .fetchOne();
        return count != null ? count : 0L;
    }

    // ── FAQ ───────────────────────────────────────────────────

    public List<FaqResponse> faqs(FaqCategory category, String keyword) {
        return queryFactory.selectFrom(faq)
                .where(faq.deletedAt.isNull(),
                        category != null ? faq.category.eq(category) : null,
                        StringUtils.hasText(keyword)
                                ? faq.question.contains(keyword).or(faq.answer.contains(keyword)) : null)
                .orderBy(faq.category.asc(), faq.id.asc())
                .fetch().stream().map(FaqResponse::from).toList();
    }

    // ── 1:1 문의 ──────────────────────────────────────────────

    @Transactional
    public Long createInquiry(Long me, InquiryRequest request) {
        return inquiryRepository.save(Inquiry.builder()
                .memberId(me)
                .category(request.category())
                .title(request.title())
                .content(request.content())
                .build()).getId();
    }

    public PageResponse<InquiryResponse> myInquiries(Long me, Pageable pageable) {
        return PageResponse.of(inquiryRepository.findByMemberId(me, pageable).map(InquiryResponse::from));
    }

    /** 남의 문의는 존재 여부를 숨기기 위해 404 */
    public InquiryResponse inquiry(Long me, Long inquiryId) {
        return inquiryRepository.findById(inquiryId)
                .filter(i -> i.isOwnedBy(me))
                .map(InquiryResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.INQUIRY_NOT_FOUND));
    }

    private static BooleanExpression visibleNotice() {
        return notice.deletedAt.isNull().and(notice.published.isTrue());
    }
}
