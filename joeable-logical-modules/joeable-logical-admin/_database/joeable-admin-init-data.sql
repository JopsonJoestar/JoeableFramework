SET NAMES utf8mb4;

-- 仅用于本地开发。先执行 joeable-admin-schema.sql，正式部署请自行配置管理员。
-- 检查当前库的所有业务表，包括逻辑删除记录。表统计行数可能不准确，逐表判断是否有数据。
SET @previous_concat_limit = @@SESSION.group_concat_max_len;
SET SESSION group_concat_max_len = @@max_allowed_packet;
SELECT CONCAT('SET @init_empty = ', GROUP_CONCAT(
    CONCAT('NOT EXISTS (SELECT 1 FROM `', REPLACE(table_name, '`', '``'), '`)')
    ORDER BY table_name SEPARATOR ' AND '
)) INTO @check_empty_sql
FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE';
SET SESSION group_concat_max_len = @previous_concat_limit;

-- 在同一事务内判断空库并写入，避免并发初始化重复创建管理员。
SET TRANSACTION ISOLATION LEVEL SERIALIZABLE;
START TRANSACTION;
PREPARE check_empty FROM @check_empty_sql;
EXECUTE check_empty;
DEALLOCATE PREPARE check_empty;

SET @org_id = REPLACE(UUID(), '-', '');
SET @role_id = REPLACE(UUID(), '-', '');
SET @user_id = REPLACE(UUID(), '-', '');
SET @created_at = UTC_TIMESTAMP(3);

INSERT INTO sys_org (sys_org_id, parent_id, sys_org_code, sys_org_name, sys_org_type, create_id, create_time)
SELECT @org_id, NULL, '001', '总组织', 'C', @user_id, @created_at
WHERE @init_empty;

INSERT INTO sys_role (sys_role_id, parent_id, sys_role_code, sys_role_name, create_id, create_time)
SELECT @role_id, NULL, '001', '超级管理员', @user_id, @created_at
WHERE @init_empty;

INSERT INTO sys_user (sys_user_id, sys_user_code, sys_user_name, sys_user_pwd, create_id, create_time)
SELECT @user_id, 'joeable', '超级管理员',
       '{bcrypt}$2a$10$9Nb99e5q0Co0fLWKrYXU1uPQkdDzUbNHX4bJAPu8bJM6RLunh/NNS', @user_id, @created_at
WHERE @init_empty;

INSERT INTO sys_rights (sys_rights_id, sys_user_id, sys_org_id, sys_role_id, data_scope, create_id, create_time)
SELECT REPLACE(UUID(), '-', ''), @user_id, @org_id, @role_id, '9', @user_id, @created_at
WHERE @init_empty;

COMMIT;
