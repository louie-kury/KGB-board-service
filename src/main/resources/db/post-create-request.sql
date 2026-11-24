-- Apply to the community database with the same migration account that owns post.
CREATE TABLE IF NOT EXISTS post_create_request (
    author_uuid CHAR(36) NOT NULL,
    key_hash CHAR(64) NOT NULL,
    input_hash CHAR(64) NOT NULL,
    post_uuid CHAR(36),
    created_at DATETIME,
    category_name VARCHAR(100),
    author_nickname TEXT,
    profile_media TEXT,
    PRIMARY KEY (author_uuid, key_hash)
) ENGINE=InnoDB;
