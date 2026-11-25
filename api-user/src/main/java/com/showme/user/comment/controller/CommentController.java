package com.showme.user.comment.controller;

import com.showme.core.common.ApiResponse;
import com.showme.core.common.CursorResponse;
import com.showme.user.comment.dto.CommentRequest;
import com.showme.user.comment.dto.CommentResponse;
import com.showme.user.comment.dto.CommentUpdateRequest;
import com.showme.user.comment.service.CommentService;
import com.showme.user.post.dto.ReportRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "댓글")
@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "댓글 작성", description = "parentId 를 넣으면 답글. 답글의 답글은 불가")
    @PostMapping("/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> create(@AuthenticationPrincipal Long me, @PathVariable Long postId,
                                    @Valid @RequestBody CommentRequest request) {
        return ApiResponse.ok(commentService.create(me, postId, request));
    }

    @Operation(summary = "댓글 목록", description = "최상위 댓글, 오래된 순 커서. 답글 수 포함")
    @GetMapping("/{postId}/comments")
    public ApiResponse<CursorResponse<CommentResponse>> list(
            @AuthenticationPrincipal Long me, @PathVariable Long postId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiResponse.ok(commentService.getComments(me, postId, cursor, size));
    }

    @Operation(summary = "답글 목록", description = "오래된 순 커서")
    @GetMapping("/comments/{commentId}/replies")
    public ApiResponse<CursorResponse<CommentResponse>> replies(
            @AuthenticationPrincipal Long me, @PathVariable Long commentId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiResponse.ok(commentService.getReplies(me, commentId, cursor, size));
    }

    @Operation(summary = "댓글 수정", description = "작성자만")
    @PutMapping("/comments/{commentId}")
    public ApiResponse<Void> update(@AuthenticationPrincipal Long me, @PathVariable Long commentId,
                                    @Valid @RequestBody CommentUpdateRequest request) {
        commentService.update(me, commentId, request.content());
        return ApiResponse.ok();
    }

    @Operation(summary = "댓글 삭제", description = "댓글 작성자 또는 게시물 작성자")
    @DeleteMapping("/comments/{commentId}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal Long me, @PathVariable Long commentId) {
        commentService.delete(me, commentId);
        return ApiResponse.ok();
    }

    @Operation(summary = "댓글 좋아요")
    @PostMapping("/comments/{commentId}/like")
    public ApiResponse<Void> like(@AuthenticationPrincipal Long me, @PathVariable Long commentId) {
        commentService.like(me, commentId);
        return ApiResponse.ok();
    }

    @Operation(summary = "댓글 좋아요 취소")
    @DeleteMapping("/comments/{commentId}/like")
    public ApiResponse<Void> unlike(@AuthenticationPrincipal Long me, @PathVariable Long commentId) {
        commentService.unlike(me, commentId);
        return ApiResponse.ok();
    }

    @Operation(summary = "댓글 신고")
    @PostMapping("/comments/{commentId}/report")
    public ApiResponse<Void> report(@AuthenticationPrincipal Long me, @PathVariable Long commentId,
                                    @Valid @RequestBody ReportRequest request) {
        commentService.report(me, commentId, request.reason());
        return ApiResponse.ok();
    }
}
