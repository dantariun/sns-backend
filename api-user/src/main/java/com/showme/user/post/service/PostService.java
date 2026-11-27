package com.showme.user.post.service;

import com.showme.core.common.CursorResponse;
import com.showme.core.common.PageResponse;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostBookmark;
import com.showme.core.entity.post.PostHidden;
import com.showme.core.entity.post.PostLike;
import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportStatus;
import com.showme.core.entity.report.ReportTargetType;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.post.PostBookmarkRepository;
import com.showme.core.repository.post.PostHiddenRepository;
import com.showme.core.repository.post.PostLikeRepository;
import com.showme.core.repository.post.PostRepository;
import com.showme.core.repository.report.ReportRepository;
import com.showme.user.file.storage.FileStorage;
import com.showme.user.member.service.UserMemberService;
import com.showme.user.post.dto.PostRequest;
import com.showme.user.post.dto.PostResponse;
import com.showme.user.post.repository.PostQueryRepository;
import com.showme.core.entity.notification.NotificationType;
import com.showme.user.notification.event.NotificationEvent;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private static final Pattern HASHTAG = Pattern.compile("#([가-힣A-Za-z0-9_]{1,50})");
    private static final int MAX_TAGS = 10;

    private final PostRepository postRepository;
    private final PostLikeRepository likeRepository;
    private final PostBookmarkRepository bookmarkRepository;
    private final PostHiddenRepository hiddenRepository;
    private final ReportRepository reportRepository;
    private final PostQueryRepository queryRepository;
    private final PostAccessPolicy accessPolicy;
    private final PostAssembler assembler;
    private final FileStorage fileStorage;
    private final UserMemberService memberService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Long create(Long me, PostRequest request) {
        validateBody(request);
        return postRepository.save(Post.builder()
                .memberId(me)
                .content(request.content())
                .visibility(request.visibility())
                .mediaUrls(request.mediaUrlsOrEmpty())
                .tags(collectTags(request))
                .build()).getId();
    }

    public PostResponse get(Long me, Long postId) {
        return assembler.toResponse(me, accessPolicy.getViewable(me, postId));
    }

    @Transactional
    public void update(Long me, Long postId, PostRequest request) {
        Post post = accessPolicy.getOwn(me, postId);
        validateBody(request);
        post.update(request.content(), request.visibility(), request.mediaUrlsOrEmpty(), collectTags(request));
    }

    @Transactional
    public void delete(Long me, Long postId) {
        accessPolicy.getOwn(me, postId).delete();
    }

    public CursorResponse<PostResponse> getFollowingFeed(Long me, Long cursor, int size) {
        List<Post> posts = queryRepository.findFollowingFeed(me, cursor, size);
        return CursorResponse.of(assembler.toResponses(me, posts), size, PostResponse::id);
    }

    public PageResponse<PostResponse> getRecommendFeed(Long me, Pageable pageable) {
        List<PostResponse> content = assembler.toResponses(me, queryRepository.findRecommendFeed(me, pageable));
        // 추천은 총 개수가 의미 없어 다음 페이지 존재 여부 판단용으로만 계산한다
        long total = pageable.getOffset() + content.size() + (content.size() == pageable.getPageSize() ? 1 : 0);
        return PageResponse.of(new PageImpl<>(content, pageable, total));
    }

    public CursorResponse<PostResponse> getMemberPosts(Long me, Long authorId, Long cursor, int size) {
        if (!authorId.equals(me)) memberService.findVisibleMember(me, authorId);
        List<Post> posts = queryRepository.findByAuthor(me, authorId, cursor, size);
        return CursorResponse.of(assembler.toResponses(me, posts), size, PostResponse::id);
    }

    @Transactional
    public void like(Long me, Long postId) {
        Post post = accessPolicy.getViewable(me, postId);
        if (likeRepository.existsByPostIdAndMemberId(postId, me)) throw new BusinessException(ErrorCode.ALREADY_LIKED);
        try {
            likeRepository.saveAndFlush(PostLike.builder().postId(postId).memberId(me).build());
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.ALREADY_LIKED);
        }
        postRepository.addLikeCount(postId, 1);
        eventPublisher.publishEvent(new NotificationEvent(post.getMemberId(), me, NotificationType.POST_LIKE, postId, postId));
    }

    @Transactional
    public void unlike(Long me, Long postId) {
        if (likeRepository.deleteByPostIdAndMemberId(postId, me) == 0) throw new BusinessException(ErrorCode.NOT_LIKED);
        postRepository.addLikeCount(postId, -1);
    }

    @Transactional
    public void bookmark(Long me, Long postId) {
        accessPolicy.getViewable(me, postId);
        if (bookmarkRepository.existsByPostIdAndMemberId(postId, me)) {
            throw new BusinessException(ErrorCode.ALREADY_BOOKMARKED);
        }
        try {
            bookmarkRepository.saveAndFlush(PostBookmark.builder().postId(postId).memberId(me).build());
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.ALREADY_BOOKMARKED);
        }
    }

    @Transactional
    public void unbookmark(Long me, Long postId) {
        if (bookmarkRepository.deleteByPostIdAndMemberId(postId, me) == 0) {
            throw new BusinessException(ErrorCode.BOOKMARK_NOT_FOUND);
        }
    }

    @Transactional
    public void report(Long me, Long postId, String reason) {
        Post post = accessPolicy.getViewable(me, postId);
        if (post.isOwnedBy(me)) throw new BusinessException(ErrorCode.CANNOT_REPORT_OWN_CONTENT);
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
                me, ReportTargetType.FEED, postId, ReportStatus.PENDING)) {
            throw new BusinessException(ErrorCode.ALREADY_REPORTED);
        }
        reportRepository.save(Report.builder()
                .targetType(ReportTargetType.FEED).targetId(postId).reporterId(me).reason(reason).build());
    }

    @Transactional
    public void hide(Long me, Long postId) {
        accessPolicy.getViewable(me, postId);
        if (hiddenRepository.existsByMemberIdAndPostId(me, postId)) throw new BusinessException(ErrorCode.ALREADY_HIDDEN);
        hiddenRepository.save(PostHidden.builder().memberId(me).postId(postId).build());
    }

    private void validateBody(PostRequest request) {
        List<String> media = request.mediaUrlsOrEmpty();
        if (!StringUtils.hasText(request.content()) && media.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "본문이나 미디어 중 하나는 있어야 합니다.");
        }
        if (media.stream().anyMatch(url -> !fileStorage.isOwnedUrl(url))) {
            throw new BusinessException(ErrorCode.INVALID_MEDIA_URL);
        }
    }

    /** 입력 태그 + 본문 해시태그를 순서를 지켜 중복 없이 합친다 (앞의 # 은 제거) */
    private static Set<String> collectTags(PostRequest request) {
        Set<String> tags = new LinkedHashSet<>();
        for (String t : request.tagsOrEmpty()) {
            String tag = t == null ? "" : t.strip().replaceFirst("^#", "");
            if (!tag.isEmpty() && tag.length() <= 50) tags.add(tag);
        }
        if (request.content() != null) {
            Matcher m = HASHTAG.matcher(request.content());
            while (m.find()) tags.add(m.group(1));
        }
        if (tags.size() > MAX_TAGS) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "태그는 본문 해시태그를 포함해 10개까지 입력할 수 있습니다.");
        }
        return tags;
    }
}
