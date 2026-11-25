package com.showme.core.common;

import java.util.List;
import java.util.function.Function;

/** 무한 스크롤용 응답. nextCursor 를 다음 요청의 cursor 로 넘기고, null 이면 마지막 페이지 */
public record CursorResponse<T>(List<T> content, Long nextCursor, boolean hasNext) {

    /** size + 1 건을 조회해 넘긴다. 초과분이 있으면 다음 페이지가 있는 것으로 본다 */
    public static <T> CursorResponse<T> of(List<T> fetched, int size, Function<T, Long> cursorOf) {
        boolean hasNext = fetched.size() > size;
        List<T> content = hasNext ? fetched.subList(0, size) : fetched;
        Long next = hasNext ? cursorOf.apply(content.get(content.size() - 1)) : null;
        return new CursorResponse<>(List.copyOf(content), next, hasNext);
    }
}
