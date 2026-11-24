-- Apply once to an existing community database before deploying the posts API.
ALTER TABLE svc_community.post ADD COLUMN author_profile JSON NULL;
