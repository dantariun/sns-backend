package com.showme.core.repository.post;

import com.showme.core.entity.post.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {

    Page<Post> findByMemberId(Long memberId, Pageable pageable);

    // 동시 요청에도 카운트가 어긋나지 않도록 DB 에서 증감한다
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Post p set p.likeCount = p.likeCount + :delta where p.id = :id and p.likeCount + :delta >= 0")
    int addLikeCount(@Param("id") Long id, @Param("delta") int delta);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Post p set p.commentCount = p.commentCount + :delta where p.id = :id and p.commentCount + :delta >= 0")
    int addCommentCount(@Param("id") Long id, @Param("delta") int delta);
}
