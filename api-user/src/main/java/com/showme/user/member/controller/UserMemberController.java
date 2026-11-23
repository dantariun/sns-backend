package com.showme.user.member.controller;

import com.showme.core.common.ApiResponse;
import com.showme.core.common.PageResponse;
import com.showme.user.member.dto.*;
import com.showme.user.member.service.UserMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "회원")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserMemberController {

    private final UserMemberService memberService;

    @Operation(summary = "내 프로필")
    @GetMapping("/me")
    public ApiResponse<MyProfileResponse> me(@AuthenticationPrincipal Long me) {
        return ApiResponse.ok(memberService.getMyProfile(me));
    }

    @Operation(summary = "프로필 수정", description = "보낸 항목만 변경")
    @PutMapping("/me")
    public ApiResponse<Void> updateProfile(@AuthenticationPrincipal Long me,
                                           @Valid @RequestBody UpdateProfileRequest request) {
        memberService.updateProfile(me, request);
        return ApiResponse.ok();
    }

    @Operation(summary = "비밀번호 변경", description = "변경 후 모든 기기의 Refresh 토큰 폐기")
    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal Long me,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        memberService.changePassword(me, request);
        return ApiResponse.ok();
    }

    @Operation(summary = "회원 탈퇴 신청", description = "30일 유예 후 탈퇴. 유예 중 로그인해 취소 가능")
    @DeleteMapping("/me")
    public ApiResponse<Void> withdraw(@AuthenticationPrincipal Long me) {
        memberService.requestWithdrawal(me);
        return ApiResponse.ok();
    }

    @Operation(summary = "탈퇴 신청 취소")
    @PostMapping("/me/withdrawal/cancel")
    public ApiResponse<Void> cancelWithdrawal(@AuthenticationPrincipal Long me) {
        memberService.cancelWithdrawal(me);
        return ApiResponse.ok();
    }

    @Operation(summary = "좋아요한 게시물")
    @GetMapping("/me/liked-posts")
    public ApiResponse<PageResponse<PostSummaryResponse>> likedPosts(
            @AuthenticationPrincipal Long me, @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(memberService.getLikedPosts(me, pageable));
    }

    @Operation(summary = "북마크한 게시물")
    @GetMapping("/me/bookmarks")
    public ApiResponse<PageResponse<PostSummaryResponse>> bookmarks(
            @AuthenticationPrincipal Long me, @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(memberService.getBookmarkedPosts(me, pageable));
    }

    @Operation(summary = "타인 프로필", description = "탈퇴했거나 나를 차단한 회원은 404")
    @GetMapping("/{memberId}")
    public ApiResponse<MemberProfileResponse> profile(@AuthenticationPrincipal Long me, @PathVariable Long memberId) {
        return ApiResponse.ok(memberService.getProfile(me, memberId));
    }

    @Operation(summary = "차단", description = "양방향 팔로우가 함께 해제된다")
    @PostMapping("/{memberId}/block")
    public ApiResponse<Void> block(@AuthenticationPrincipal Long me, @PathVariable Long memberId) {
        memberService.block(me, memberId);
        return ApiResponse.ok();
    }

    @Operation(summary = "차단 해제")
    @DeleteMapping("/{memberId}/block")
    public ApiResponse<Void> unblock(@AuthenticationPrincipal Long me, @PathVariable Long memberId) {
        memberService.unblock(me, memberId);
        return ApiResponse.ok();
    }

    @Operation(summary = "회원 신고", description = "같은 회원에 대해 처리 대기 중인 신고가 있으면 중복 신고 불가")
    @PostMapping("/{memberId}/report")
    public ApiResponse<Void> report(@AuthenticationPrincipal Long me, @PathVariable Long memberId,
                                    @Valid @RequestBody ReportMemberRequest request) {
        memberService.report(me, memberId, request.reason());
        return ApiResponse.ok();
    }
}
