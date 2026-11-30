package com.showme.admin.support;

import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportTargetType;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import org.assertj.core.api.ThrowableAssert;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

public final class Fixtures {

    private Fixtures() {
    }

    public static Member member(long id) {
        Member m = Member.builder().loginId(id + "@test.com").nickname("회원" + id).passwordHash("hash").build();
        ReflectionTestUtils.setField(m, "id", id);
        return m;
    }

    public static Post post(long id, long authorId) {
        Post p = Post.builder().memberId(authorId).content("글").build();
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    public static Report report(long id, ReportTargetType type, long targetId) {
        Report r = Report.builder().targetType(type).targetId(targetId).reporterId(99L).reason("사유").build();
        ReflectionTestUtils.setField(r, "id", id);
        return r;
    }

    public static void assertError(ThrowableAssert.ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(code);
    }
}
