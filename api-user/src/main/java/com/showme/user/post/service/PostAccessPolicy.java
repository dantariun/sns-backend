package com.showme.user.post.service;

import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostVisibility;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.post.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 게시물 노출 규칙의 단일 출처.
 * 삭제된 글은 아무도 못 보고, 남의 글은 공개·비블라인드이면서 작성자가 탈퇴하지 않았고 차단 관계가 아닐 때만 보인다.
 * 볼 수 없는 글은 존재 여부를 숨기기 위해 모두 404 로 응답한다.
 */
@Component
@RequiredArgsConstructor
public class PostAccessPolicy {

    private final PostRepository postRepository;
    private final MemberRepository memberRepository;
    private final MemberBlockRepository blockRepository;

    public Post getViewable(Long me, Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        if (!canView(me, post)) throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        return post;
    }

    public Post getOwn(Long me, Long postId) {
        Post post = postRepository.findById(postId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        if (!post.isOwnedBy(me)) throw new BusinessException(ErrorCode.POST_ACCESS_DENIED);
        return post;
    }

    private boolean canView(Long me, Post post) {
        if (post.isDeleted()) return false;
        if (post.isOwnedBy(me)) return true;
        if (post.isBlinded() || post.getVisibility() != PostVisibility.PUBLIC) return false;
        boolean authorGone = memberRepository.findById(post.getMemberId()).map(Member::isWithdrawn).orElse(true);
        return !authorGone && !blockRepository.existsBetween(me, post.getMemberId());
    }
}
