package com.showme.admin.inquiry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnswerRequest(
        @NotBlank(message = "답변을 입력해주세요.") @Size(max = 2000, message = "답변은 2,000자 이하여야 합니다.") String answer
) {
}
