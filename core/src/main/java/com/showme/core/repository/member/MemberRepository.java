package com.showme.core.repository.member;

import com.showme.core.entity.member.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByLoginId(String loginId);

    Optional<Member> findByNickname(String nickname);

    boolean existsByLoginId(String loginId);

    boolean existsByNickname(String nickname);

    boolean existsByPhoneNo(String phoneNo);

    /** 그 사이 앱이 새 토큰을 등록했을 수 있어 같은 토큰일 때만 지운다 */
    @Modifying(clearAutomatically = true)
    @Query("update Member m set m.pushToken = null where m.id = :memberId and m.pushToken = :token")
    int clearPushToken(@Param("memberId") Long memberId, @Param("token") String token);
}
