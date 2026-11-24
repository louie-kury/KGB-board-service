CREATE TABLE svc_community.reaction_request (
    reaction_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    request_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    batch_id CHAR(36) CHARACTER SET ascii NOT NULL,
    PRIMARY KEY (reaction_key, request_id),
    KEY idx_reaction_request_batch (batch_id)
) ENGINE=InnoDB;
