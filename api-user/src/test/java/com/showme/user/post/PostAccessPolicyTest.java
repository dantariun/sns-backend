package com.showme.user.post;

import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostVisibility;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.post.PostRepository;
import com.showme.user.post.service.PostAccessPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.showme.user.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class PostAccessPolicyTest {

    static final long ME = 1L, AUTHOR = 2L, POST = 10L;

    @Mock PostRepository postRepository;
    @Mock MemberRepository memberRepository;
    @Mock MemberBlockRepository blockRepository;
    @InjectMocks PostAccessPolicy policy;

    @Test
    void 공개_글은_누구나_볼_수_있다() {
        stubPost(post(POST, AUTHOR, PostVisibility.PUBLIC));
        given(memberRepository.findById(AUTHOR)).willReturn(Optional.of(member(AUTHOR)));

        assertThat(policy.getViewable(ME, POST).getId()).isEqualTo(POST);
    }

    @Test
    void 삭제된_글은_작성자도_볼_수_없다() {
        Post p = post(POST, ME, PostVisibility.PUBLIC);
        p.delete();
        stubPost(p);

        assertError(() -> policy.getViewable(ME, POST), ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void 작성자는_자신의_비공개_글과_블라인드_글을_볼_수_있다() {
        Post p = post(POST, ME, PostVisibility.PRIVATE);
        p.blind();
        stubPost(p);

        assertThat(policy.getViewable(ME, POST)).isSameAs(p);
    }

    @Test
    void 남의_비공개_글과_블라인드_글은_존재를_숨긴다() {
        stubPost(post(POST, AUTHOR, PostVisibility.PRIVATE));
        assertError(() -> policy.getViewable(ME, POST), ErrorCode.POST_NOT_FOUND);

        Post blinded = post(POST, AUTHOR, PostVisibility.PUBLIC);
        blinded.blind();
        stubPost(blinded);
        assertError(() -> policy.getViewable(ME, POST), ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void 탈퇴한_작성자의_글은_볼_수_없다() {
        Member author = member(AUTHOR);
        author.withdraw();
        stubPost(post(POST, AUTHOR, PostVisibility.PUBLIC));
        given(memberRepository.findById(AUTHOR)).willReturn(Optional.of(author));

        assertError(() -> policy.getViewable(ME, POST), ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void 차단_관계면_어느_쪽이든_볼_수_없다() {
        stubPost(post(POST, AUTHOR, PostVisibility.PUBLIC));
        given(memberRepository.findById(AUTHOR)).willReturn(Optional.of(member(AUTHOR)));
        given(blockRepository.existsBetween(ME, AUTHOR)).willReturn(true);

        assertError(() -> policy.getViewable(ME, POST), ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void 남의_글을_수정하려_하면_403() {
        stubPost(post(POST, AUTHOR, PostVisibility.PUBLIC));
        assertError(() -> policy.getOwn(ME, POST), ErrorCode.POST_ACCESS_DENIED);
    }

    private void stubPost(Post p) {
        given(postRepository.findById(POST)).willReturn(Optional.of(p));
    }
}
