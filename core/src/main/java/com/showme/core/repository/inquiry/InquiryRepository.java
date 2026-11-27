package com.showme.core.repository.inquiry;

import com.showme.core.entity.inquiry.Inquiry;
import com.showme.core.entity.inquiry.InquiryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {

    Page<Inquiry> findByMemberId(Long memberId, Pageable pageable);

    Page<Inquiry> findByStatus(InquiryStatus status, Pageable pageable);
}
