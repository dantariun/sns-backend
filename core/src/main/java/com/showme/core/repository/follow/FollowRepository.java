package com.showme.core.repository.follow;

import com.showme.core.entity.follow.Follow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FollowRepository extends JpaRepository<Follow, Long> {

    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);

    // 파생 deleteBy 는 조회 후 건별 삭제라 동시 요청 시 StaleObjectStateException 이 난다 — 단일 DELETE 문으로 처리하고 영향 행 수를 돌려준다
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Follow f where f.followerId = :followerId and f.followingId = :followingId")
    int deleteByFollowerIdAndFollowingId(@Param("followerId") Long followerId, @Param("followingId") Long followingId);

    long countByFollowingId(Long followingId);

    long countByFollowerId(Long followerId);
}
