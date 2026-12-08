USE svc_community;

ALTER TABLE post
    DROP FOREIGN KEY fk_post_category_uuid,
    DROP INDEX idx_post_category_created,
    DROP COLUMN category_uuid;

DROP TABLE category;
