CREATE TABLE notification (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    receiver_id BIGINT      NOT NULL,
    actor_id    BIGINT,
    type        VARCHAR(20) NOT NULL,
    target_id   BIGINT      NOT NULL,
    post_id     BIGINT,
    read_at     DATETIME(6),
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_notification_receiver (receiver_id, id),
    KEY idx_notification_unread (receiver_id, read_at),
    KEY idx_notification_dedupe (receiver_id, actor_id, type, target_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE notification_setting (
    member_id    BIGINT NOT NULL,
    follow_push  BIT(1) NOT NULL DEFAULT 1,
    like_push    BIT(1) NOT NULL DEFAULT 1,
    comment_push BIT(1) NOT NULL DEFAULT 1,
    chat_push    BIT(1) NOT NULL DEFAULT 1,
    notice_push  BIT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE chat_room (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    member_a_id          BIGINT       NOT NULL,
    member_b_id          BIGINT       NOT NULL,
    last_message_id      BIGINT,
    last_message_preview VARCHAR(200),
    last_message_at      DATETIME(6),
    created_at           DATETIME(6)  NOT NULL,
    updated_at           DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_chat_room_pair (member_a_id, member_b_id),
    KEY idx_chat_room_member_b (member_b_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE chat_participant (
    id                   BIGINT NOT NULL AUTO_INCREMENT,
    room_id              BIGINT NOT NULL,
    member_id            BIGINT NOT NULL,
    last_read_message_id BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_chat_participant (room_id, member_id),
    KEY idx_chat_participant_member (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE chat_message (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    room_id    BIGINT        NOT NULL,
    sender_id  BIGINT        NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    KEY idx_chat_message_room (room_id, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE notice_read (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    member_id  BIGINT      NOT NULL,
    notice_id  BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_notice_read (member_id, notice_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE inquiry (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    member_id   BIGINT        NOT NULL,
    category    VARCHAR(10)   NOT NULL,
    title       VARCHAR(100)  NOT NULL,
    content     VARCHAR(2000) NOT NULL,
    status      VARCHAR(10)   NOT NULL DEFAULT 'WAITING',
    answer      VARCHAR(2000),
    answered_by BIGINT,
    answered_at DATETIME(6),
    created_at  DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    KEY idx_inquiry_member (member_id, id),
    KEY idx_inquiry_status (status, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
