package com.showme.user.post;

import com.showme.core.entity.notification.NotificationType;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostVisibility;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.post.*;
import com.showme.core.repository.report.ReportRepository;
import com.showme.user.file.storage.FileStorage;
import com.showme.user.member.service.UserMemberService;
import com.showme.user.notification.event.NotificationEvent;
import com.showme.user.post.dto.PostRequest;
import com.showme.user.post.repository.PostQueryRepository;
import com.showme.user.post.service.PostAccessPolicy;
import com.showme.user.post.service.PostAssembler;
import com.showme.user.post.service.PostService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.stream.IntStream;

import static com.showme.user.support.Fixtures.assertError;
import static com.showme.user.support.Fixtures.post;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    static final long ME = 1L, AUTHOR = 2L, POST = 10L;

    @Mock PostRepository postRepository;
    @Mock PostLikeRepository likeRepository;
    @Mock PostBookmarkRepository bookmarkRepository;
    @Mock PostHiddenRepository hiddenRepository;
    @Mock ReportRepository reportRepository;
    @Mock PostQueryRepository queryRepository;
    @Mock PostAccessPolicy accessPolicy;
    @Mock PostAssembler assembler;
    @Mock FileStorage fileStorage;
    @Mock UserMemberService memberService;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks PostService postService;

    @Test
    void 본문의_해시태그와_입력_태그를_합치고_중복과_샵을_제거한다() {
        given(postRepository.save(any(Post.class))).willAnswer(inv -> {
            Post p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", POST);
            return p;
        });

        postService.create(ME, new PostRequest("제주 #여행 #바다 #여행", null, null, List.of("#제주", "여행", " ")));

        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).save(saved.capture());
        assertThat(saved.getValue().getTags()).containsExactly("제주", "여행", "바다");
        assertThat(saved.getValue().getVisibility()).isEqualTo(PostVisibility.PUBLIC);
    }

    @Test
    void 태그는_본문_해시태그를_포함해_10개까지다() {
        String content = String.join(" ", IntStream.range(0, 11).mapToObj(i -> "#t" + i).toList());
        assertError(() -> postService.create(ME, new PostRequest(content, null, null, null)), ErrorCode.INVALID_INPUT);
    }

    @Test
    void 본문도_미디어도_없으면_작성할_수_없다() {
        assertError(() -> postService.create(ME, new PostRequest("   ", null, List.of(), null)), ErrorCode.INVALID_INPUT);
    }

    @Test
    void 직접_업로드하지_않은_미디어_URL은_거부한다() {
        given(fileStorage.isOwnedUrl("https://evil.example/a.png")).willReturn(false);

        assertError(() -> postService.create(ME, new PostRequest("x", null, List.of("https://evil.example/a.png"), null)),
                ErrorCode.INVALID_MEDIA_URL);
        verify(postRepository, never()).save(any());
    }

    @Test
    void 좋아요하면_카운트를_올리고_작성자에게_알림_이벤트를_발행한다() {
        given(accessPolicy.getViewable(ME, POST)).willReturn(post(POST, AUTHOR, PostVisibility.PUBLIC));

        postService.like(ME, POST);

        verify(postRepository).addLikeCount(POST, 1);
        ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue()).isEqualTo(new NotificationEvent(AUTHOR, ME, NotificationType.POST_LIKE, POST, POST));
    }

    @Test
    void 이미_좋아요한_글은_다시_좋아요할_수_없다() {
        given(accessPolicy.getViewable(ME, POST)).willReturn(post(POST, AUTHOR, PostVisibility.PUBLIC));
        given(likeRepository.existsByPostIdAndMemberId(POST, ME)).willReturn(true);

        assertError(() -> postService.like(ME, POST), ErrorCode.ALREADY_LIKED);
        verify(postRepository, never()).addLikeCount(any(), anyInt());
    }

    @Test
    void 좋아요_취소는_실제로_지운_행이_있을_때만_카운트를_내린다() {
        given(likeRepository.deleteByPostIdAndMemberId(POST, ME)).willReturn(0);

        assertError(() -> postService.unlike(ME, POST), ErrorCode.NOT_LIKED);
        verify(postRepository, never()).addLikeCount(any(), anyInt());
    }

    @Test
    void 자기_글은_신고할_수_없다() {
        given(accessPolicy.getViewable(ME, POST)).willReturn(post(POST, ME, PostVisibility.PUBLIC));
        assertError(() -> postService.report(ME, POST, "사유"), ErrorCode.CANNOT_REPORT_OWN_CONTENT);
    }
}
