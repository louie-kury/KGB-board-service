CREATE TABLE IF NOT EXISTS post_attachment_cleanup (
    post_uuid VARCHAR(36) PRIMARY KEY,
    author_uuid VARCHAR(36) NOT NULL,
    next_attempt_at TIMESTAMP(6) NOT NULL,
    INDEX ix_post_attachment_cleanup_due (next_attempt_at)
);
