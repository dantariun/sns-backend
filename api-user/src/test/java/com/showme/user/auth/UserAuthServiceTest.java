package com.showme.user.auth;

import com.showme.core.entity.auth.MemberRefreshToken;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.member.MemberStatus;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.auth.MemberRefreshTokenRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.user.auth.dto.LoginRequest;
import com.showme.user.auth.dto.SignupRequest;
import com.showme.user.auth.dto.TokenResponse;
import com.showme.user.auth.service.SmsVerificationService;
import com.showme.user.auth.service.UserAuthService;
import com.showme.user.jwt.UserJwtProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.showme.user.support.Fixtures.assertError;
import static com.showme.user.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserAuthServiceTest {

    @Mock MemberRepository memberRepository;
    @Mock MemberRefreshTokenRepository refreshTokenRepository;
    @Mock SmsVerificationService smsVerificationService;
    @Mock UserJwtProvider jwtProvider;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserAuthService authService;

    final LoginRequest login = new LoginRequest("1@test.com", "Passw0rd!");

    @Test
    void 없는_아이디와_틀린_비밀번호는_같은_에러로_응답한다() {
        given(memberRepository.findByLoginId("1@test.com")).willReturn(Optional.empty());
        assertError(() -> authService.login(login), ErrorCode.INVALID_PASSWORD);

        given(memberRepository.findByLoginId("1@test.com")).willReturn(Optional.of(member(1)));
        given(passwordEncoder.matches(any(), any())).willReturn(false);
        assertError(() -> authService.login(login), ErrorCode.INVALID_PASSWORD);
    }

    @Test
    void 탈퇴_회원은_로그인할_수_없다() {
        Member m = member(1);
        m.withdraw();
        given(memberRepository.findByLoginId(any())).willReturn(Optional.of(m));
        given(passwordEncoder.matches(any(), any())).willReturn(true);

        assertError(() -> authService.login(login), ErrorCode.WITHDRAWN_MEMBER);
    }

    @Test
    void 무기한_정지_회원은_로그인할_수_없다() {
        Member m = member(1);
        m.suspend(null);
        given(memberRepository.findByLoginId(any())).willReturn(Optional.of(m));
        given(passwordEncoder.matches(any(), any())).willReturn(true);

        assertError(() -> authService.login(login), ErrorCode.SUSPENDED_MEMBER);
    }

    @Test
    void 기한이_지난_정지는_로그인할_때_풀린다() {
        Member m = member(1);
        m.suspend(LocalDateTime.now().minusHours(1));
        given(memberRepository.findByLoginId(any())).willReturn(Optional.of(m));
        given(passwordEncoder.matches(any(), any())).willReturn(true);
        givenTokens();

        TokenResponse res = authService.login(login);

        assertThat(m.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(res.accessToken()).isEqualTo("access");
        verify(refreshTokenRepository).save(any(MemberRefreshToken.class));
    }

    @Test
    void 저장되지_않은_refresh_토큰은_거부한다() {
        given(refreshTokenRepository.findByToken("unknown")).willReturn(Optional.empty());
        assertError(() -> authService.refresh("unknown"), ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    void 만료된_refresh_토큰은_폐기하고_거부한다() {
        MemberRefreshToken expired = MemberRefreshToken.builder()
                .memberId(1L).token("old").expiresAt(LocalDateTime.now().minusMinutes(1)).build();
        given(refreshTokenRepository.findByToken("old")).willReturn(Optional.of(expired));

        assertError(() -> authService.refresh("old"), ErrorCode.INVALID_REFRESH_TOKEN);
        verify(refreshTokenRepository).delete(expired);
    }

    @Test
    void 재발급하면_사용한_refresh_토큰은_폐기된다() {
        MemberRefreshToken saved = MemberRefreshToken.builder()
                .memberId(1L).token("old").expiresAt(LocalDateTime.now().plusDays(1)).build();
        given(refreshTokenRepository.findByToken("old")).willReturn(Optional.of(saved));
        given(memberRepository.findById(1L)).willReturn(Optional.of(member(1)));
        givenTokens();

        authService.refresh("old");

        verify(refreshTokenRepository).delete(saved);
        verify(refreshTokenRepository).save(any(MemberRefreshToken.class));
    }

    @Test
    void 이미_가입된_휴대폰_번호로는_가입할_수_없고_인증도_소모하지_않는다() {
        given(memberRepository.existsByPhoneNo("01011112222")).willReturn(true);

        assertError(() -> authService.signup(new SignupRequest("n@test.com", "Passw0rd!", "새회원", "01011112222")),
                ErrorCode.DUPLICATE_PHONE);
        verifyNoInteractions(smsVerificationService);
    }

    private void givenTokens() {
        given(jwtProvider.generateAccessToken(1L)).willReturn("access");
        given(jwtProvider.generateRefreshToken(1L)).willReturn("refresh");
        given(jwtProvider.extractExpiration("refresh")).willReturn(LocalDateTime.now().plusDays(14));
    }
}
