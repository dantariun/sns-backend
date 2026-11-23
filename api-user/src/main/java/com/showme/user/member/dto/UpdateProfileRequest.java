package com.showme.user.member.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 보낸 항목만 변경 (null 은 유지) */
public record UpdateProfileRequest(
        @Pattern(regexp = "^[가-힣A-Za-z0-9_]{2,20}$", message = "닉네임은 한글·영문·숫자·_ 2~20자여야 합니다.")
        String nickname,
        @Size(max = 100, message = "소개는 100자 이하여야 합니다.") String bio,
        @Size(max = 200) String profileImageUrl
) {
}
