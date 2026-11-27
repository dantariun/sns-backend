package com.showme.core.entity.notification;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 푸시 수신 설정. 앱 내 알림 목록에는 설정과 관계없이 쌓인다. 행이 없으면 모두 켜진 것으로 본다 */
@Entity
@Table(name = "notification_setting")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationSetting {

    @Id
    private Long memberId;

    @Column(nullable = false)
    private boolean followPush = true;

    @Column(nullable = false)
    private boolean likePush = true;

    @Column(nullable = false)
    private boolean commentPush = true;

    @Column(nullable = false)
    private boolean chatPush = true;

    @Column(nullable = false)
    private boolean noticePush = true;

    public static NotificationSetting defaultsFor(Long memberId) {
        NotificationSetting s = new NotificationSetting();
        s.memberId = memberId;
        return s;
    }

    public void update(boolean follow, boolean like, boolean comment, boolean chat, boolean notice) {
        this.followPush = follow;
        this.likePush = like;
        this.commentPush = comment;
        this.chatPush = chat;
        this.noticePush = notice;
    }

    public boolean allowsPush(NotificationType type) {
        return switch (type) {
            case FOLLOW -> followPush;
            case POST_LIKE, COMMENT_LIKE -> likePush;
            case COMMENT, REPLY -> commentPush;
            case INQUIRY_ANSWERED -> noticePush;
        };
    }
}
