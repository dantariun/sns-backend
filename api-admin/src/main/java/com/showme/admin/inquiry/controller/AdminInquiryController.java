package com.showme.admin.inquiry.controller;

import com.showme.admin.inquiry.dto.AdminInquiryResponse;
import com.showme.admin.inquiry.dto.AnswerRequest;
import com.showme.admin.inquiry.service.AdminInquiryService;
import com.showme.core.common.ApiResponse;
import com.showme.core.common.PageResponse;
import com.showme.core.entity.inquiry.InquiryStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "1:1 문의")
@RestController
@RequestMapping("/admin/inquiries")
@RequiredArgsConstructor
public class AdminInquiryController {

    private final AdminInquiryService inquiryService;

    @Operation(summary = "문의 목록", description = "답변 상태 필터")
    @GetMapping
    public ApiResponse<PageResponse<AdminInquiryResponse>> search(
            @RequestParam(required = false) InquiryStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok(inquiryService.search(status, pageable));
    }

    @Operation(summary = "문의 상세")
    @GetMapping("/{id}")
    public ApiResponse<AdminInquiryResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(inquiryService.get(id));
    }

    @Operation(summary = "답변 등록·수정", description = "첫 답변이면 사용자에게 알림")
    @PutMapping("/{id}/answer")
    public ApiResponse<Void> answer(@PathVariable Long id, @Valid @RequestBody AnswerRequest request,
                                    @AuthenticationPrincipal Long adminId) {
        inquiryService.answer(id, request.answer(), adminId);
        return ApiResponse.ok();
    }
}
