-- The authenticated member profile can omit the role.
ALTER TABLE svc_community.post_like MODIFY COLUMN actor_role VARCHAR(20) NULL;
ALTER TABLE svc_community.comment_like MODIFY COLUMN actor_role VARCHAR(20) NULL;
