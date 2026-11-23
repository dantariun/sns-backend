package com.showme.core.repository.auth;

import com.showme.core.entity.auth.MemberRefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRefreshTokenRepository extends JpaRepository<MemberRefreshToken, Long> {

    Optional<MemberRefreshToken> findByToken(String token);

    void deleteByMemberId(Long memberId);
}
