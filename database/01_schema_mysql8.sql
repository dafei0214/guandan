-- ============================================================================
-- 智弈掼蛋竞技平台 - MySQL 8.0+ 完整数据库建表脚本 (共27张核心表)
-- 遵循微信绿色智力竞技合规原则：仅含竞技积分、段位、会员基地次卡、课程与赛事
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `guandan_platform` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `guandan_platform`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 系统用户表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号',
  `password` VARCHAR(128) NOT NULL COMMENT '加密密码(BCrypt)',
  `nickname` VARCHAR(64) NOT NULL COMMENT '选手昵称/姓名',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像URL(MinIO)',
  `gender` TINYINT DEFAULT 0 COMMENT '性别:0未知 1男 2女',
  `dan_level` INT DEFAULT 1 COMMENT '竞技段位数值(1-10)',
  `dan_name` VARCHAR(32) DEFAULT '业余一段' COMMENT '段位称号',
  `total_points` INT DEFAULT 100 COMMENT '累计竞技积分',
  `member_card_type` VARCHAR(20) DEFAULT 'NONE' COMMENT '会员卡类型: NONE/CARD_211/CARD_985',
  `member_expire_time` DATETIME DEFAULT NULL COMMENT '会员到期时间',
  `invite_code` VARCHAR(32) DEFAULT NULL COMMENT '专属邀请码',
  `invited_by` BIGINT UNSIGNED DEFAULT NULL COMMENT '邀请人用户ID',
  `status` TINYINT DEFAULT 1 COMMENT '状态: 1正常 0停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除:0否 1是',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交/创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_invite_code` (`invite_code`),
  KEY `idx_rank_points` (`dan_level` DESC, `total_points` DESC),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户与选手档案表';

-- ----------------------------
-- 2. 系统角色表
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code` VARCHAR(64) NOT NULL COMMENT '角色编码',
  `role_name` VARCHAR(64) NOT NULL COMMENT '角色名称',
  `description` VARCHAR(255) DEFAULT NULL COMMENT '角色描述',
  `sort_order` INT DEFAULT 0 COMMENT '显示排序',
  `status` TINYINT DEFAULT 1 COMMENT '状态: 1启用 0停用',
  `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色管理表';

-- ----------------------------
-- 3. 菜单与按钮权限表 (严格两级页面菜单 + 按钮权限节点)
-- ----------------------------
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '菜单/按钮ID',
  `parent_id` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父节点ID(0为一级不可选目录)',
  `menu_name` VARCHAR(64) NOT NULL COMMENT '名称',
  `menu_type` CHAR(1) NOT NULL COMMENT '类型: D一级目录(不可选) M二级页面 B按钮权限',
  `path` VARCHAR(128) DEFAULT NULL COMMENT '前端路由路径',
  `component` VARCHAR(128) DEFAULT NULL COMMENT '前端组件路径',
  `perm_code` VARCHAR(100) DEFAULT NULL COMMENT '权限标识符',
  `icon` VARCHAR(64) DEFAULT NULL COMMENT '图标名',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `visible` TINYINT DEFAULT 1 COMMENT '是否可见:1显示 0隐藏',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1正常 0停用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_parent_sort` (`parent_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜单与页面按钮权限配置表';

-- ----------------------------
-- 4. 用户角色关联表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `role_id` BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户与角色关联表';

-- ----------------------------
-- 5. 角色菜单按钮权限关联表
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `role_id` BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
  `menu_id` BIGINT UNSIGNED NOT NULL COMMENT '菜单/按钮ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色与页面/按钮权限关联表';

-- ----------------------------
-- 6. 字典类型表
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict_type`;
CREATE TABLE `sys_dict_type` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '字典类型ID',
  `dict_name` VARCHAR(100) NOT NULL COMMENT '字典名称',
  `dict_type` VARCHAR(100) NOT NULL COMMENT '字典编码',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1正常 0停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_type` (`dict_type`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据字典类型表';

-- ----------------------------
-- 7. 字典数据项表
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict_data`;
CREATE TABLE `sys_dict_data` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '字典项ID',
  `dict_type` VARCHAR(100) NOT NULL COMMENT '所属字典编码',
  `dict_label` VARCHAR(100) NOT NULL COMMENT '展示标签',
  `dict_value` VARCHAR(100) NOT NULL COMMENT '字典键值',
  `css_class` VARCHAR(64) DEFAULT 'info' COMMENT '标签样式(primary/success/warning/danger/info)',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1正常 0停用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_dict_type` (`dict_type`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据字典项表';

-- ----------------------------
-- 8. 系统参数配置表
-- ----------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '参数ID',
  `config_name` VARCHAR(100) NOT NULL COMMENT '参数名称',
  `config_key` VARCHAR(100) NOT NULL COMMENT '参数键名',
  `config_value` VARCHAR(500) NOT NULL COMMENT '参数键值',
  `config_group` VARCHAR(64) DEFAULT 'SYSTEM' COMMENT '参数分组',
  `built_in` TINYINT DEFAULT 1 COMMENT '是否系统预置:1是 0否',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '参数说明',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统预置参数配置表';

-- ----------------------------
-- 9. 登录日志表
-- ----------------------------
DROP TABLE IF EXISTS `sys_login_log`;
CREATE TABLE `sys_login_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号',
  `ip_addr` VARCHAR(64) DEFAULT NULL COMMENT '登录IP',
  `location` VARCHAR(128) DEFAULT '内网/本地' COMMENT '登录地点',
  `browser` VARCHAR(64) DEFAULT NULL COMMENT '浏览器',
  `os` VARCHAR(64) DEFAULT NULL COMMENT '操作系统',
  `status` TINYINT DEFAULT 1 COMMENT '登录结果:1成功 0失败',
  `message` VARCHAR(255) DEFAULT NULL COMMENT '友好提示信息',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC),
  KEY `idx_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统登录日志表';

-- ----------------------------
-- 10. 操作日志表
-- ----------------------------
DROP TABLE IF EXISTS `sys_oper_log`;
CREATE TABLE `sys_oper_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `module` VARCHAR(64) NOT NULL COMMENT '所属模块',
  `business_type` VARCHAR(32) NOT NULL COMMENT '操作类型(新增/修改/删除/审核/导入/导出/核销/清空)',
  `oper_name` VARCHAR(64) DEFAULT NULL COMMENT '操作人账号',
  `request_method` VARCHAR(16) DEFAULT NULL COMMENT 'HTTP方法',
  `request_url` VARCHAR(255) DEFAULT NULL COMMENT '请求URL',
  `ip_addr` VARCHAR(64) DEFAULT NULL COMMENT '客户端IP',
  `request_params` TEXT COMMENT '请求摘要参数',
  `summary` VARCHAR(255) DEFAULT NULL COMMENT '友好业务描述',
  `cost_ms` BIGINT DEFAULT 0 COMMENT '执行耗时(ms)',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1成功 0失败',
  `error_msg` VARCHAR(500) DEFAULT NULL COMMENT '失败提示',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC),
  KEY `idx_module` (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统操作日志表';

-- ----------------------------
-- 11. 异常监控日志表
-- ----------------------------
DROP TABLE IF EXISTS `sys_error_log`;
CREATE TABLE `sys_error_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '异常ID',
  `module` VARCHAR(64) DEFAULT '系统核心' COMMENT '异常来源模块',
  `request_url` VARCHAR(255) DEFAULT NULL COMMENT '触发接口URL',
  `request_method` VARCHAR(16) DEFAULT NULL COMMENT '请求方式',
  `exception_type` VARCHAR(128) DEFAULT NULL COMMENT '异常类名',
  `error_summary` VARCHAR(500) NOT NULL COMMENT '友好异常摘要',
  `stack_trace` LONGTEXT COMMENT '详细异常堆栈',
  `oper_name` VARCHAR(64) DEFAULT NULL COMMENT '关联用户',
  `ip_addr` VARCHAR(64) DEFAULT NULL COMMENT '来源IP',
  `severity` VARCHAR(16) DEFAULT 'ERROR' COMMENT '级别:WARN/ERROR/CRITICAL',
  `resolved` TINYINT DEFAULT 0 COMMENT '是否已处理:0待处理 1已处理',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC),
  KEY `idx_severity` (`severity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统异常与运行健康监控日志表';

-- ----------------------------
-- 12. 定时任务表
-- ----------------------------
DROP TABLE IF EXISTS `sys_job`;
CREATE TABLE `sys_job` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `job_name` VARCHAR(100) NOT NULL COMMENT '任务名称',
  `job_group` VARCHAR(64) DEFAULT 'SYSTEM' COMMENT '任务分组',
  `invoke_target` VARCHAR(128) NOT NULL COMMENT '执行处理器标识(如diskCleanupTask)',
  `cron_expression` VARCHAR(64) NOT NULL COMMENT 'Cron调度表达式',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1运行中 0已停止',
  `last_run_time` DATETIME DEFAULT NULL COMMENT '上次执行时间',
  `last_run_result` VARCHAR(255) DEFAULT NULL COMMENT '上次执行结果摘要',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '任务说明',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='定时任务调度表';

-- ----------------------------
-- 13. 定时任务运行日志表
-- ----------------------------
DROP TABLE IF EXISTS `sys_job_log`;
CREATE TABLE `sys_job_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `job_id` BIGINT UNSIGNED NOT NULL COMMENT '关联任务ID',
  `job_name` VARCHAR(100) NOT NULL COMMENT '任务名称',
  `invoke_target` VARCHAR(128) DEFAULT NULL COMMENT '执行处理器',
  `status` TINYINT DEFAULT 1 COMMENT '执行状态:1成功 0失败',
  `duration_ms` BIGINT DEFAULT 0 COMMENT '耗时(ms)',
  `output_message` VARCHAR(500) DEFAULT NULL COMMENT '执行输出详情',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '执行时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC),
  KEY `idx_job_id` (`job_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='定时任务运行日志表';

-- ----------------------------
-- 14. 服务运行监控与自动启动恢复表
-- ----------------------------
DROP TABLE IF EXISTS `sys_service_monitor`;
CREATE TABLE `sys_service_monitor` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '监控项ID',
  `service_code` VARCHAR(64) NOT NULL COMMENT '服务标识',
  `service_name` VARCHAR(100) NOT NULL COMMENT '服务名称',
  `endpoint` VARCHAR(128) DEFAULT NULL COMMENT '监测端点/地址',
  `status` VARCHAR(16) DEFAULT 'UP' COMMENT '运行状态:UP正常 DEGRADED降级 DOWN故障 RECOVERING恢复中',
  `auto_recover` TINYINT DEFAULT 1 COMMENT '是否开启自动启动恢复:1开启 0关闭',
  `recover_count` INT DEFAULT 0 COMMENT '累计自动恢复次数',
  `response_ms` BIGINT DEFAULT 0 COMMENT '最近探活耗时(ms)',
  `last_check_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '最近巡检时间',
  `last_recover_time` DATETIME DEFAULT NULL COMMENT '最近自动恢复时间',
  `health_detail` VARCHAR(500) DEFAULT NULL COMMENT '健康详情与自愈记录',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_code` (`service_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='核心服务运行状态监控与自动恢复表';

-- ----------------------------
-- 15. 合作基地信息表
-- ----------------------------
DROP TABLE IF EXISTS `gd_base`;
CREATE TABLE `gd_base` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '基地ID',
  `base_name` VARCHAR(128) NOT NULL COMMENT '基地名称',
  `city` VARCHAR(64) DEFAULT '南京市' COMMENT '所在城市',
  `address` VARCHAR(255) NOT NULL COMMENT '详细地址',
  `longitude` DECIMAL(10,6) DEFAULT 118.796877 COMMENT '经度',
  `latitude` DECIMAL(10,6) DEFAULT 32.060255 COMMENT '纬度',
  `contact_name` VARCHAR(64) DEFAULT NULL COMMENT '基地负责人',
  `contact_phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
  `table_count` INT DEFAULT 12 COMMENT '竞技牌桌数量',
  `open_hours` VARCHAR(64) DEFAULT '09:00-22:30' COMMENT '营业时间',
  `cover_url` VARCHAR(255) DEFAULT NULL COMMENT '封面图URL(MinIO)',
  `default_free_times` INT DEFAULT 6 COMMENT '会员卡默认配额次数',
  `recommend_flag` TINYINT DEFAULT 1 COMMENT '是否首页推荐:1是 0否',
  `rating` DECIMAL(2,1) DEFAULT 4.9 COMMENT '场地评分',
  `intro` VARCHAR(500) DEFAULT NULL COMMENT '基地简介',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1营业中 0停业维护',
  `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC),
  KEY `idx_city_status` (`city`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='官方合作掼蛋竞技基地表';

-- ----------------------------
-- 16. 基地入驻申请审核表
-- ----------------------------
DROP TABLE IF EXISTS `gd_base_apply`;
CREATE TABLE `gd_base_apply` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `apply_user_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '申请人用户ID',
  `apply_user_name` VARCHAR(64) DEFAULT NULL COMMENT '申请人昵称',
  `base_name` VARCHAR(128) NOT NULL COMMENT '申请基地名称',
  `city` VARCHAR(64) DEFAULT NULL COMMENT '所在城市',
  `address` VARCHAR(255) NOT NULL COMMENT '详细地址',
  `longitude` DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
  `contact_name` VARCHAR(64) NOT NULL COMMENT '联系人姓名',
  `contact_phone` VARCHAR(32) NOT NULL COMMENT '联系电话',
  `table_count` INT DEFAULT 10 COMMENT '场地桌数',
  `license_url` VARCHAR(255) DEFAULT NULL COMMENT '场地/营业资质照片URL(MinIO)',
  `intro` VARCHAR(500) DEFAULT NULL COMMENT '场地介绍与合规承诺',
  `audit_status` TINYINT DEFAULT 0 COMMENT '审核状态:0待审核 1已通过 2已驳回',
  `audit_remark` VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
  `audit_by` VARCHAR(64) DEFAULT NULL COMMENT '审核人',
  `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_status` (`audit_status`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='合作基地入驻申请表';

-- ----------------------------
-- 17. 约搭子约局表
-- ----------------------------
DROP TABLE IF EXISTS `gd_match`;
CREATE TABLE `gd_match` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '约局ID',
  `title` VARCHAR(128) NOT NULL COMMENT '约局主题',
  `base_id` BIGINT UNSIGNED NOT NULL COMMENT '合作基地ID',
  `base_name` VARCHAR(128) NOT NULL COMMENT '合作基地名称',
  `creator_id` BIGINT UNSIGNED NOT NULL COMMENT '发起人ID',
  `creator_name` VARCHAR(64) NOT NULL COMMENT '发起人昵称',
  `match_time` DATETIME NOT NULL COMMENT '开局时间',
  `max_players` INT NOT NULL DEFAULT 4 COMMENT '目标人数(默认4人)',
  `current_players` INT NOT NULL DEFAULT 1 COMMENT '当前报名人数',
  `min_dan_level` INT DEFAULT 1 COMMENT '建议最低段位(1-10)',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '约局说明(绿色竞技)',
  `status` TINYINT DEFAULT 0 COMMENT '状态:0招募中 1已满员 2已结束 3已取消',
  `notify_sent` TINYINT DEFAULT 0 COMMENT '满员微信订阅消息是否已触发:0否 1是',
  `notify_log` VARCHAR(500) DEFAULT NULL COMMENT '满员通知推送回执记录',
  `share_code` VARCHAR(32) DEFAULT NULL COMMENT '微信分享口令码',
  `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_base_time` (`base_id`, `match_time`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='约搭子竞技约局表';

-- ----------------------------
-- 18. 约局报名记录表
-- ----------------------------
DROP TABLE IF EXISTS `gd_match_signup`;
CREATE TABLE `gd_match_signup` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `match_id` BIGINT UNSIGNED NOT NULL COMMENT '约局ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '报名用户ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '选手昵称',
  `user_dan_name` VARCHAR(32) DEFAULT '业余一段' COMMENT '选手段位',
  `subscribe_notify` TINYINT DEFAULT 1 COMMENT '是否授权微信满员订阅消息',
  `notified_flag` TINYINT DEFAULT 0 COMMENT '是否已收到满员通知',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_match_user` (`match_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='约局报名与满员订阅记录表';

-- ----------------------------
-- 19. 会员充值订单表 (211元卡 / 985元卡)
-- ----------------------------
DROP TABLE IF EXISTS `gd_member_order`;
CREATE TABLE `gd_member_order` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no` VARCHAR(64) NOT NULL COMMENT '订单编号',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '会员用户ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '会员昵称',
  `card_type` VARCHAR(20) NOT NULL COMMENT '卡种: CARD_211(211元季卡) / CARD_985(985元畅打年卡)',
  `card_name` VARCHAR(64) NOT NULL COMMENT '会员卡名称',
  `amount` DECIMAL(10,2) NOT NULL COMMENT '服务费金额(元)',
  `grant_times_per_base` INT NOT NULL DEFAULT 5 COMMENT '每合作基地配发免费次数',
  `pay_status` TINYINT DEFAULT 1 COMMENT '状态:0待支付 1已生效 2已取消',
  `pay_channel` VARCHAR(32) DEFAULT 'WECHAT' COMMENT '支付渠道(WECHAT/ADMIN_GRANT)',
  `pay_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '开通时间',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员211/985卡开通记录表';

-- ----------------------------
-- 20. 会员按基地维度剩余免费次数表
-- ----------------------------
DROP TABLE IF EXISTS `gd_member_base_quota`;
CREATE TABLE `gd_member_base_quota` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配额ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '会员ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '会员昵称',
  `base_id` BIGINT UNSIGNED NOT NULL COMMENT '合作基地ID',
  `base_name` VARCHAR(128) NOT NULL COMMENT '合作基地名称',
  `card_type` VARCHAR(20) DEFAULT 'CARD_211' COMMENT '关联卡种',
  `total_times` INT NOT NULL DEFAULT 0 COMMENT '累计获得免费次数',
  `used_times` INT NOT NULL DEFAULT 0 COMMENT '已核销次数',
  `remaining_times` INT NOT NULL DEFAULT 0 COMMENT '当前剩余免费次数',
  `expire_time` DATETIME DEFAULT NULL COMMENT '有效期至',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_base` (`user_id`, `base_id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员按基地维度剩余免费次卡明细表';

-- ----------------------------
-- 21. 基地次卡核销记录表 (基地老板扫码 / 后台扣次)
-- ----------------------------
DROP TABLE IF EXISTS `gd_verify_record`;
CREATE TABLE `gd_verify_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '核销ID',
  `verify_code` VARCHAR(64) NOT NULL COMMENT '核销凭证码',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '会员ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '会员昵称',
  `base_id` BIGINT UNSIGNED NOT NULL COMMENT '核销基地ID',
  `base_name` VARCHAR(128) NOT NULL COMMENT '核销基地名称',
  `verify_times` INT NOT NULL DEFAULT 1 COMMENT '本次核销扣减次数',
  `before_remaining` INT DEFAULT 0 COMMENT '核销前该基地剩余次数',
  `after_remaining` INT DEFAULT 0 COMMENT '核销后该基地剩余次数',
  `verify_type` VARCHAR(20) NOT NULL DEFAULT 'SCAN' COMMENT '方式: SCAN基地扫码核销 / ADMIN后台手动扣次',
  `operator_name` VARCHAR(64) NOT NULL COMMENT '核销操作人',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '核销提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_base` (`user_id`, `base_id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员基地次卡核销扣次记录表';

-- ----------------------------
-- 22. 官方赛事表
-- ----------------------------
DROP TABLE IF EXISTS `gd_tournament`;
CREATE TABLE `gd_tournament` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '赛事ID',
  `title` VARCHAR(128) NOT NULL COMMENT '赛事名称',
  `season_name` VARCHAR(64) DEFAULT '2026秋季赛季' COMMENT '所属赛季',
  `base_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '承办基地ID',
  `base_name` VARCHAR(128) DEFAULT NULL COMMENT '承办基地名称',
  `cover_url` VARCHAR(255) DEFAULT NULL COMMENT '赛事海报URL(MinIO)',
  `start_time` DATETIME NOT NULL COMMENT '开赛时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
  `max_participants` INT DEFAULT 128 COMMENT '报名上限人数',
  `current_participants` INT DEFAULT 0 COMMENT '当前已报名人数',
  `reward_points` INT DEFAULT 300 COMMENT '优胜奖励竞技积分',
  `dan_promotion_rule` VARCHAR(255) DEFAULT '前16名获得官方段位晋升资格' COMMENT '段位晋升说明',
  `description` TEXT COMMENT '赛事规程说明(绿色竞技)',
  `status` TINYINT DEFAULT 1 COMMENT '状态:0筹备中 1报名中 2进行中 3已结束',
  `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='官方竞技掼蛋赛事表';

-- ----------------------------
-- 23. 赛事报名与成绩表
-- ----------------------------
DROP TABLE IF EXISTS `gd_tournament_signup`;
CREATE TABLE `gd_tournament_signup` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tournament_id` BIGINT UNSIGNED NOT NULL COMMENT '赛事ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '选手ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '选手昵称',
  `user_dan_name` VARCHAR(32) DEFAULT '业余一段' COMMENT '参赛段位',
  `earned_points` INT DEFAULT 0 COMMENT '本场获得积分',
  `rank_no` INT DEFAULT 0 COMMENT '本场名次',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1已报名 2已完赛',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tour_user` (`tournament_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='赛事报名与本场积分表';

-- ----------------------------
-- 24. 官方认证课程表
-- ----------------------------
DROP TABLE IF EXISTS `gd_course`;
CREATE TABLE `gd_course` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '课程ID',
  `title` VARCHAR(128) NOT NULL COMMENT '认证课程名称',
  `category` VARCHAR(32) DEFAULT '进阶实训' COMMENT '分类:入门筑基/进阶实训/裁判认证/大师讲堂',
  `instructor` VARCHAR(64) NOT NULL COMMENT '认证讲师',
  `base_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '授课基地ID',
  `base_name` VARCHAR(128) DEFAULT NULL COMMENT '授课基地名称',
  `cover_url` VARCHAR(255) DEFAULT NULL COMMENT '课程封面URL(MinIO)',
  `schedule_time` DATETIME NOT NULL COMMENT '开课时间',
  `lesson_hours` INT DEFAULT 8 COMMENT '总课时',
  `max_students` INT DEFAULT 40 COMMENT '招生上限',
  `current_students` INT DEFAULT 0 COMMENT '已报名学员数',
  `summary` TEXT COMMENT '课程大纲与认证说明',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1招生中 2授课中 3已结课',
  `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='官方掼蛋认证培训课程表';

-- ----------------------------
-- 25. 课程报名表
-- ----------------------------
DROP TABLE IF EXISTS `gd_course_signup`;
CREATE TABLE `gd_course_signup` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `course_id` BIGINT UNSIGNED NOT NULL COMMENT '课程ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '学员ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '学员昵称',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_course_user` (`course_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='认证课程报名记录表';

-- ----------------------------
-- 26. 积分与段位变更流水表
-- ----------------------------
DROP TABLE IF EXISTS `gd_score_record`;
CREATE TABLE `gd_score_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '流水ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '选手ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '选手昵称',
  `tournament_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '关联赛事ID',
  `tournament_title` VARCHAR(128) DEFAULT '日常官方定级赛' COMMENT '关联赛事/来源',
  `change_points` INT NOT NULL COMMENT '本次变动积分',
  `after_points` INT NOT NULL COMMENT '变更后总积分',
  `before_dan` VARCHAR(32) DEFAULT NULL COMMENT '变更前段位',
  `after_dan` VARCHAR(32) DEFAULT NULL COMMENT '变更后段位',
  `reason` VARCHAR(255) DEFAULT NULL COMMENT '变动说明',
  `operator_name` VARCHAR(64) DEFAULT 'system' COMMENT '录入操作人',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='选手竞技积分与段位变动流水表';

-- ----------------------------
-- 27. 首页轮播图 / 优惠券 / 邀请裂变记录表
-- ----------------------------
DROP TABLE IF EXISTS `gd_banner`;
CREATE TABLE `gd_banner` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '轮播ID',
  `title` VARCHAR(128) NOT NULL COMMENT '标题',
  `subtitle` VARCHAR(200) DEFAULT NULL COMMENT '副标题',
  `image_url` VARCHAR(255) NOT NULL COMMENT '图片URL(MinIO)',
  `target_type` VARCHAR(32) DEFAULT 'TOURNAMENT' COMMENT '跳转类型:TOURNAMENT赛事/COURSE课程/MEMBER会员/BASE入驻',
  `target_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '目标业务ID',
  `sort_order` INT DEFAULT 0 COMMENT '排序(小靠前)',
  `status` TINYINT DEFAULT 1 COMMENT '状态:1启用 0下架',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (`id`),
  KEY `idx_sort` (`sort_order`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='小程序/H5首页轮播图表';

DROP TABLE IF EXISTS `gd_coupon`;
CREATE TABLE `gd_coupon` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '券ID',
  `coupon_code` VARCHAR(64) NOT NULL COMMENT '核销券码',
  `coupon_name` VARCHAR(100) NOT NULL COMMENT '券名称(如:基地免费体验券)',
  `coupon_type` VARCHAR(32) DEFAULT 'INVITE_FREE' COMMENT '类型:INVITE_FREE邀请免费券/ACTIVITY活动体验券',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '持有人ID',
  `user_nickname` VARCHAR(64) NOT NULL COMMENT '持有人昵称',
  `applicable_base` VARCHAR(128) DEFAULT '全国官方合作基地通用' COMMENT '适用基地',
  `status` TINYINT DEFAULT 0 COMMENT '状态:0未使用 1已核销 2已过期',
  `expire_time` DATETIME NOT NULL COMMENT '过期时间',
  `used_time` DATETIME DEFAULT NULL COMMENT '核销时间',
  `source_desc` VARCHAR(128) DEFAULT NULL COMMENT '获券来源',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发放提交时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_code` (`coupon_code`),
  KEY `idx_user_status` (`user_id`, `status`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='免费体验券与营销优惠券表';

DROP TABLE IF EXISTS `gd_invite_record`;
CREATE TABLE `gd_invite_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '裂变记录ID',
  `inviter_id` BIGINT UNSIGNED NOT NULL COMMENT '邀请人ID',
  `inviter_name` VARCHAR(64) NOT NULL COMMENT '邀请人昵称',
  `invitee_id` BIGINT UNSIGNED NOT NULL COMMENT '被邀请好友ID',
  `invitee_name` VARCHAR(64) NOT NULL COMMENT '被邀请好友昵称',
  `invite_code` VARCHAR(32) NOT NULL COMMENT '使用的邀请码',
  `reward_status` TINYINT DEFAULT 1 COMMENT '双方免费券发放状态:1已发放 0待发放',
  `inviter_coupon_code` VARCHAR(64) DEFAULT NULL COMMENT '邀请人获赠券码',
  `invitee_coupon_code` VARCHAR(64) DEFAULT NULL COMMENT '好友获赠券码',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '邀请成功时间',
  PRIMARY KEY (`id`),
  KEY `idx_inviter` (`inviter_id`),
  KEY `idx_create_time` (`create_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='邀请好友裂变与双边赠券记录表';

SET FOREIGN_KEY_CHECKS = 1;
