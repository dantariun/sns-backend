package com.showme.user.auth.service;

import com.showme.core.entity.auth.SmsVerification;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.auth.SmsVerificationRepository;
import com.showme.user.auth.sms.SmsSender;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SmsVerificationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final SmsVerificationRepository verificationRepository;
    private final SmsSender smsSender;

    @Value("${sms.code-ttl-seconds}")
    private long codeTtlSeconds;

    @Value("${sms.verified-ttl-seconds}")
    private long verifiedTtlSeconds;

    @Transactional
    public void send(String phoneNo) {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        verificationRepository.save(SmsVerification.builder()
                .phoneNo(phoneNo)
                .code(code)
                .expiresAt(LocalDateTime.now().plusSeconds(codeTtlSeconds))
                .build());
        smsSender.send(phoneNo, "[ShowMe] 인증번호 [" + code + "]를 입력해주세요.");
    }

    // 실패 횟수를 남기려고 noRollbackFor 로 예외가 나도 커밋한다
    @Transactional(noRollbackFor = BusinessException.class)
    public void verify(String phoneNo, String code) {
        SmsVerification v = latest(phoneNo);
        if (v.isVerified()) return;
        if (v.isLocked()) throw new BusinessException(ErrorCode.SMS_OTP_EXCEED_FAIL);
        if (v.isExpired()) throw new BusinessException(ErrorCode.SMS_OTP_EXPIRED);
        if (!v.matches(code)) {
            v.increaseFailCount();
            throw new BusinessException(v.isLocked() ? ErrorCode.SMS_OTP_EXCEED_FAIL : ErrorCode.SMS_OTP_CODE_MISMATCH);
        }
        v.verify();
    }

    /** 가입 시 호출 — 인증 완료 후 허용 시간 안의 미사용 인증만 통과시키고 사용 처리한다 */
    @Transactional
    public void consume(String phoneNo) {
        SmsVerification v = latest(phoneNo);
        boolean usable = v.isVerified() && !v.isConsumed()
                && v.getVerifiedAt().plusSeconds(verifiedTtlSeconds).isAfter(LocalDateTime.now());
        if (!usable) throw new BusinessException(ErrorCode.SMS_OTP_NOT_VERIFIED);
        v.consume();
    }

    private SmsVerification latest(String phoneNo) {
        return verificationRepository.findTopByPhoneNoOrderByIdDesc(phoneNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.SMS_OTP_NOT_REQUESTED));
    }
}
