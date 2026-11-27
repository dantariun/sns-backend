package com.showme.user.comment.service;

import com.showme.core.common.CursorResponse;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.CommentLike;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostComment;
import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportStatus;
import com.showme.core.entity.report.ReportTargetType;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.post.CommentLikeRepository;
import com.showme.core.repository.post.PostCommentRepository;
import com.showme.core.repository.post.PostRepository;
import com.showme.core.repository.report.ReportRepository;
import com.showme.user.comment.dto.CommentRequest;
import com.showme.user.comment.dto.CommentResponse;
import com.showme.user.comment.repository.CommentQueryRepository;
import com.showme.user.common.AuthorResponse;
import com.showme.user.post.service.PostAccessPolicy;
import com.showme.core.entity.notification.NotificationType;
import com.showme.user.notification.event.NotificationEvent;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final PostCommentRepository commentRepository;
    private final CommentLikeRepository commentLikeRepository;
    private final PostRepository postRepository;
    private final MemberRepository memberRepository;
    private final MemberBlockRepository blockRepository;
    private final ReportRepository reportRepository;
    private final CommentQueryRepository queryRepository;
    private final PostAccessPolicy postAccessPolicy;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Long create(Long me, Long postId, CommentRequest request) {
        Post post = postAccessPolicy.getViewable(me, postId);
        PostComment parent = null;
        if (request.parentId() != null) {
            parent = commentRepository.findById(request.parentId())
                    .filter(c -> c.getPostId().equals(postId) && !c.isDeleted())
                    .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));
            if (parent.isReply()) throw new BusinessException(ErrorCode.COMMENT_REPLY_NOT_ALLOWED);
        }
        Long id = commentRepository.save(PostComment.builder()
                .postId(postId)
                .memberId(me)
                .parentId(request.parentId())
                .content(request.content())
                .build()).getId();
        postRepository.addCommentCount(postId, 1);

        // 답글이면 원 댓글 작성자에게 답글 알림, 게시물 작성자가 그와 다르면 댓글 알림도 보낸다
        if (parent != null) {
            eventPublisher.publishEvent(new NotificationEvent(parent.getMemberId(), me, NotificationType.REPLY, id, postId));
        }
        if (parent == null || !parent.getMemberId().equals(post.getMemberId())) {
            eventPublisher.publishEvent(new NotificationEvent(post.getMemberId(), me, NotificationType.COMMENT, id, postId));
        }
        return id;
    }

    public CursorResponse<CommentResponse> getComments(Long me, Long postId, Long cursor, int size) {
        postAccessPolicy.getViewable(me, postId);
        List<PostComment> comments = queryRepository.findTopLevel(me, postId, cursor, size);
        Map<Long, Long> replyCounts = queryRepository.countReplies(comments.stream().map(PostComment::getId).toList());
        return CursorResponse.of(toResponses(me, comments, replyCounts), size, CommentResponse::id);
    }

    public CursorResponse<CommentResponse> getReplies(Long me, Long commentId, Long cursor, int size) {
        PostComment parent = findComment(commentId);
        postAccessPolicy.getViewable(me, parent.getPostId());
        List<PostComment> replies = queryRepository.findReplies(me, commentId, cursor, size);
        return CursorResponse.of(toResponses(me, replies, Map.of()), size, CommentResponse::id);
    }

    @Transactional
    public void update(Long me, Long commentId, String content) {
        PostComment comment = findAliveComment(commentId);
        if (!comment.isOwnedBy(me)) throw new BusinessException(ErrorCode.COMMENT_ACCESS_DENIED);
        comment.updateContent(content);
    }

    /** 댓글 작성자 또는 게시물 작성자가 삭제할 수 있다 */
    @Transactional
    public void delete(Long me, Long commentId) {
        PostComment comment = findAliveComment(commentId);
        boolean postOwner = postRepository.findById(comment.getPostId()).map(p -> p.isOwnedBy(me)).orElse(false);
        if (!comment.isOwnedBy(me) && !postOwner) throw new BusinessException(ErrorCode.COMMENT_ACCESS_DENIED);
        comment.delete();
        postRepository.addCommentCount(comment.getPostId(), -1);
    }

    @Transactional
    public void like(Long me, Long commentId) {
        PostComment comment = findViewableComment(me, commentId);
        if (commentLikeRepository.existsByCommentIdAndMemberId(commentId, me)) {
            throw new BusinessException(ErrorCode.COMMENT_ALREADY_LIKED);
        }
        try {
            commentLikeRepository.saveAndFlush(CommentLike.builder().commentId(comment.getId()).memberId(me).build());
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.COMMENT_ALREADY_LIKED);
        }
        commentRepository.addLikeCount(commentId, 1);
        eventPublisher.publishEvent(new NotificationEvent(
                comment.getMemberId(), me, NotificationType.COMMENT_LIKE, commentId, comment.getPostId()));
    }

    @Transactional
    public void unlike(Long me, Long commentId) {
        if (commentLikeRepository.deleteByCommentIdAndMemberId(commentId, me) == 0) {
            throw new BusinessException(ErrorCode.COMMENT_NOT_LIKED);
        }
        commentRepository.addLikeCount(commentId, -1);
    }

    @Transactional
    public void report(Long me, Long commentId, String reason) {
        PostComment comment = findViewableComment(me, commentId);
        if (comment.isOwnedBy(me)) throw new BusinessException(ErrorCode.CANNOT_REPORT_OWN_CONTENT);
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(
                me, ReportTargetType.COMMENT, commentId, ReportStatus.PENDING)) {
            throw new BusinessException(ErrorCode.ALREADY_REPORTED);
        }
        reportRepository.save(Report.builder()
                .targetType(ReportTargetType.COMMENT).targetId(commentId).reporterId(me).reason(reason).build());
    }

    private List<CommentResponse> toResponses(Long me, List<PostComment> comments, Map<Long, Long> replyCounts) {
        List<Long> ids = comments.stream().map(PostComment::getId).toList();
        Set<Long> liked = queryRepository.findLikedCommentIds(me, ids);
        Map<Long, Member> authors = memberRepository.findAllById(
                        comments.stream().map(PostComment::getMemberId).distinct().toList())
                .stream().collect(Collectors.toMap(Member::getId, Function.identity()));

        return comments.stream().map(c -> {
            Member author = authors.get(c.getMemberId());
            return CommentResponse.of(c,
                    author != null ? AuthorResponse.from(author) : AuthorResponse.unknown(c.getMemberId()),
                    replyCounts.getOrDefault(c.getId(), 0L), liked.contains(c.getId()), me);
        }).toList();
    }

    /** 살아 있고, 게시물을 볼 수 있고, 작성자와 차단 관계가 아닌 댓글 */
    private PostComment findViewableComment(Long me, Long commentId) {
        PostComment comment = findAliveComment(commentId);
        postAccessPolicy.getViewable(me, comment.getPostId());
        if (comment.isBlinded() || blockRepository.existsBetween(me, comment.getMemberId())) {
            throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND);
        }
        return comment;
    }

    private PostComment findAliveComment(Long commentId) {
        PostComment comment = findComment(commentId);
        if (comment.isDeleted()) throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND);
        return comment;
    }

    private PostComment findComment(Long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));
    }
}
