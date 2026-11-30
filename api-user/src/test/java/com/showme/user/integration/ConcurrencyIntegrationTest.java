package com.showme.user.integration;

import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.Post;
import com.showme.core.exception.BusinessException;
import com.showme.core.repository.follow.FollowRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.post.PostLikeRepository;
import com.showme.core.repository.post.PostRepository;
import com.showme.user.follow.service.FollowService;
import com.showme.user.post.service.PostService;
import com.showme.user.support.IntegrationTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 같은 요청이 동시에 몰려도(버튼 연타) 정확히 한 건만 반영되고 카운트가 어긋나지 않는지.
 * Phase 7 에서 동시 취소가 500(StaleObjectStateException)을 내던 문제의 회귀 테스트다.
 */
class ConcurrencyIntegrationTest extends IntegrationTestSupport {

    static final int THREADS = 20;

    @Autowired PostService postService;
    @Autowired FollowService followService;
    @Autowired MemberRepository memberRepository;
    @Autowired PostRepository postRepository;
    @Autowired PostLikeRepository likeRepository;
    @Autowired FollowRepository followRepository;

    Long author, fan, postId;

    @BeforeEach
    void setUp() {
        author = saveMember();
        fan = saveMember();
        postId = postRepository.save(Post.builder().memberId(author).content("동시성").build()).getId();
    }

    @Test
    void 동시_좋아요는_한_번만_반영되고_동시_취소도_오류_없이_한_번만_반영된다() throws Exception {
        Result like = runConcurrently(() -> postService.like(fan, postId));
        assertThat(like.success).isEqualTo(1);
        assertThat(like.unexpected).isEmpty();
        assertThat(postRepository.findById(postId).orElseThrow().getLikeCount()).isEqualTo(1);
        assertThat(likeRepository.existsByPostIdAndMemberId(postId, fan)).isTrue();

        Result unlike = runConcurrently(() -> postService.unlike(fan, postId));
        assertThat(unlike.success).isEqualTo(1);
        assertThat(unlike.unexpected).as("BusinessException 외의 예외(500)가 없어야 한다").isEmpty();
        assertThat(postRepository.findById(postId).orElseThrow().getLikeCount()).isZero();
    }

    @Test
    void 동시_팔로우와_언팔로우도_한_번만_반영된다() throws Exception {
        Result follow = runConcurrently(() -> followService.follow(fan, author));
        assertThat(follow.success).isEqualTo(1);
        assertThat(follow.unexpected).isEmpty();
        assertThat(followRepository.countByFollowingId(author)).isEqualTo(1);

        Result unfollow = runConcurrently(() -> followService.unfollow(fan, author));
        assertThat(unfollow.success).isEqualTo(1);
        assertThat(unfollow.unexpected).isEmpty();
        assertThat(followRepository.countByFollowingId(author)).isZero();
    }

    private Long saveMember() {
        String key = UUID.randomUUID().toString().substring(0, 8);
        return memberRepository.save(Member.builder()
                .loginId(key + "@test.com").nickname("u" + key).passwordHash("x").build()).getId();
    }

    private Result runConcurrently(Runnable task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        List<Throwable> unexpected = new CopyOnWriteArrayList<>();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    task.run();
                    success.incrementAndGet();
                } catch (BusinessException expected) {
                    // 중복 요청은 409·400 으로 거절되는 것이 정상
                } catch (Throwable t) {
                    unexpected.add(t);
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) f.get(30, TimeUnit.SECONDS);
        pool.shutdown();
        return new Result(success.get(), unexpected);
    }

    record Result(int success, List<Throwable> unexpected) {
    }
}
