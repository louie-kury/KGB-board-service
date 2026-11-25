ALTER TABLE svc_community.post_comment
    ADD COLUMN author_profile JSON NULL,
    ADD COLUMN creation_hash CHAR(64) NULL;
