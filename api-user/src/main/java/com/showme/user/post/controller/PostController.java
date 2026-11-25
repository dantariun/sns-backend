package com.showme.user.post.controller;

import com.showme.core.common.ApiResponse;
import com.showme.core.common.CursorResponse;
import com.showme.core.common.PageResponse;
import com.showme.user.post.dto.PostRequest;
import com.showme.user.post.dto.PostResponse;
import com.showme.user.post.dto.ReportRequest;
import com.showme.user.post.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "게시물")
@RestController
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @Operation(summary = "게시물 작성", description = "미디어는 /files 로 업로드한 URL 만 허용. 본문 #해시태그는 태그로 자동 등록")
    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> create(@AuthenticationPrincipal Long me, @Valid @RequestBody PostRequest request) {
        return ApiResponse.ok(postService.create(me, request));
    }

    @Operation(summary = "게시물 상세", description = "볼 수 없는 글(삭제·비공개·블라인드·차단 관계)은 404")
    @GetMapping("/posts/{id}")
    public ApiResponse<PostResponse> get(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        return ApiResponse.ok(postService.get(me, id));
    }

    @Operation(summary = "게시물 수정", description = "작성자만. 미디어·태그는 보낸 값으로 교체")
    @PutMapping("/posts/{id}")
    public ApiResponse<Void> update(@AuthenticationPrincipal Long me, @PathVariable Long id,
                                    @Valid @RequestBody PostRequest request) {
        postService.update(me, id, request);
        return ApiResponse.ok();
    }

    @Operation(summary = "게시물 삭제", description = "작성자만, 소프트 삭제")
    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        postService.delete(me, id);
        return ApiResponse.ok();
    }

    @Operation(summary = "팔로잉 피드", description = "내가 팔로우하는 회원과 내 글, 최신순. 응답의 nextCursor 를 다음 cursor 로")
    @GetMapping("/posts/feed/following")
    public ApiResponse<CursorResponse<PostResponse>> followingFeed(
            @AuthenticationPrincipal Long me,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiResponse.ok(postService.getFollowingFeed(me, cursor, size));
    }

    @Operation(summary = "추천 피드", description = "최근 7일 공개 글 중 팔로우하지 않는 회원의 글을 반응순으로")
    @GetMapping("/posts/feed/recommend")
    public ApiResponse<PageResponse<PostResponse>> recommendFeed(
            @AuthenticationPrincipal Long me, @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(postService.getRecommendFeed(me, pageable));
    }

    @Operation(summary = "회원 게시물 목록", description = "프로필 그리드용. 본인이면 비공개 글 포함")
    @GetMapping("/users/{memberId}/posts")
    public ApiResponse<CursorResponse<PostResponse>> memberPosts(
            @AuthenticationPrincipal Long me, @PathVariable Long memberId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "21") @Min(1) @Max(60) int size) {
        return ApiResponse.ok(postService.getMemberPosts(me, memberId, cursor, size));
    }

    @Operation(summary = "좋아요")
    @PostMapping("/posts/{id}/like")
    public ApiResponse<Void> like(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        postService.like(me, id);
        return ApiResponse.ok();
    }

    @Operation(summary = "좋아요 취소")
    @DeleteMapping("/posts/{id}/like")
    public ApiResponse<Void> unlike(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        postService.unlike(me, id);
        return ApiResponse.ok();
    }

    @Operation(summary = "북마크")
    @PostMapping("/posts/{id}/bookmark")
    public ApiResponse<Void> bookmark(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        postService.bookmark(me, id);
        return ApiResponse.ok();
    }

    @Operation(summary = "북마크 취소")
    @DeleteMapping("/posts/{id}/bookmark")
    public ApiResponse<Void> unbookmark(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        postService.unbookmark(me, id);
        return ApiResponse.ok();
    }

    @Operation(summary = "게시물 신고")
    @PostMapping("/posts/{id}/report")
    public ApiResponse<Void> report(@AuthenticationPrincipal Long me, @PathVariable Long id,
                                    @Valid @RequestBody ReportRequest request) {
        postService.report(me, id, request.reason());
        return ApiResponse.ok();
    }

    @Operation(summary = "관심 없음", description = "추천 피드에서 제외")
    @PostMapping("/posts/{id}/not-interested")
    public ApiResponse<Void> notInterested(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        postService.hide(me, id);
        return ApiResponse.ok();
    }
}
