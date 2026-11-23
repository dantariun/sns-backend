package com.showme.user.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "이메일을 입력해주세요.") @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 100) String loginId,
        @NotBlank(message = "비밀번호를 입력해주세요.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,30}$",
                message = "비밀번호는 영문·숫자·특수문자를 포함해 8~30자여야 합니다.") String password,
        @NotBlank(message = "닉네임을 입력해주세요.")
        @Pattern(regexp = "^[가-힣A-Za-z0-9_]{2,20}$", message = "닉네임은 한글·영문·숫자·_ 2~20자여야 합니다.")
        String nickname,
        @NotBlank(message = "휴대폰 번호를 입력해주세요.") String phoneNo
) {
}
