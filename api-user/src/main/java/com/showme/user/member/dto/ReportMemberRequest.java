package com.showme.user.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportMemberRequest(
        @NotBlank(message = "신고 사유를 입력해주세요.") @Size(max = 500) String reason
) {
}
