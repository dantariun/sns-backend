CREATE TABLE member_refresh_token (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    member_id  BIGINT       NOT NULL,
    token      VARCHAR(500) NOT NULL,
    expires_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_member_refresh_token_token (token),
    KEY idx_member_refresh_token_member_id (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE sms_verification (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    phone_no    VARCHAR(20) NOT NULL,
    code        VARCHAR(6)  NOT NULL,
    expires_at  DATETIME(6) NOT NULL,
    verified_at DATETIME(6),
    consumed_at DATETIME(6),
    fail_count  INT         NOT NULL DEFAULT 0,
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_sms_verification_phone_no (phone_no, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE member_block (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    blocker_id BIGINT      NOT NULL,
    blocked_id BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_member_block_pair (blocker_id, blocked_id),
    KEY idx_member_block_blocked_id (blocked_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE post_bookmark (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    post_id    BIGINT      NOT NULL,
    member_id  BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_post_bookmark (post_id, member_id),
    KEY idx_post_bookmark_member_id (member_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX idx_member_phone_no ON member (phone_no);
CREATE UNIQUE INDEX uk_member_nickname ON member (nickname);
