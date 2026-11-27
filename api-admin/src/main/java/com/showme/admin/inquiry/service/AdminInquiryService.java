package com.showme.admin.inquiry.service;

import com.showme.admin.common.dto.AuthorResponse;
import com.showme.admin.inquiry.dto.AdminInquiryResponse;
import com.showme.core.common.PageResponse;
import com.showme.core.entity.inquiry.Inquiry;
import com.showme.core.entity.inquiry.InquiryStatus;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.notification.NotificationType;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.notification.NotificationWriter;
import com.showme.core.repository.inquiry.InquiryRepository;
import com.showme.core.repository.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminInquiryService {

    private final InquiryRepository inquiryRepository;
    private final MemberRepository memberRepository;
    private final NotificationWriter notificationWriter;

    public PageResponse<AdminInquiryResponse> search(InquiryStatus status, Pageable pageable) {
        Page<Inquiry> page = status != null ? inquiryRepository.findByStatus(status, pageable) : inquiryRepository.findAll(pageable);
        Map<Long, Member> members = memberRepository.findAllById(
                        page.getContent().stream().map(Inquiry::getMemberId).distinct().toList())
                .stream().collect(Collectors.toMap(Member::getId, Function.identity()));
        return PageResponse.of(page.map(i -> AdminInquiryResponse.of(i, author(members.get(i.getMemberId()), i.getMemberId()))));
    }

    public AdminInquiryResponse get(Long id) {
        Inquiry i = find(id);
        return AdminInquiryResponse.of(i, author(memberRepository.findById(i.getMemberId()).orElse(null), i.getMemberId()));
    }

    /** 첫 답변일 때만 사용자에게 알림을 보낸다 (수정은 알림 없음) */
    @Transactional
    public void answer(Long id, String answer, Long adminId) {
        Inquiry inquiry = find(id);
        boolean firstAnswer = !inquiry.isAnswered();
        inquiry.answer(answer, adminId);
        if (firstAnswer) {
            notificationWriter.write(inquiry.getMemberId(), null, NotificationType.INQUIRY_ANSWERED, id, null);
        }
    }

    private Inquiry find(Long id) {
        return inquiryRepository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.INQUIRY_NOT_FOUND));
    }

    private static AuthorResponse author(Member m, Long id) {
        return m != null ? AuthorResponse.from(m) : AuthorResponse.unknown(id);
    }
}
