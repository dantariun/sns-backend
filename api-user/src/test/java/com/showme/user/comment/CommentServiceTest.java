package com.showme.user.comment;

import com.showme.core.entity.notification.NotificationType;
import com.showme.core.entity.post.PostComment;
import com.showme.core.entity.post.PostVisibility;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.post.CommentLikeRepository;
import com.showme.core.repository.post.PostCommentRepository;
import com.showme.core.repository.post.PostRepository;
import com.showme.core.repository.report.ReportRepository;
import com.showme.user.comment.dto.CommentRequest;
import com.showme.user.comment.repository.CommentQueryRepository;
import com.showme.user.comment.service.CommentService;
import com.showme.user.notification.event.NotificationEvent;
import com.showme.user.post.service.PostAccessPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static com.showme.user.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    static final long POST_OWNER = 1L, COMMENTER = 2L, REPLIER = 3L, POST = 10L;

    @Mock PostCommentRepository commentRepository;
    @Mock CommentLikeRepository commentLikeRepository;
    @Mock PostRepository postRepository;
    @Mock MemberRepository memberRepository;
    @Mock MemberBlockRepository blockRepository;
    @Mock ReportRepository reportRepository;
    @Mock CommentQueryRepository queryRepository;
    @Mock PostAccessPolicy postAccessPolicy;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks CommentService commentService;

    @Test
    void 답글에는_답글을_달_수_없다() {
        given(postAccessPolicy.getViewable(REPLIER, POST)).willReturn(post(POST, POST_OWNER, PostVisibility.PUBLIC));
        given(commentRepository.findById(200L)).willReturn(Optional.of(comment(200L, POST, COMMENTER, 100L)));

        assertError(() -> commentService.create(REPLIER, POST, new CommentRequest("x", 200L)),
                ErrorCode.COMMENT_REPLY_NOT_ALLOWED);
    }

    @Test
    void 다른_게시물의_댓글을_부모로_지정할_수_없다() {
        given(postAccessPolicy.getViewable(REPLIER, POST)).willReturn(post(POST, POST_OWNER, PostVisibility.PUBLIC));
        given(commentRepository.findById(100L)).willReturn(Optional.of(comment(100L, 99L, COMMENTER, null)));

        assertError(() -> commentService.create(REPLIER, POST, new CommentRequest("x", 100L)), ErrorCode.COMMENT_NOT_FOUND);
    }

    @Test
    void 답글은_원_댓글_작성자에게_답글_알림_게시물_작성자에게_댓글_알림을_보낸다() {
        givenReplyTo(COMMENTER);

        commentService.create(REPLIER, POST, new CommentRequest("답글", 100L));

        assertThat(publishedEvents()).containsExactly(
                new NotificationEvent(COMMENTER, REPLIER, NotificationType.REPLY, 300L, POST),
                new NotificationEvent(POST_OWNER, REPLIER, NotificationType.COMMENT, 300L, POST));
    }

    @Test
    void 게시물_작성자의_댓글에_답글을_달면_알림은_한_번만_간다() {
        givenReplyTo(POST_OWNER);

        commentService.create(REPLIER, POST, new CommentRequest("답글", 100L));

        assertThat(publishedEvents()).containsExactly(
                new NotificationEvent(POST_OWNER, REPLIER, NotificationType.REPLY, 300L, POST));
    }

    @Test
    void 게시물_작성자는_남의_댓글도_지울_수_있다() {
        given(commentRepository.findById(100L)).willReturn(Optional.of(comment(100L, POST, COMMENTER, null)));
        given(postRepository.findById(POST)).willReturn(Optional.of(post(POST, POST_OWNER, PostVisibility.PUBLIC)));

        commentService.delete(POST_OWNER, 100L);

        verify(postRepository).addCommentCount(POST, -1);
    }

    @Test
    void 댓글_작성자도_게시물_작성자도_아니면_지울_수_없다() {
        given(commentRepository.findById(100L)).willReturn(Optional.of(comment(100L, POST, COMMENTER, null)));
        given(postRepository.findById(POST)).willReturn(Optional.of(post(POST, POST_OWNER, PostVisibility.PUBLIC)));

        assertError(() -> commentService.delete(REPLIER, 100L), ErrorCode.COMMENT_ACCESS_DENIED);
        verify(postRepository, never()).addCommentCount(any(), anyInt());
    }

    private void givenReplyTo(long parentAuthor) {
        given(postAccessPolicy.getViewable(REPLIER, POST)).willReturn(post(POST, POST_OWNER, PostVisibility.PUBLIC));
        given(commentRepository.findById(100L)).willReturn(Optional.of(comment(100L, POST, parentAuthor, null)));
        given(commentRepository.save(any(PostComment.class))).willAnswer(inv -> {
            PostComment c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 300L);
            return c;
        });
    }

    private java.util.List<Object> publishedEvents() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher, atLeastOnce()).publishEvent(captor.capture());
        return captor.getAllValues();
    }
}
