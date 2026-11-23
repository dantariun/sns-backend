package com.showme.user.follow.controller;

import com.showme.core.common.ApiResponse;
import com.showme.core.common.PageResponse;
import com.showme.user.follow.dto.FollowMemberResponse;
import com.showme.user.follow.service.FollowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "팔로우")
@RestController
@RequestMapping("/users/{memberId}")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @Operation(summary = "팔로우")
    @PostMapping("/follow")
    public ApiResponse<Void> follow(@AuthenticationPrincipal Long me, @PathVariable Long memberId) {
        followService.follow(me, memberId);
        return ApiResponse.ok();
    }

    @Operation(summary = "언팔로우")
    @DeleteMapping("/follow")
    public ApiResponse<Void> unfollow(@AuthenticationPrincipal Long me, @PathVariable Long memberId) {
        followService.unfollow(me, memberId);
        return ApiResponse.ok();
    }

    @Operation(summary = "팔로워 목록", description = "각 회원을 내가 팔로우 중인지 함께 반환")
    @GetMapping("/followers")
    public ApiResponse<PageResponse<FollowMemberResponse>> followers(
            @AuthenticationPrincipal Long me, @PathVariable Long memberId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(followService.getFollowers(me, memberId, pageable));
    }

    @Operation(summary = "팔로잉 목록", description = "각 회원을 내가 팔로우 중인지 함께 반환")
    @GetMapping("/following")
    public ApiResponse<PageResponse<FollowMemberResponse>> followings(
            @AuthenticationPrincipal Long me, @PathVariable Long memberId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(followService.getFollowings(me, memberId, pageable));
    }
}
