package com.showme.user.auth;

import com.showme.core.entity.auth.SmsVerification;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.auth.SmsVerificationRepository;
import com.showme.user.auth.service.SmsVerificationService;
import com.showme.user.auth.sms.SmsSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.showme.user.support.Fixtures.assertError;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SmsVerificationServiceTest {

    static final String PHONE = "01011112222";

    @Mock SmsVerificationRepository repository;
    @Mock SmsSender smsSender;
    @InjectMocks SmsVerificationService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "codeTtlSeconds", 180L);
        ReflectionTestUtils.setField(service, "verifiedTtlSeconds", 600L);
    }

    @Test
    void 발송한_6자리_인증번호가_문자_내용에_들어간다() {
        service.send(PHONE);

        ArgumentCaptor<SmsVerification> saved = ArgumentCaptor.forClass(SmsVerification.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getCode()).matches("\\d{6}");
        verify(smsSender).send(eq(PHONE), org.mockito.ArgumentMatchers.contains(saved.getValue().getCode()));
    }

    @Test
    void 다섯_번째로_틀리면_잠기고_이후_정답도_거부한다() {
        SmsVerification v = issued(LocalDateTime.now().plusMinutes(3));
        given(repository.findTopByPhoneNoOrderByIdDesc(PHONE)).willReturn(Optional.of(v));

        for (int i = 0; i < 4; i++) assertError(() -> service.verify(PHONE, "000000"), ErrorCode.SMS_OTP_CODE_MISMATCH);
        assertError(() -> service.verify(PHONE, "000000"), ErrorCode.SMS_OTP_EXCEED_FAIL);
        assertError(() -> service.verify(PHONE, "123456"), ErrorCode.SMS_OTP_EXCEED_FAIL);
        assertThat(v.isVerified()).isFalse();
    }

    @Test
    void 만료된_인증번호는_거부한다() {
        given(repository.findTopByPhoneNoOrderByIdDesc(PHONE)).willReturn(Optional.of(issued(LocalDateTime.now().minusSeconds(1))));
        assertError(() -> service.verify(PHONE, "123456"), ErrorCode.SMS_OTP_EXPIRED);
    }

    @Test
    void 인증하지_않은_번호는_가입에_쓸_수_없다() {
        given(repository.findTopByPhoneNoOrderByIdDesc(PHONE)).willReturn(Optional.of(issued(LocalDateTime.now().plusMinutes(3))));
        assertError(() -> service.consume(PHONE), ErrorCode.SMS_OTP_NOT_VERIFIED);
    }

    @Test
    void 인증은_한_번만_가입에_쓸_수_있다() {
        SmsVerification v = issued(LocalDateTime.now().plusMinutes(3));
        v.verify();
        given(repository.findTopByPhoneNoOrderByIdDesc(PHONE)).willReturn(Optional.of(v));

        service.consume(PHONE);
        assertError(() -> service.consume(PHONE), ErrorCode.SMS_OTP_NOT_VERIFIED);
    }

    @Test
    void 인증_후_허용_시간이_지나면_가입에_쓸_수_없다() {
        SmsVerification v = issued(LocalDateTime.now().plusMinutes(3));
        ReflectionTestUtils.setField(v, "verifiedAt", LocalDateTime.now().minusMinutes(11));
        given(repository.findTopByPhoneNoOrderByIdDesc(PHONE)).willReturn(Optional.of(v));

        assertError(() -> service.consume(PHONE), ErrorCode.SMS_OTP_NOT_VERIFIED);
    }

    private static SmsVerification issued(LocalDateTime expiresAt) {
        return SmsVerification.builder().phoneNo(PHONE).code("123456").expiresAt(expiresAt).build();
    }
}
