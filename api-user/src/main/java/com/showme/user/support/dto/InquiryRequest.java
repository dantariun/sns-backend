package com.showme.user.support.dto;

import com.showme.core.entity.inquiry.InquiryCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InquiryRequest(
        @NotNull(message = "문의 유형을 선택해주세요.") InquiryCategory category,
        @NotBlank(message = "제목을 입력해주세요.") @Size(max = 100, message = "제목은 100자 이하여야 합니다.") String title,
        @NotBlank(message = "내용을 입력해주세요.") @Size(max = 2000, message = "내용은 2,000자 이하여야 합니다.") String content
) {
}
