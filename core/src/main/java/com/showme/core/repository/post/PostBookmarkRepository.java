package com.showme.core.repository.post;

import com.showme.core.entity.post.PostBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostBookmarkRepository extends JpaRepository<PostBookmark, Long> {

    boolean existsByPostIdAndMemberId(Long postId, Long memberId);

    // 파생 deleteBy 는 조회 후 건별 삭제라 동시 요청 시 StaleObjectStateException 이 난다 — 단일 DELETE 문으로 처리하고 영향 행 수를 돌려준다
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PostBookmark b where b.postId = :postId and b.memberId = :memberId")
    int deleteByPostIdAndMemberId(@Param("postId") Long postId, @Param("memberId") Long memberId);
}
