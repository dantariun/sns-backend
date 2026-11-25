package com.showme.core.repository.member;

import com.showme.core.entity.member.MemberBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberBlockRepository extends JpaRepository<MemberBlock, Long> {

    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);

    // 파생 deleteBy 는 조회 후 건별 삭제라 동시 요청 시 StaleObjectStateException 이 난다 — 단일 DELETE 문으로 처리하고 영향 행 수를 돌려준다
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from MemberBlock b where b.blockerId = :blockerId and b.blockedId = :blockedId")
    int deleteByBlockerIdAndBlockedId(@Param("blockerId") Long blockerId, @Param("blockedId") Long blockedId);

    /** 둘 중 누가 차단했든 차단 관계인지 */
    @Query("select count(b) > 0 from MemberBlock b where (b.blockerId = :a and b.blockedId = :b) or (b.blockerId = :b and b.blockedId = :a)")
    boolean existsBetween(@Param("a") Long a, @Param("b") Long b);
}
