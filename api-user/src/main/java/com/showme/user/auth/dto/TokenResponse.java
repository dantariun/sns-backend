package com.showme.user.auth.dto;

/** withdrawalPending 이 true 면 탈퇴 유예 중인 계정 — 앱에서 탈퇴 취소를 안내한다 */
public record TokenResponse(
        Long memberId,
        String accessToken,
        String refreshToken,
        long expiresIn,
        boolean withdrawalPending
) {
}
