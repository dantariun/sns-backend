package com.showme.user.post.service;

import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.Post;
import com.showme.core.repository.member.MemberRepository;
import com.showme.user.common.AuthorResponse;
import com.showme.user.post.dto.PostResponse;
import com.showme.user.post.repository.PostQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 게시물 목록을 응답으로 바꿀 때 작성자·좋아요·북마크 여부를 건별 조회하지 않고 한 번에 가져온다 */
@Component
@RequiredArgsConstructor
public class PostAssembler {

    private final MemberRepository memberRepository;
    private final PostQueryRepository queryRepository;

    public List<PostResponse> toResponses(Long me, List<Post> posts) {
        List<Long> ids = posts.stream().map(Post::getId).toList();
        Map<Long, Member> authors = memberRepository.findAllById(
                        posts.stream().map(Post::getMemberId).distinct().toList())
                .stream().collect(Collectors.toMap(Member::getId, Function.identity()));
        Set<Long> liked = queryRepository.findLikedPostIds(me, ids);
        Set<Long> bookmarked = queryRepository.findBookmarkedPostIds(me, ids);

        return posts.stream()
                .map(p -> PostResponse.of(p, author(authors.get(p.getMemberId()), p.getMemberId()),
                        liked.contains(p.getId()), bookmarked.contains(p.getId()), me))
                .toList();
    }

    public PostResponse toResponse(Long me, Post post) {
        return toResponses(me, List.of(post)).get(0);
    }

    private static AuthorResponse author(Member m, Long id) {
        return m != null ? AuthorResponse.from(m) : AuthorResponse.unknown(id);
    }
}
