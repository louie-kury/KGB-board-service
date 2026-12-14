-- MySQL 8. 두 서비스 업데이트 전에 적용하며 기존 닉네임과 프로필 값을 보존한다.
USE svc_community;

SET @profile_columns = (
    SELECT CONCAT_WS(', ',
        IF(COUNT(CASE WHEN column_name = 'profile_media_id' THEN 1 END) = 0,
           'ADD COLUMN profile_media_id CHAR(36) NULL', NULL),
        IF(COUNT(CASE WHEN column_name = 'profile_updated_at' THEN 1 END) = 0,
           'ADD COLUMN profile_updated_at DATETIME(3) NULL', NULL),
        IF(COUNT(CASE WHEN column_name = 'withdrawn' THEN 1 END) = 0,
           'ADD COLUMN withdrawn BOOLEAN NOT NULL DEFAULT FALSE', NULL))
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'member_nickname'
);
SET @profile_sql = IF(@profile_columns = '', 'SELECT 1',
    CONCAT('ALTER TABLE member_nickname ', @profile_columns));
PREPARE profile_migration FROM @profile_sql;
EXECUTE profile_migration;
DEALLOCATE PREPARE profile_migration;
