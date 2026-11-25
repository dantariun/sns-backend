package com.showme.core.repository.post;

import com.showme.core.entity.post.PostComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {

    Page<PostComment> findByPostId(Long postId, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update PostComment c set c.likeCount = c.likeCount + :delta where c.id = :id and c.likeCount + :delta >= 0")
    int addLikeCount(@Param("id") Long id, @Param("delta") int delta);
}
