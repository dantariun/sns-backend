package com.showme.core.common;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CursorResponseTest {

    @Test
    void size보다_하나_더_조회되면_다음_페이지가_있고_마지막_항목이_커서가_된다() {
        CursorResponse<Long> res = CursorResponse.of(List.of(9L, 8L, 7L), 2, id -> id);
        assertThat(res.content()).containsExactly(9L, 8L);
        assertThat(res.hasNext()).isTrue();
        assertThat(res.nextCursor()).isEqualTo(8L);
    }

    @Test
    void size_이하로_조회되면_마지막_페이지다() {
        CursorResponse<Long> res = CursorResponse.of(List.of(9L, 8L), 2, id -> id);
        assertThat(res.hasNext()).isFalse();
        assertThat(res.nextCursor()).isNull();
    }

    @Test
    void 빈_결과도_처리한다() {
        CursorResponse<Long> res = CursorResponse.of(List.of(), 20, id -> id);
        assertThat(res.content()).isEmpty();
        assertThat(res.hasNext()).isFalse();
    }
}
