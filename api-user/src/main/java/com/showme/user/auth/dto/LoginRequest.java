package com.showme.user.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "이메일을 입력해주세요.") String loginId,
        @NotBlank(message = "비밀번호를 입력해주세요.") String password
) {
}
