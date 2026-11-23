package com.showme.core.entity.auth;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/** 휴대폰 인증번호 1건. 발송 → 확인(verifiedAt) → 가입에 사용(consumedAt) 순으로 진행된다 */
@Entity
@Table(name = "sms_verification")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SmsVerification {

    public static final int MAX_FAIL_COUNT = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String phoneNo;

    @Column(nullable = false, length = 6)
    private String code;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    private LocalDateTime verifiedAt;

    private LocalDateTime consumedAt;

    @Column(nullable = false)
    private int failCount = 0;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public SmsVerification(String phoneNo, String code, LocalDateTime expiresAt) {
        this.phoneNo = phoneNo;
        this.code = code;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired() { return LocalDateTime.now().isAfter(expiresAt); }
    public boolean isVerified() { return verifiedAt != null; }
    public boolean isConsumed() { return consumedAt != null; }
    public boolean isLocked() { return failCount >= MAX_FAIL_COUNT; }

    public boolean matches(String input) { return code.equals(input); }

    public void increaseFailCount() { this.failCount++; }
    public void verify() { this.verifiedAt = LocalDateTime.now(); }
    public void consume() { this.consumedAt = LocalDateTime.now(); }
}
