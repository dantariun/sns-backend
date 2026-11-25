package com.showme.user.search.controller;

import com.showme.core.common.ApiResponse;
import com.showme.user.search.dto.*;
import com.showme.user.search.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "검색")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @Operation(summary = "통합 검색",
            description = "type=ALL 이면 회원·게시물·태그를 size 건씩. '#태그' 로 검색하면 태그가 정확히 일치하는 게시물")
    @GetMapping
    public ApiResponse<SearchResponse> search(
            @AuthenticationPrincipal Long me,
            @RequestParam String q,
            @RequestParam(defaultValue = "ALL") SearchType type,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(30) int size) {
        return ApiResponse.ok(searchService.search(me, q, type, page, size));
    }

    @Operation(summary = "자동완성", description = "닉네임·태그 앞부분 일치 5건씩")
    @GetMapping("/suggestions")
    public ApiResponse<SuggestionResponse> suggestions(@AuthenticationPrincipal Long me, @RequestParam String q) {
        return ApiResponse.ok(searchService.suggest(me, q));
    }

    @Operation(summary = "인기 검색어", description = "최근 7일, 검색한 사람 수 기준 상위 10개")
    @GetMapping("/popular")
    public ApiResponse<List<PopularKeyword>> popular() {
        return ApiResponse.ok(searchService.popular());
    }

    @Operation(summary = "내 검색 이력", description = "검색어별 최근 1건, 최대 20개")
    @GetMapping("/history")
    public ApiResponse<List<SearchHistoryResponse>> history(@AuthenticationPrincipal Long me) {
        return ApiResponse.ok(searchService.history(me));
    }

    @Operation(summary = "검색 이력 삭제", description = "같은 검색어의 이전 기록도 함께 삭제")
    @DeleteMapping("/history/{id}")
    public ApiResponse<Void> deleteHistory(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        searchService.deleteHistory(me, id);
        return ApiResponse.ok();
    }

    @Operation(summary = "검색 이력 전체 삭제")
    @DeleteMapping("/history")
    public ApiResponse<Void> clearHistory(@AuthenticationPrincipal Long me) {
        searchService.clearHistory(me);
        return ApiResponse.ok();
    }
}
