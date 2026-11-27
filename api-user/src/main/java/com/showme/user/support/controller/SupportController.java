package com.showme.user.support.controller;

import com.showme.core.common.ApiResponse;
import com.showme.core.common.PageResponse;
import com.showme.core.entity.faq.FaqCategory;
import com.showme.user.support.dto.*;
import com.showme.user.support.service.SupportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "고객센터")
@RestController
@RequiredArgsConstructor
public class SupportController {

    private final SupportService supportService;

    @Operation(summary = "공지사항 목록", description = "게시된 공지만, 내가 읽었는지 함께 반환")
    @GetMapping("/notices")
    public ApiResponse<PageResponse<NoticeSummaryResponse>> notices(
            @AuthenticationPrincipal Long me, @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(supportService.notices(me, pageable));
    }

    @Operation(summary = "미읽음 공지 수")
    @GetMapping("/notices/unread-count")
    public ApiResponse<CountResponse> unreadNotices(@AuthenticationPrincipal Long me) {
        return ApiResponse.ok(new CountResponse(supportService.unreadNoticeCount(me)));
    }

    @Operation(summary = "공지사항 상세", description = "조회하면 읽음 처리")
    @GetMapping("/notices/{id}")
    public ApiResponse<NoticeDetailResponse> notice(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        return ApiResponse.ok(supportService.notice(me, id));
    }

    @Operation(summary = "FAQ 목록", description = "카테고리·키워드 필터")
    @GetMapping("/faqs")
    public ApiResponse<List<FaqResponse>> faqs(@RequestParam(required = false) FaqCategory category,
                                               @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(supportService.faqs(category, keyword));
    }

    @Operation(summary = "1:1 문의 작성")
    @PostMapping("/inquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> createInquiry(@AuthenticationPrincipal Long me, @Valid @RequestBody InquiryRequest request) {
        return ApiResponse.ok(supportService.createInquiry(me, request));
    }

    @Operation(summary = "내 문의 목록")
    @GetMapping("/inquiries/me")
    public ApiResponse<PageResponse<InquiryResponse>> myInquiries(
            @AuthenticationPrincipal Long me,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok(supportService.myInquiries(me, pageable));
    }

    @Operation(summary = "문의 상세", description = "본인 문의만")
    @GetMapping("/inquiries/{id}")
    public ApiResponse<InquiryResponse> inquiry(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        return ApiResponse.ok(supportService.inquiry(me, id));
    }
}
