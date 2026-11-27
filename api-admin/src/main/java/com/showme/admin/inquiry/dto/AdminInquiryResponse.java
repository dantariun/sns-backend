package com.showme.admin.inquiry.dto;

import com.showme.admin.common.dto.AuthorResponse;
import com.showme.core.entity.inquiry.Inquiry;
import com.showme.core.entity.inquiry.InquiryCategory;
import com.showme.core.entity.inquiry.InquiryStatus;

import java.time.LocalDateTime;

public record AdminInquiryResponse(
        Long id,
        AuthorResponse member,
        InquiryCategory category,
        String title,
        String content,
        InquiryStatus status,
        String answer,
        Long answeredBy,
        LocalDateTime answeredAt,
        LocalDateTime createdAt
) {
    public static AdminInquiryResponse of(Inquiry i, AuthorResponse member) {
        return new AdminInquiryResponse(i.getId(), member, i.getCategory(), i.getTitle(), i.getContent(),
                i.getStatus(), i.getAnswer(), i.getAnsweredBy(), i.getAnsweredAt(), i.getCreatedAt());
    }
}
