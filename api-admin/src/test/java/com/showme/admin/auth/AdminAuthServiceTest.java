package com.showme.admin.auth;

import com.showme.admin.auth.dto.AdminLoginRequest;
import com.showme.admin.auth.dto.AdminTokenResponse;
import com.showme.admin.auth.service.AdminAuthService;
import com.showme.admin.jwt.AdminJwtProvider;
import com.showme.core.entity.admin.AdminMember;
import com.showme.core.entity.admin.AdminRefreshToken;
import com.showme.core.entity.admin.AdminRole;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.admin.AdminMemberRepository;
import com.showme.core.repository.admin.AdminRefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.showme.admin.support.Fixtures.assertError;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    @Mock AdminMemberRepository adminMemberRepository;
    @Mock AdminRefreshTokenRepository refreshTokenRepository;
    @Mock AdminJwtProvider jwtProvider;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks AdminAuthService service;

    @Test
    void 로그인하면_역할이_담긴_토큰을_발급한다() {
        AdminMember admin = admin(AdminRole.SUPER, true);
        given(adminMemberRepository.findByLoginId("admin")).willReturn(Optional.of(admin));
        given(passwordEncoder.matches("pw", "hash")).willReturn(true);
        given(jwtProvider.generateAccessToken(1L, "ROLE_SUPER")).willReturn("access");
        given(jwtProvider.generateRefreshToken(1L)).willReturn("refresh");
        given(jwtProvider.extractExpiration("refresh")).willReturn(LocalDateTime.now().plusHours(8));
        given(jwtProvider.getAccessTokenExpiry()).willReturn(3_600_000L);

        AdminTokenResponse res = service.login(new AdminLoginRequest("admin", "pw"));

        assertThat(res.role()).isEqualTo("SUPER");
        assertThat(res.expiresIn()).isEqualTo(3600);
        assertThat(admin.getLastLoginAt()).isNotNull();
        verify(refreshTokenRepository).save(any(AdminRefreshToken.class));
    }

    @Test
    void 비활성_관리자는_로그인할_수_없다() {
        given(adminMemberRepository.findByLoginId("admin")).willReturn(Optional.of(admin(AdminRole.ADMIN, false)));
        given(passwordEncoder.matches("pw", "hash")).willReturn(true);

        assertError(() -> service.login(new AdminLoginRequest("admin", "pw")), ErrorCode.ADMIN_INACTIVE);
    }

    @Test
    void 재발급한_refresh_토큰은_즉시_폐기된다() {
        AdminRefreshToken saved = AdminRefreshToken.builder()
                .adminId(1L).token("old").expiresAt(LocalDateTime.now().minusMinutes(1)).build();
        given(refreshTokenRepository.findByToken("old")).willReturn(Optional.of(saved));

        assertError(() -> service.refresh(new com.showme.admin.auth.dto.AdminRefreshRequest("old")),
                ErrorCode.INVALID_REFRESH_TOKEN);
        verify(refreshTokenRepository).delete(saved);
    }

    private static AdminMember admin(AdminRole role, boolean active) {
        AdminMember a = AdminMember.builder().loginId("admin").passwordHash("hash").name("관리자").role(role).build();
        ReflectionTestUtils.setField(a, "id", 1L);
        ReflectionTestUtils.setField(a, "active", active);
        return a;
    }
}
