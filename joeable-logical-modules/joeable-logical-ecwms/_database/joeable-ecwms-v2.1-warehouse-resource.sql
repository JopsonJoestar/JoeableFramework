-- ECWMS V2.1 已有网页资源升级。先备份 sys_res、sys_role_auth，暂停资源维护，在选定的应用库执行。
-- 新环境直接导入基础资料资源。升级不会新增授权，不改角色关联或替换主键。
DELIMITER $$
CREATE PROCEDURE ecwms_v21_merge_ware_bin()
upgrade: BEGIN
    DECLARE web_id CHAR(32) DEFAULT MD5('SYS_RES_WEB_TREE');
    DECLARE folder_id CHAR(32);
    DECLARE warehouse_id CHAR(32);
    DECLARE bin_id CHAR(32);
    DECLARE kind VARCHAR(10);
    DECLARE parent CHAR(32);
    DECLARE child_count INT;
    DECLARE target_count INT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;
    SELECT sys_res_id INTO folder_id FROM sys_res
    WHERE sys_app_id = web_id AND parent_id = web_id AND route_name = 'BaseData'
      AND sys_res_type = 'FOLDER' AND deleted = 0 FOR UPDATE;
    SELECT sys_res_id INTO warehouse_id FROM sys_res
    WHERE sys_app_id = web_id AND parent_id = folder_id AND route_name = 'Warehouse'
      AND sys_res_type = 'MENU' AND permission = 'Ecwms:BaseData:Warehouse:Page'
      AND deleted = 0 FOR UPDATE;
    SELECT sys_res_id, sys_res_type, parent_id INTO bin_id, kind, parent FROM sys_res
    WHERE sys_app_id = web_id AND permission = 'Ecwms:BaseData:WareBin:Page' AND deleted = 0 FOR UPDATE;
    IF folder_id IS NULL OR warehouse_id IS NULL OR bin_id IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '未找到完整的基础资料、仓库管理及库区库位资源';
    END IF;

    SELECT COUNT(*) INTO child_count FROM sys_res WHERE parent_id = bin_id AND deleted = 0 FOR UPDATE;
    SELECT COUNT(*) INTO target_count FROM sys_res
    WHERE sys_app_id = web_id AND sys_res_type = 'BUTTON' AND deleted = 0
      AND parent_id = IF(kind = 'BUTTON', warehouse_id, bin_id)
      AND permission IN (
          'Ecwms:BaseData:WareBin:GetById',
          'Ecwms:BaseData:WareBin:Create',
          'Ecwms:BaseData:WareBin:UpdateById',
          'Ecwms:BaseData:WareBin:Enabled',
          'Ecwms:BaseData:WareBin:DeleteById',
          'Ecwms:BaseData:WareBin:BatchCreate',
          'Ecwms:BaseData:WareBin:BatchUpdate',
          'Ecwms:BaseData:WareZone:Page',
          'Ecwms:BaseData:WareZone:GetById',
          'Ecwms:BaseData:WareZone:Create',
          'Ecwms:BaseData:WareZone:UpdateById',
          'Ecwms:BaseData:WareZone:Enabled',
          'Ecwms:BaseData:WareZone:DeleteById',
          'Ecwms:BaseData:WareBin:Options',
          'Ecwms:BaseData:WareZone:Options',
          'Ecwms:BaseData:WareBin:Capacity'
      ) FOR UPDATE;
    IF target_count <> 16 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '库区库位操作权限不完整或归属不正确';
    END IF;
    IF kind = 'BUTTON' AND parent = warehouse_id AND child_count = 0 AND EXISTS (
        SELECT 1 FROM sys_res WHERE sys_res_id = bin_id AND route_name IS NULL
          AND route_path IS NULL AND component IS NULL AND route_meta IS NULL
    ) THEN
        COMMIT;
        LEAVE upgrade;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM sys_res WHERE sys_res_id = bin_id AND route_name = 'WareBin'
          AND route_path = '/basedata/ware-bin' AND component = '/basedata/ware-bin/index'
          AND sys_res_type = 'MENU' AND parent_id = folder_id AND enabled = 1
    ) OR child_count <> 16 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '库区库位菜单层级、路由、启用状态或子项异常，请先核对';
    END IF;

    UPDATE sys_res SET parent_id = warehouse_id, sort_no = sort_no + 80,
        update_time = CURRENT_TIMESTAMP(3), version = version + 1
    WHERE sys_app_id = web_id AND parent_id = bin_id AND deleted = 0 AND sys_res_type = 'BUTTON';
    IF ROW_COUNT() <> 16 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '库区库位操作迁移数量异常';
    END IF;
    UPDATE sys_res SET parent_id = warehouse_id, sys_res_type = 'BUTTON', sort_no = 80,
        route_name = NULL, route_path = NULL, component = NULL, route_meta = NULL,
        update_time = CURRENT_TIMESTAMP(3), version = version + 1
    WHERE sys_res_id = bin_id AND sys_res_type = 'MENU' AND deleted = 0;
    IF ROW_COUNT() <> 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '库区库位入口转换失败';
    END IF;
    COMMIT;
END$$
DELIMITER ;
CALL ecwms_v21_merge_ware_bin();
DROP PROCEDURE ecwms_v21_merge_ware_bin;
