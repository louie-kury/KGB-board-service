USE svc_community;

-- DDL commits separately in MySQL. Resume even if a previous run stopped after ALTER.
SET @ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'post' AND column_name = 'creation_snapshot'
), 'DO 0', 'ALTER TABLE post ADD COLUMN creation_snapshot JSON NULL');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;

UPDATE post p JOIN category c ON c.id = p.category_id
SET p.creation_snapshot = JSON_OBJECT('title', p.title, 'content', p.content, 'category', c.name)
WHERE p.creation_snapshot IS NULL;
