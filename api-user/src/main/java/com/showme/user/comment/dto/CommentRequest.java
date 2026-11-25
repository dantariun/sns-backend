package com.showme.user.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** parentId 를 지정하면 답글. 답글에는 다시 답글을 달 수 없다 */
public record CommentRequest(
        @NotBlank(message = "댓글 내용을 입력해주세요.") @Size(max = 1000, message = "댓글은 1,000자 이하여야 합니다.")
        String content,
        Long parentId
) {
}
