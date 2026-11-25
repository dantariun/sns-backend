package com.showme.core.repository.post;

import com.showme.core.entity.post.PostHidden;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostHiddenRepository extends JpaRepository<PostHidden, Long> {

    boolean existsByMemberIdAndPostId(Long memberId, Long postId);
}
