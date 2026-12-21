-- 已安装第七批的环境先核对 Web 目录。原位调整日志排序，不改资源主键、权限或角色关联。
-- 八张费用表从完整脚本的费用管理段安装，费用资源通过资源管理导入。
DELIMITER $$
CREATE PROCEDURE ecwms_v8_upgrade()
BEGIN
    DECLARE web_id CHAR(32) DEFAULT MD5('SYS_RES_WEB_TREE');
    DECLARE folder_id CHAR(32);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;
    SELECT sys_res_id INTO folder_id FROM sys_res
    WHERE sys_app_id = web_id AND parent_id = web_id AND route_name = 'Logging' AND route_path = '/logging'
      AND sys_res_type = 'FOLDER' AND sort_no IN (30, 31) AND deleted = 0 FOR UPDATE;
    IF folder_id IS NULL OR NOT EXISTS (
        SELECT 1 FROM sys_res WHERE sys_app_id = web_id AND parent_id = web_id AND route_name = 'Stock'
          AND route_path = '/stock' AND sys_res_type = 'FOLDER' AND sort_no = 29 AND deleted = 0
    ) OR EXISTS (
        SELECT 1 FROM sys_res WHERE sys_app_id = web_id AND parent_id = web_id AND sort_no IN (30, 31)
          AND sys_res_id <> folder_id AND NOT (route_name <=> 'Cost' AND route_path <=> '/cost' AND sort_no = 30)
          AND deleted = 0
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请先核对综合查询、费用管理及日志管理的目录和排序';
    END IF;
    UPDATE sys_res SET sort_no = 31, version = version + 1 WHERE sys_res_id = folder_id AND sort_no = 30;
    -- 字典增量同步只补缺项。仅修正旧版默认文案，保留人工维护的名称和编码。
    UPDATE sys_dict_item i
    JOIN sys_dict d ON d.sys_dict_id = i.sys_dict_id
    SET i.sys_dict_item_name = '单票数（按作业单）', i.version = i.version + 1
    WHERE d.sys_dict_code = 'COST_BASIS' AND i.sys_dict_item_code = 'ORDER'
      AND i.sys_dict_item_name = '订单数' AND d.deleted = 0 AND i.deleted = 0;
    COMMIT;
END$$
DELIMITER ;
CALL ecwms_v8_upgrade();
DROP PROCEDURE ecwms_v8_upgrade;
