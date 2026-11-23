package com.showme.user.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PushTokenRequest(@NotBlank(message = "푸시 토큰이 필요합니다.") @Size(max = 255) String pushToken) {
}
