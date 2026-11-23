package com.showme.core.repository.auth;

import com.showme.core.entity.auth.SmsVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SmsVerificationRepository extends JpaRepository<SmsVerification, Long> {

    Optional<SmsVerification> findTopByPhoneNoOrderByIdDesc(String phoneNo);
}
