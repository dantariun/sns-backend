package com.showme.user.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SmsVerifyRequest(
        @NotBlank(message = "휴대폰 번호를 입력해주세요.") String phoneNo,
        @NotBlank(message = "인증번호를 입력해주세요.")
        @Pattern(regexp = "^[0-9]{6}$", message = "인증번호는 숫자 6자리입니다.") String code
) {
}
