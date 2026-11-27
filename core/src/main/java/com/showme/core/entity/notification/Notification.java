package com.showme.core.entity.notification;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/** 알림 목록 1건. 문구는 저장하지 않고 조회 시점의 닉네임으로 만든다 (닉네임 변경 반영) */
@Entity
@Table(name = "notification")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long receiverId;

    /** 시스템 알림(문의 답변 등)은 null */
    private Long actorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationType type;

    @Column(nullable = false)
    private Long targetId;

    /** 댓글 계열 알림에서 이동할 게시물 */
    private Long postId;

    private LocalDateTime readAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public Notification(Long receiverId, Long actorId, NotificationType type, Long targetId, Long postId) {
        this.receiverId = receiverId;
        this.actorId = actorId;
        this.type = type;
        this.targetId = targetId;
        this.postId = postId;
    }

    public boolean isRead() { return readAt != null; }

    public void read() {
        if (readAt == null) readAt = LocalDateTime.now();
    }
}
