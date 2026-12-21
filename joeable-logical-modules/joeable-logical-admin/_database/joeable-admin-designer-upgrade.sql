CREATE TABLE `sys_report` (
    `sys_report_id` char(32) NOT NULL COMMENT '报表主键',
    `report_code` varchar(50) NULL COMMENT '报表编码',
    `report_name` varchar(100) NULL COMMENT '报表名称',
    `report_desc` varchar(500) NULL DEFAULT NULL COMMENT '报表说明',
    `thumbnail_file_id` char(32) NULL DEFAULT NULL COMMENT '缩略图文件主键',
    `disabled` bit(1) NULL DEFAULT b'0' COMMENT '是否停用',
    `schema_version` int NULL DEFAULT 1 COMMENT '模板格式版本',
    `create_id` char(32) NULL DEFAULT NULL COMMENT '创建人主键',
    `create_time` datetime(3) NULL DEFAULT NULL COMMENT '创建时间',
    `update_id` char(32) NULL DEFAULT NULL COMMENT '修改人主键',
    `update_time` datetime(3) NULL DEFAULT NULL COMMENT '修改时间',
    `version` bigint NULL DEFAULT 0 COMMENT '乐观锁版本号，主表用于整个模板聚合',
    `deleted` bit(1) NULL DEFAULT b'0' COMMENT '逻辑删除',
    PRIMARY KEY (`sys_report_id`) USING BTREE,
    UNIQUE KEY `uk_sys_report_code_deleted` (`report_code`, `deleted`) USING BTREE,
    KEY `idx_sys_report_deleted_update` (`deleted`, `update_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='[设计中心] 报表模板' ROW_FORMAT=DYNAMIC;

CREATE TABLE `sys_report_sheet` (
    `sys_report_sheet_id` char(32) NOT NULL COMMENT 'Sheet 主键',
    `sys_report_id` char(32) NULL DEFAULT NULL COMMENT '报表主键',
    `sheet_name` varchar(100) NULL COMMENT 'Sheet 名称',
    `sort_no` int NULL DEFAULT 0 COMMENT '顺序',
    `design_json` json NULL COMMENT 'Sheet 设计定义，不含运行数据',
    `create_id` char(32) NULL DEFAULT NULL COMMENT '创建人主键',
    `create_time` datetime(3) NULL DEFAULT NULL COMMENT '创建时间',
    `update_id` char(32) NULL DEFAULT NULL COMMENT '修改人主键',
    `update_time` datetime(3) NULL DEFAULT NULL COMMENT '修改时间',
    `version` bigint NULL DEFAULT 0 COMMENT '乐观锁版本号，主表用于整个模板聚合',
    `deleted` bit(1) NULL DEFAULT b'0' COMMENT '逻辑删除',
    PRIMARY KEY (`sys_report_sheet_id`) USING BTREE,
    KEY `idx_sys_report_sheet_owner_deleted` (`sys_report_id`, `deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='[设计中心] 报表 Sheet' ROW_FORMAT=DYNAMIC;

CREATE TABLE `sys_report_dataset` (
    `sys_report_dataset_id` char(32) NOT NULL COMMENT '数据集主键',
    `sys_report_id` char(32) NULL DEFAULT NULL COMMENT '报表主键',
    `dataset_code` varchar(50) NULL COMMENT '数据集编码',
    `dataset_name` varchar(100) NULL COMMENT '数据集名称',
    `provider_code` varchar(100) NULL COMMENT '注册数据提供器编码',
    `config_json` json NULL COMMENT '受控配置',
    `sort_no` int NULL DEFAULT 0 COMMENT '顺序',
    `create_id` char(32) NULL DEFAULT NULL COMMENT '创建人主键',
    `create_time` datetime(3) NULL DEFAULT NULL COMMENT '创建时间',
    `update_id` char(32) NULL DEFAULT NULL COMMENT '修改人主键',
    `update_time` datetime(3) NULL DEFAULT NULL COMMENT '修改时间',
    `version` bigint NULL DEFAULT 0 COMMENT '乐观锁版本号，主表用于整个模板聚合',
    `deleted` bit(1) NULL DEFAULT b'0' COMMENT '逻辑删除',
    PRIMARY KEY (`sys_report_dataset_id`) USING BTREE,
    KEY `idx_sys_report_dataset_owner_deleted` (`sys_report_id`, `deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='[设计中心] 报表数据集' ROW_FORMAT=DYNAMIC;

CREATE TABLE `sys_report_dataset_field` (
    `sys_report_dataset_field_id` char(32) NOT NULL COMMENT '字段主键',
    `sys_report_dataset_id` char(32) NULL DEFAULT NULL COMMENT '数据集主键',
    `field_code` varchar(50) NULL COMMENT '字段编码',
    `field_name` varchar(100) NULL COMMENT '字段名称',
    `data_type` varchar(20) NULL COMMENT '数据类型：STRING/INTEGER/DECIMAL/BOOLEAN/DATE/DATETIME',
    `format_json` json NULL COMMENT '默认格式',
    `sort_no` int NULL DEFAULT 0 COMMENT '顺序',
    `create_id` char(32) NULL DEFAULT NULL COMMENT '创建人主键',
    `create_time` datetime(3) NULL DEFAULT NULL COMMENT '创建时间',
    `update_id` char(32) NULL DEFAULT NULL COMMENT '修改人主键',
    `update_time` datetime(3) NULL DEFAULT NULL COMMENT '修改时间',
    `version` bigint NULL DEFAULT 0 COMMENT '乐观锁版本号，主表用于整个模板聚合',
    `deleted` bit(1) NULL DEFAULT b'0' COMMENT '逻辑删除',
    PRIMARY KEY (`sys_report_dataset_field_id`) USING BTREE,
    KEY `idx_sys_report_dataset_field_owner_deleted` (`sys_report_dataset_id`, `deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='[设计中心] 报表字段' ROW_FORMAT=DYNAMIC;

CREATE TABLE `sys_report_dataset_param` (
    `sys_report_dataset_param_id` char(32) NOT NULL COMMENT '参数主键',
    `sys_report_dataset_id` char(32) NULL DEFAULT NULL COMMENT '数据集主键',
    `param_code` varchar(50) NULL COMMENT '参数编码',
    `param_name` varchar(100) NULL COMMENT '参数名称',
    `data_type` varchar(20) NULL COMMENT '数据类型：STRING/INTEGER/DECIMAL/BOOLEAN/DATE/DATETIME/STRING_ARRAY/DECIMAL_ARRAY',
    `default_value` json NULL COMMENT '参数默认值 JSON 标量',
    `required` bit(1) NULL DEFAULT b'0' COMMENT '是否必填',
    `query_visible` bit(1) NULL DEFAULT b'0' COMMENT '是否显示查询控件',
    `control_type` varchar(30) NULL COMMENT '查询控件类型',
    `control_json` json NULL COMMENT '查询控件配置',
    `sort_no` int NULL DEFAULT 0 COMMENT '顺序',
    `create_id` char(32) NULL DEFAULT NULL COMMENT '创建人主键',
    `create_time` datetime(3) NULL DEFAULT NULL COMMENT '创建时间',
    `update_id` char(32) NULL DEFAULT NULL COMMENT '修改人主键',
    `update_time` datetime(3) NULL DEFAULT NULL COMMENT '修改时间',
    `version` bigint NULL DEFAULT 0 COMMENT '乐观锁版本号，主表用于整个模板聚合',
    `deleted` bit(1) NULL DEFAULT b'0' COMMENT '逻辑删除',
    PRIMARY KEY (`sys_report_dataset_param_id`) USING BTREE,
    KEY `idx_sys_report_dataset_param_owner_deleted` (`sys_report_dataset_id`, `deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='[设计中心] 报表参数' ROW_FORMAT=DYNAMIC;

CREATE TABLE `sys_report_link` (
    `sys_report_link_id` char(32) NOT NULL COMMENT '关联主键',
    `sys_report_id` char(32) NULL DEFAULT NULL COMMENT '报表主键',
    `sys_report_sheet_id` char(32) NULL DEFAULT NULL COMMENT 'Sheet 主键',
    `link_name` varchar(100) NULL COMMENT '关联名称',
    `link_type` varchar(30) NULL COMMENT '关联类型：DATASET_RELATION/REPORT_DRILL/URL',
    `source_key` varchar(100) NULL DEFAULT NULL COMMENT '来源单元格或图层稳定标识',
    `config_json` json NULL COMMENT '受控配置',
    `create_id` char(32) NULL DEFAULT NULL COMMENT '创建人主键',
    `create_time` datetime(3) NULL DEFAULT NULL COMMENT '创建时间',
    `update_id` char(32) NULL DEFAULT NULL COMMENT '修改人主键',
    `update_time` datetime(3) NULL DEFAULT NULL COMMENT '修改时间',
    `version` bigint NULL DEFAULT 0 COMMENT '乐观锁版本号，主表用于整个模板聚合',
    `deleted` bit(1) NULL DEFAULT b'0' COMMENT '逻辑删除',
    PRIMARY KEY (`sys_report_link_id`) USING BTREE,
    KEY `idx_sys_report_link_owner_deleted` (`sys_report_id`, `deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='[设计中心] 报表关联' ROW_FORMAT=DYNAMIC;
