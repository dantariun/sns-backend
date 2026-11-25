package com.showme.user.search.service;

import com.querydsl.core.Tuple;
import com.showme.core.entity.search.SearchLog;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.search.SearchLogRepository;
import com.showme.user.post.dto.PostResponse;
import com.showme.user.post.service.PostAssembler;
import com.showme.user.search.dto.*;
import com.showme.user.search.repository.SearchQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SearchService {

    private static final int SUGGESTION_SIZE = 5;
    private static final int POPULAR_SIZE = 10;
    private static final int POPULAR_DAYS = 7;
    private static final int HISTORY_SIZE = 20;

    private final SearchQueryRepository queryRepository;
    private final SearchLogRepository searchLogRepository;
    private final PostAssembler postAssembler;

    /** 첫 페이지 검색만 이력에 남긴다 (스크롤로 다음 페이지를 불러올 때마다 쌓이지 않게) */
    @Transactional
    public SearchResponse search(Long me, String rawKeyword, SearchType type, int page, int size) {
        String keyword = normalize(rawKeyword);
        if (page == 0) searchLogRepository.save(SearchLog.builder().memberId(me).keyword(keyword).build());

        // '#태그' 로 검색하면 태그 정확 일치로 게시물을 찾는다
        String exactTag = keyword.startsWith("#") && keyword.length() > 1 ? keyword.substring(1) : null;
        String term = exactTag != null ? exactTag : keyword;
        long offset = (long) page * size;

        List<UserResult> users = type == SearchType.ALL || type == SearchType.USER
                ? queryRepository.findUsers(me, term, false, offset, size) : List.of();
        List<TagResult> tags = type == SearchType.ALL || type == SearchType.TAG
                ? queryRepository.findTags(term, false, offset, size) : List.of();
        List<PostResponse> posts = type == SearchType.ALL || type == SearchType.POST
                ? postAssembler.toResponses(me, queryRepository.findPosts(me, term, exactTag, offset, size)) : List.of();

        return new SearchResponse(keyword, users, posts, tags);
    }

    public SuggestionResponse suggest(Long me, String rawKeyword) {
        String keyword = normalize(rawKeyword).replaceFirst("^#", "");
        if (keyword.isEmpty()) return new SuggestionResponse(List.of(), List.of());
        return new SuggestionResponse(
                queryRepository.findUsers(me, keyword, true, 0, SUGGESTION_SIZE),
                queryRepository.findTags(keyword, true, 0, SUGGESTION_SIZE));
    }

    public List<PopularKeyword> popular() {
        List<Tuple> rows = queryRepository.findPopularKeywords(LocalDateTime.now().minusDays(POPULAR_DAYS), POPULAR_SIZE);
        List<PopularKeyword> result = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Tuple t = rows.get(i);
            result.add(new PopularKeyword(i + 1, t.get(0, String.class), t.get(1, Long.class)));
        }
        return result;
    }

    public List<SearchHistoryResponse> history(Long me) {
        return queryRepository.findHistory(me, HISTORY_SIZE);
    }

    /** 이력 한 건을 지우면 같은 검색어의 이전 기록도 함께 숨긴다 */
    @Transactional
    public void deleteHistory(Long me, Long historyId) {
        SearchLog log = searchLogRepository.findByIdAndMemberIdAndHiddenAtIsNull(historyId, me)
                .orElseThrow(() -> new BusinessException(ErrorCode.SEARCH_LOG_NOT_FOUND));
        queryRepository.hideKeyword(me, log.getKeyword());
    }

    @Transactional
    public void clearHistory(Long me) {
        queryRepository.hideAll(me);
    }

    private static String normalize(String keyword) {
        String k = keyword == null ? "" : keyword.strip().replaceAll("\\s+", " ");
        if (k.isEmpty()) throw new BusinessException(ErrorCode.INVALID_INPUT, "검색어를 입력해주세요.");
        if (k.length() > 100) throw new BusinessException(ErrorCode.INVALID_INPUT, "검색어는 100자 이하여야 합니다.");
        return k;
    }
}
