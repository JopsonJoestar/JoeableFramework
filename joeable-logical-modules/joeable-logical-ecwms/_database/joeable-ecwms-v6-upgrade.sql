-- 第五批已安装环境。先备份资源与库存占用表，确认业务停写。新环境直接使用完整建表脚本。
-- 仅扩展占用来源、原位更名网页目录。六张库内表按主脚本中的 CREATE TABLE 定义安装。
DELIMITER $$
CREATE PROCEDURE ecwms_v6_upgrade()
BEGIN
    DECLARE web_id CHAR(32) DEFAULT MD5('SYS_RES_WEB_TREE');
    DECLARE folder_id CHAR(32);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
        AND table_name = 'w_stock_used' AND column_name = 'locner_move_item_id') THEN
        IF EXISTS (SELECT 1 FROM w_stock_used WHERE locout_job_task_item_id IS NULL) THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '存在无出库来源的历史占用，请先核对';
        END IF;
        ALTER TABLE w_stock_used
            ADD COLUMN locner_move_item_id CHAR(32) NULL COMMENT '移仓明细主键' AFTER stock_used_id,
            MODIFY COLUMN out_qty DECIMAL(18,6) NULL COMMENT '累计拣货或移仓转出量',
            ADD UNIQUE KEY uk_stock_used_move_stock (locner_move_item_id, stock_item_id),
            ADD CONSTRAINT chk_stock_used_owner CHECK ((locner_move_item_id IS NULL) <> (locout_job_task_item_id IS NULL));
    END IF;

    START TRANSACTION;
    SELECT sys_res_id INTO folder_id FROM sys_res
    WHERE sys_app_id = web_id AND parent_id = web_id AND route_name = 'Stock' AND route_path = '/stock'
      AND sys_res_type = 'FOLDER' AND sys_res_name IN ('库存管理', '综合查询') AND deleted = 0 FOR UPDATE;
    IF folder_id IS NULL OR (SELECT COUNT(*) FROM sys_res
        WHERE parent_id = folder_id AND sys_app_id = web_id AND route_name = 'StockItem'
          AND route_path = '/stock/item' AND permission = 'Ecwms:Stock:Item:Page' AND deleted = 0) <> 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请核对原库存管理目录和库存查询菜单';
    END IF;
    UPDATE sys_res SET sys_res_name = '综合查询', sort_no = 29, version = version + 1
    WHERE sys_res_id = folder_id AND (sys_res_name <> '综合查询' OR NOT (sort_no <=> 29));
    COMMIT;
END$$
DELIMITER ;
CALL ecwms_v6_upgrade();
DROP PROCEDURE ecwms_v6_upgrade;
