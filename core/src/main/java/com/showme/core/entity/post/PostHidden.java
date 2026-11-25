package com.showme.core.entity.post;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/** '관심 없음' 처리한 게시물 — 추천 피드에서 제외한다 */
@Entity
@Table(name = "post_hidden",
        uniqueConstraints = @UniqueConstraint(name = "uk_post_hidden", columnNames = {"member_id", "post_id"}))
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostHidden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "post_id", nullable = false)
    private Long postId;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public PostHidden(Long memberId, Long postId) {
        this.memberId = memberId;
        this.postId = postId;
    }
}
