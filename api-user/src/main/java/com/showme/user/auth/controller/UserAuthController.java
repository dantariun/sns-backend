package com.showme.user.auth.controller;

import com.showme.core.common.ApiResponse;
import com.showme.user.auth.dto.*;
import com.showme.user.auth.service.SmsVerificationService;
import com.showme.user.auth.service.UserAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "인증")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class UserAuthController {

    private final UserAuthService authService;
    private final SmsVerificationService smsVerificationService;

    @Operation(summary = "SMS 인증번호 발송", description = "6자리 인증번호, 3분간 유효")
    @PostMapping("/sms/send")
    public ApiResponse<Void> sendSms(@Valid @RequestBody SmsSendRequest request) {
        smsVerificationService.send(request.phoneNo());
        return ApiResponse.ok();
    }

    @Operation(summary = "SMS 인증번호 확인", description = "5회 틀리면 재발송이 필요. 확인 후 10분 안에 가입해야 한다")
    @PostMapping("/sms/verify")
    public ApiResponse<Void> verifySms(@Valid @RequestBody SmsVerifyRequest request) {
        smsVerificationService.verify(request.phoneNo(), request.code());
        return ApiResponse.ok();
    }

    @Operation(summary = "회원가입", description = "휴대폰 인증 완료가 필요. 가입과 동시에 토큰 발급")
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TokenResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ApiResponse.ok(authService.signup(request));
    }

    @Operation(summary = "로그인")
    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @Operation(summary = "토큰 재발급", description = "사용한 Refresh 토큰은 폐기된다")
    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request.refreshToken()));
    }

    @Operation(summary = "로그아웃", description = "모든 기기의 Refresh 토큰 폐기")
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@AuthenticationPrincipal Long memberId) {
        authService.logout(memberId);
        return ApiResponse.ok();
    }

    @Operation(summary = "FCM 푸시 토큰 등록")
    @PutMapping("/fcm-token")
    public ApiResponse<Void> registerPushToken(@AuthenticationPrincipal Long memberId,
                                               @Valid @RequestBody PushTokenRequest request) {
        authService.updatePushToken(memberId, request.pushToken());
        return ApiResponse.ok();
    }

    @Operation(summary = "닉네임 중복 확인")
    @GetMapping("/check/nickname")
    public ApiResponse<NicknameCheckResponse> checkNickname(@RequestParam @NotBlank String nickname) {
        return ApiResponse.ok(authService.checkNickname(nickname));
    }
}
