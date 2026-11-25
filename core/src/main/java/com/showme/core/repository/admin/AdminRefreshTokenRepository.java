package com.showme.core.repository.admin;

import com.showme.core.entity.admin.AdminRefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AdminRefreshTokenRepository extends JpaRepository<AdminRefreshToken, Long> {

    Optional<AdminRefreshToken> findByToken(String token);

    // 파생 deleteBy 는 조회 후 건별 삭제라 동시 요청 시 StaleObjectStateException 이 난다 — 단일 DELETE 문으로 처리하고 영향 행 수를 돌려준다
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from AdminRefreshToken t where t.adminId = :adminId")
    int deleteByAdminId(@Param("adminId") Long adminId);
}
