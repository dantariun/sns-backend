package com.showme.core.entity.chat;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 참여자별 읽음 위치. 미읽음 수 = lastReadMessageId 이후 상대가 보낸 메시지 수 */
@Entity
@Table(name = "chat_participant",
        uniqueConstraints = @UniqueConstraint(name = "uk_chat_participant", columnNames = {"room_id", "member_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private long lastReadMessageId = 0L;

    @Builder
    public ChatParticipant(Long roomId, Long memberId) {
        this.roomId = roomId;
        this.memberId = memberId;
    }

    /** 뒤로 되돌리지 않는다 (늦게 도착한 읽음 요청 대비) */
    public void readUpTo(long messageId) {
        if (messageId > lastReadMessageId) lastReadMessageId = messageId;
    }
}
