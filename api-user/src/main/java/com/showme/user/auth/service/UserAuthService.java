package com.showme.user.auth.service;

import com.showme.core.entity.auth.MemberRefreshToken;
import com.showme.core.entity.member.Member;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.auth.MemberRefreshTokenRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.user.auth.dto.LoginRequest;
import com.showme.user.auth.dto.NicknameCheckResponse;
import com.showme.user.auth.dto.SignupRequest;
import com.showme.user.auth.dto.TokenResponse;
import com.showme.user.jwt.UserJwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserAuthService {

    private final MemberRepository memberRepository;
    private final MemberRefreshTokenRepository refreshTokenRepository;
    private final SmsVerificationService smsVerificationService;
    private final UserJwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public TokenResponse signup(SignupRequest request) {
        if (memberRepository.existsByLoginId(request.loginId())) throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        if (memberRepository.existsByNickname(request.nickname())) throw new BusinessException(ErrorCode.DUPLICATE_NICKNAME);
        if (memberRepository.existsByPhoneNo(request.phoneNo())) throw new BusinessException(ErrorCode.DUPLICATE_PHONE);
        smsVerificationService.consume(request.phoneNo());

        Member member = memberRepository.save(Member.builder()
                .loginId(request.loginId())
                .nickname(request.nickname())
                .passwordHash(passwordEncoder.encode(request.password()))
                .phoneNo(request.phoneNo())
                .build());
        member.updateLastLoginAt();
        return issueTokens(member);
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        // 아이디 존재 여부를 노출하지 않도록 같은 에러로 응답
        Member member = memberRepository.findByLoginId(request.loginId())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PASSWORD));
        if (!passwordEncoder.matches(request.password(), member.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_PASSWORD);
        }
        checkLoginable(member);

        member.updateLastLoginAt();
        return issueTokens(member);
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        MemberRefreshToken saved = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        // Refresh Token Rotation — 사용된 토큰은 즉시 폐기
        refreshTokenRepository.delete(saved);
        if (saved.isExpired()) throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);

        Member member = memberRepository.findById(saved.getMemberId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        checkLoginable(member);
        return issueTokens(member);
    }

    @Transactional
    public void logout(Long memberId) {
        refreshTokenRepository.deleteByMemberId(memberId);
    }

    @Transactional
    public void updatePushToken(Long memberId, String pushToken) {
        memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND))
                .updatePushToken(pushToken);
    }

    @Transactional(readOnly = true)
    public NicknameCheckResponse checkNickname(String nickname) {
        return new NicknameCheckResponse(nickname, !memberRepository.existsByNickname(nickname));
    }

    private void checkLoginable(Member member) {
        if (member.isWithdrawn()) throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
        if (member.isSuspensionExpired()) member.releaseSuspension();
        if (member.isSuspended()) throw new BusinessException(ErrorCode.SUSPENDED_MEMBER);
    }

    private TokenResponse issueTokens(Member member) {
        String accessToken = jwtProvider.generateAccessToken(member.getId());
        String refreshToken = jwtProvider.generateRefreshToken(member.getId());
        refreshTokenRepository.save(MemberRefreshToken.builder()
                .memberId(member.getId())
                .token(refreshToken)
                .expiresAt(jwtProvider.extractExpiration(refreshToken))
                .build());

        return new TokenResponse(member.getId(), accessToken, refreshToken,
                jwtProvider.getAccessTokenExpiry() / 1000, member.isWithdrawalPending());
    }
}
