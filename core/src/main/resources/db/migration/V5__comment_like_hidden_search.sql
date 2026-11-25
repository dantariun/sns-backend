CREATE TABLE comment_like (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    comment_id BIGINT      NOT NULL,
    member_id  BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_comment_like (comment_id, member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE post_hidden (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    member_id  BIGINT      NOT NULL,
    post_id    BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_post_hidden (member_id, post_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE search_log (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    member_id  BIGINT       NOT NULL,
    keyword    VARCHAR(100) NOT NULL,
    hidden_at  DATETIME(6),
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_search_log_member (member_id, id),
    KEY idx_search_log_created (created_at, keyword)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 피드·검색 조회 경로 인덱스
CREATE INDEX idx_post_feed ON post (deleted_at, blinded, visibility, id);
CREATE INDEX idx_post_comment_parent ON post_comment (parent_id, id);
CREATE INDEX idx_post_like_member ON post_like (member_id, created_at);
