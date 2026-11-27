package com.showme.core.entity.chat;

import com.showme.core.entity.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 1:1 채팅방. 두 회원 쌍당 하나만 존재하도록 (작은 id, 큰 id) 순으로 저장한다 */
@Entity
@Table(name = "chat_room",
        uniqueConstraints = @UniqueConstraint(name = "uk_chat_room_pair", columnNames = {"member_a_id", "member_b_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatRoom extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_a_id", nullable = false)
    private Long memberAId;

    @Column(name = "member_b_id", nullable = false)
    private Long memberBId;

    private Long lastMessageId;

    @Column(length = 200)
    private String lastMessagePreview;

    private LocalDateTime lastMessageAt;

    public static ChatRoom between(Long x, Long y) {
        ChatRoom room = new ChatRoom();
        room.memberAId = Math.min(x, y);
        room.memberBId = Math.max(x, y);
        return room;
    }

    public boolean hasMember(Long memberId) {
        return memberAId.equals(memberId) || memberBId.equals(memberId);
    }

    public Long partnerOf(Long memberId) {
        return memberAId.equals(memberId) ? memberBId : memberAId;
    }

    public void updateLastMessage(ChatMessage message) {
        this.lastMessageId = message.getId();
        String content = message.getContent();
        this.lastMessagePreview = content.length() > 200 ? content.substring(0, 200) : content;
        this.lastMessageAt = message.getCreatedAt();
    }
}
