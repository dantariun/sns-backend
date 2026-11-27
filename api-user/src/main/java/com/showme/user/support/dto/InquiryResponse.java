package com.showme.user.support.dto;

import com.showme.core.entity.inquiry.Inquiry;
import com.showme.core.entity.inquiry.InquiryCategory;
import com.showme.core.entity.inquiry.InquiryStatus;

import java.time.LocalDateTime;

public record InquiryResponse(
        Long id,
        InquiryCategory category,
        String title,
        String content,
        InquiryStatus status,
        String answer,
        LocalDateTime answeredAt,
        LocalDateTime createdAt
) {
    public static InquiryResponse from(Inquiry i) {
        return new InquiryResponse(i.getId(), i.getCategory(), i.getTitle(), i.getContent(), i.getStatus(),
                i.getAnswer(), i.getAnsweredAt(), i.getCreatedAt());
    }
}
