USE svc_community;

-- Abort before switching versions if the snapshot backfill is incomplete.
DROP TEMPORARY TABLE IF EXISTS verify_post_snapshots;
CREATE TEMPORARY TABLE verify_post_snapshots (
    missing BIGINT NOT NULL CHECK (missing = 0)
);
INSERT INTO verify_post_snapshots SELECT COUNT(*) FROM post WHERE creation_snapshot IS NULL;
DROP TEMPORARY TABLE verify_post_snapshots;

CREATE TABLE IF NOT EXISTS post_view_count (
    post_uuid CHAR(36) NOT NULL PRIMARY KEY,
    view_count BIGINT NOT NULL
) ENGINE=InnoDB;

-- Older installations stored the total on post. Replays preserve the new counter.
SET @copy_counts = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'post' AND column_name = 'view_count'
), 'INSERT INTO post_view_count (post_uuid, view_count)
    SELECT uuid, view_count FROM post WHERE view_count > 1
    ON DUPLICATE KEY UPDATE view_count = post_view_count.view_count', 'DO 0');
PREPARE migration FROM @copy_counts;
EXECUTE migration;
DEALLOCATE PREPARE migration;
