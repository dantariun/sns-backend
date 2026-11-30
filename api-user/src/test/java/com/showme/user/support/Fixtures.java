package com.showme.user.support;

import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostComment;
import com.showme.core.entity.post.PostVisibility;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import org.assertj.core.api.ThrowableAssert;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

public final class Fixtures {

    private Fixtures() {
    }

    public static Member member(long id) {
        Member m = Member.builder().loginId(id + "@test.com").nickname("회원" + id).passwordHash("hash").build();
        ReflectionTestUtils.setField(m, "id", id);
        return m;
    }

    public static Post post(long id, long authorId, PostVisibility visibility) {
        Post p = Post.builder().memberId(authorId).content("글 " + id).visibility(visibility)
                .mediaUrls(List.of()).tags(Set.of()).build();
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    public static PostComment comment(long id, long postId, long authorId, Long parentId) {
        PostComment c = PostComment.builder().postId(postId).memberId(authorId).parentId(parentId).content("댓글").build();
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    /** BusinessException 이 특정 ErrorCode 로 던져지는지 */
    public static void assertError(ThrowableAssert.ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(code);
    }
}
