-- =============================================================
-- 掼蛋小程序 数据库脚本（MySQL 8）
-- 包含：系统管理表、业务表、初始化数据（菜单权限、字典、参数、定时任务、演示数据）
-- 默认管理员：admin / admin123      演示会员：13800000001 / Gd123456
-- =============================================================
CREATE DATABASE IF NOT EXISTS `guandan` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `guandan`;
SET NAMES utf8mb4;
SET time_zone = '+08:00';
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------- 系统管理 ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `nickname` varchar(50) DEFAULT NULL COMMENT '用户昵称',
  `password` varchar(100) NOT NULL COMMENT '密码(BCrypt)',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `gender` tinyint DEFAULT 0 COMMENT '性别 0未知 1男 2女',
  `status` tinyint DEFAULT 0 COMMENT '状态 0正常 1停用',
  `login_ip` varchar(64) DEFAULT NULL COMMENT '最后登录IP',
  `login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `base_id` bigint DEFAULT NULL COMMENT '所属基地（基地馆长账号的数据范围）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='后台用户';

DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `role_key` varchar(50) NOT NULL COMMENT '权限字符',
  `sort` int DEFAULT 0 COMMENT '显示顺序',
  `status` tinyint DEFAULT 0 COMMENT '状态 0正常 1停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_key` (`role_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色';

DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `parent_id` bigint DEFAULT 0 COMMENT '父菜单ID',
  `menu_name` varchar(50) NOT NULL COMMENT '菜单名称',
  `menu_type` char(1) DEFAULT 'C' COMMENT '类型 M目录 C菜单 F按钮',
  `path` varchar(200) DEFAULT NULL COMMENT '路由地址',
  `component` varchar(200) DEFAULT NULL COMMENT '组件路径',
  `perms` varchar(100) DEFAULT NULL COMMENT '权限标识',
  `icon` varchar(100) DEFAULT NULL COMMENT '图标',
  `sort` int DEFAULT 0 COMMENT '排序',
  `visible` tinyint DEFAULT 0 COMMENT '0显示 1隐藏',
  `status` tinyint DEFAULT 0 COMMENT '0正常 1停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='菜单与按钮权限';

DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (`user_id` bigint NOT NULL, `role_id` bigint NOT NULL, PRIMARY KEY (`user_id`,`role_id`)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联';
DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu` (`role_id` bigint NOT NULL, `menu_id` bigint NOT NULL, PRIMARY KEY (`role_id`,`menu_id`)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联';

DROP TABLE IF EXISTS `sys_dict_type`;
CREATE TABLE `sys_dict_type` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dict_name` varchar(100) NOT NULL COMMENT '字典名称',
  `dict_type` varchar(100) NOT NULL COMMENT '字典类型',
  `status` tinyint DEFAULT 0 COMMENT '状态',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典类型';

DROP TABLE IF EXISTS `sys_dict_data`;
CREATE TABLE `sys_dict_data` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dict_type` varchar(100) NOT NULL COMMENT '字典类型',
  `dict_label` varchar(100) NOT NULL COMMENT '字典标签',
  `dict_value` varchar(100) NOT NULL COMMENT '字典键值',
  `tag_type` varchar(20) DEFAULT NULL COMMENT '标签样式',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '状态',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_dict_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典数据';

DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `config_name` varchar(100) NOT NULL COMMENT '参数名称',
  `config_key` varchar(100) NOT NULL COMMENT '参数键名',
  `config_value` varchar(1000) DEFAULT NULL COMMENT '参数键值',
  `config_type` tinyint DEFAULT 0 COMMENT '1系统内置 0自定义',
  `config_group` varchar(50) DEFAULT NULL COMMENT '参数分组',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='参数配置';

DROP TABLE IF EXISTS `sys_login_log`;
CREATE TABLE `sys_login_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) DEFAULT NULL COMMENT '登录账号',
  `user_type` varchar(10) DEFAULT 'admin' COMMENT '用户类型 admin/app',
  `ip` varchar(64) DEFAULT NULL COMMENT 'IP',
  `location` varchar(100) DEFAULT NULL COMMENT '登录地点',
  `browser` varchar(50) DEFAULT NULL COMMENT '浏览器',
  `os` varchar(50) DEFAULT NULL COMMENT '操作系统',
  `status` tinyint DEFAULT 0 COMMENT '0成功 1失败',
  `msg` varchar(255) DEFAULT NULL COMMENT '提示消息',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='登录日志';

DROP TABLE IF EXISTS `sys_oper_log`;
CREATE TABLE `sys_oper_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(50) DEFAULT NULL COMMENT '操作模块',
  `business_type` tinyint DEFAULT 0 COMMENT '业务类型',
  `method` varchar(200) DEFAULT NULL COMMENT '方法',
  `request_method` varchar(10) DEFAULT NULL COMMENT '请求方式',
  `oper_name` varchar(50) DEFAULT NULL COMMENT '操作人员',
  `oper_url` varchar(255) DEFAULT NULL COMMENT '请求地址',
  `oper_ip` varchar(64) DEFAULT NULL COMMENT 'IP',
  `oper_param` text COMMENT '请求参数',
  `json_result` text COMMENT '返回结果',
  `status` tinyint DEFAULT 0 COMMENT '0成功 1失败',
  `error_msg` text COMMENT '错误消息',
  `cost_time` bigint DEFAULT 0 COMMENT '耗时ms',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='操作日志';

DROP TABLE IF EXISTS `sys_error_log`;
CREATE TABLE `sys_error_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `request_uri` varchar(255) DEFAULT NULL COMMENT '请求地址',
  `request_method` varchar(10) DEFAULT NULL COMMENT '请求方式',
  `source` varchar(100) DEFAULT NULL COMMENT '异常来源',
  `username` varchar(50) DEFAULT NULL COMMENT '操作人员',
  `ip` varchar(64) DEFAULT NULL COMMENT 'IP',
  `exception_name` varchar(255) DEFAULT NULL COMMENT '异常类型',
  `message` text COMMENT '异常信息',
  `stack_trace` mediumtext COMMENT '堆栈',
  `handled` tinyint DEFAULT 0 COMMENT '0未处理 1已处理',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='异常日志';

DROP TABLE IF EXISTS `sys_job`;
CREATE TABLE `sys_job` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `job_name` varchar(64) NOT NULL COMMENT '任务名称',
  `job_group` tinyint DEFAULT 1 COMMENT '任务分组 1系统 2业务',
  `invoke_target` varchar(500) NOT NULL COMMENT '调用目标',
  `cron_expression` varchar(255) NOT NULL COMMENT 'Cron表达式',
  `concurrent` tinyint DEFAULT 0 COMMENT '允许并发 1是 0否',
  `status` tinyint DEFAULT 1 COMMENT '0运行中 1已停止',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='定时任务';

DROP TABLE IF EXISTS `sys_job_log`;
CREATE TABLE `sys_job_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `job_id` bigint DEFAULT NULL COMMENT '任务ID',
  `job_name` varchar(64) DEFAULT NULL COMMENT '任务名称',
  `invoke_target` varchar(500) DEFAULT NULL COMMENT '调用目标',
  `trigger_type` varchar(20) DEFAULT NULL COMMENT '触发方式',
  `status` tinyint DEFAULT 0 COMMENT '0成功 1失败',
  `message` varchar(1000) DEFAULT NULL COMMENT '日志信息',
  `exception_info` text COMMENT '异常信息',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `cost_time` bigint DEFAULT 0 COMMENT '耗时ms',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_job_id` (`job_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='任务运行日志';

DROP TABLE IF EXISTS `sys_service_monitor`;
CREATE TABLE `sys_service_monitor` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `service_code` varchar(30) NOT NULL COMMENT '服务编码',
  `service_name` varchar(50) NOT NULL COMMENT '服务名称',
  `endpoint` varchar(200) DEFAULT NULL COMMENT '探活对象',
  `status` varchar(10) DEFAULT 'UP' COMMENT 'UP正常 DEGRADED降级 DOWN异常',
  `auto_recover` tinyint DEFAULT 1 COMMENT '自动启动恢复 1开启 0关闭',
  `fail_count` int DEFAULT 0 COMMENT '累计异常次数',
  `recover_count` int DEFAULT 0 COMMENT '累计恢复次数',
  `response_ms` bigint DEFAULT 0 COMMENT '探活耗时ms',
  `last_check_time` datetime DEFAULT NULL COMMENT '最近巡检时间',
  `last_down_time` datetime DEFAULT NULL COMMENT '最近异常时间',
  `last_recover_time` datetime DEFAULT NULL COMMENT '最近恢复时间',
  `health_detail` varchar(500) DEFAULT NULL COMMENT '健康详情',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_code` (`service_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='服务运行监控';

DROP TABLE IF EXISTS `sys_file`;
CREATE TABLE `sys_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `original_name` varchar(255) DEFAULT NULL COMMENT '原始文件名',
  `object_name` varchar(255) DEFAULT NULL COMMENT '存储对象名',
  `url` varchar(500) DEFAULT NULL COMMENT '访问地址',
  `file_size` bigint DEFAULT 0 COMMENT '文件大小',
  `content_type` varchar(100) DEFAULT NULL COMMENT '文件类型',
  `storage` varchar(20) DEFAULT 'minio' COMMENT '存储方式',
  `biz_type` varchar(50) DEFAULT NULL COMMENT '业务类型',
  `uploader` varchar(50) DEFAULT NULL COMMENT '上传人',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='文件记录';

-- ---------------------------- 业务表 ----------------------------
DROP TABLE IF EXISTS `gd_member`;
CREATE TABLE `gd_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `phone` varchar(20) NOT NULL COMMENT '手机号',
  `password` varchar(100) DEFAULT NULL COMMENT '密码',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `gender` tinyint DEFAULT 0 COMMENT '性别',
  `city` varchar(50) DEFAULT NULL COMMENT '城市',
  `invite_code` varchar(20) DEFAULT NULL COMMENT '邀请码',
  `inviter_id` bigint DEFAULT NULL COMMENT '邀请人ID',
  `rank_level` int DEFAULT 1 COMMENT '段位',
  `points` int DEFAULT 0 COMMENT '积分',
  `match_count` int DEFAULT 0 COMMENT '参赛次数',
  `credit_score` int DEFAULT 100 COMMENT '约局信用分(0-100)',
  `beans` int DEFAULT 0 COMMENT '掼豆(签到/任务奖励,仅可兑换优惠券)',
  `balance` decimal(10,2) DEFAULT 0.00 COMMENT '储值余额(本金+赠送)',
  `status` tinyint DEFAULT 0 COMMENT '0正常 1停用',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_invite_code` (`invite_code`),
  KEY `idx_inviter` (`inviter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员用户';

DROP TABLE IF EXISTS `gd_base`;
CREATE TABLE `gd_base` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '基地名称',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面',
  `images` varchar(2000) DEFAULT NULL COMMENT '图片(逗号分隔)',
  `city` varchar(50) DEFAULT NULL COMMENT '城市',
  `address` varchar(255) DEFAULT NULL COMMENT '详细地址',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `contact` varchar(50) DEFAULT NULL COMMENT '联系人',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `business_hours` varchar(100) DEFAULT NULL COMMENT '营业时间',
  `table_count` int DEFAULT 0 COMMENT '牌桌数',
  `booking_slots` varchar(255) DEFAULT NULL COMMENT '可预约时段',
  `fee_mode` tinyint DEFAULT 1 COMMENT '台费方式 1按小时 2按局',
  `game_price` decimal(10,2) DEFAULT NULL COMMENT '按局台费(元/局/桌)',
  `intro` text COMMENT '介绍',
  `owner_id` bigint DEFAULT NULL COMMENT '负责人会员ID',
  `status` tinyint DEFAULT 0 COMMENT '0营业 1停业',
  `recommend` tinyint DEFAULT 0 COMMENT '首页推荐',
  `source` tinyint DEFAULT 0 COMMENT '0官方录入 1入驻申请',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_owner` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='基地';

DROP TABLE IF EXISTS `gd_base_apply`;
CREATE TABLE `gd_base_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '申请会员',
  `base_name` varchar(100) NOT NULL COMMENT '基地名称',
  `contact` varchar(50) DEFAULT NULL COMMENT '联系人',
  `phone` varchar(20) DEFAULT NULL COMMENT '电话',
  `city` varchar(50) DEFAULT NULL COMMENT '城市',
  `address` varchar(255) DEFAULT NULL COMMENT '地址',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `table_count` int DEFAULT NULL COMMENT '牌桌数',
  `business_hours` varchar(100) DEFAULT NULL COMMENT '营业时间',
  `license_img` varchar(255) DEFAULT NULL COMMENT '营业执照',
  `photos` varchar(2000) DEFAULT NULL COMMENT '场地照片',
  `intro` text COMMENT '介绍',
  `status` tinyint DEFAULT 0 COMMENT '0待审核 1通过 2驳回',
  `audit_remark` varchar(500) DEFAULT NULL COMMENT '审核意见',
  `audit_by` varchar(50) DEFAULT NULL COMMENT '审核人',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `base_id` bigint DEFAULT NULL COMMENT '生成的基地ID',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='基地入驻申请';

DROP TABLE IF EXISTS `gd_banner`;
CREATE TABLE `gd_banner` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(100) DEFAULT NULL COMMENT '标题',
  `image` varchar(255) DEFAULT NULL COMMENT '图片',
  `link_type` tinyint DEFAULT 0 COMMENT '跳转类型',
  `link_value` varchar(255) DEFAULT NULL COMMENT '跳转目标',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '状态',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='轮播图';

DROP TABLE IF EXISTS `gd_match`;
CREATE TABLE `gd_match` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(100) DEFAULT NULL COMMENT '标题',
  `base_id` bigint NOT NULL COMMENT '基地',
  `start_time` datetime NOT NULL COMMENT '开局时间',
  `duration` int DEFAULT 3 COMMENT '预计时长(小时)',
  `max_players` int DEFAULT 4 COMMENT '人数上限',
  `joined_count` int DEFAULT 0 COMMENT '已报名',
  `level_limit` int DEFAULT NULL COMMENT '段位要求',
  `description` varchar(500) DEFAULT NULL COMMENT '说明',
  `creator_id` bigint DEFAULT NULL COMMENT '发起人',
  `status` tinyint DEFAULT 0 COMMENT '0招募中 1满员 2结束 3取消',
  `full_notified` tinyint DEFAULT 0 COMMENT '已发满员通知',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_base_time` (`base_id`,`start_time`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='约局';

DROP TABLE IF EXISTS `gd_match_member`;
CREATE TABLE `gd_match_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `match_id` bigint NOT NULL COMMENT '约局',
  `member_id` bigint NOT NULL COMMENT '会员',
  `status` tinyint DEFAULT 0 COMMENT '0已报名 1已退出',
  `subscribe` tinyint DEFAULT 1 COMMENT '是否授权满员订阅消息 1是 0否',
  `attend` tinyint DEFAULT 0 COMMENT '到场情况 0未标记 1已到场 2未到场',
  `result` tinyint DEFAULT 0 COMMENT '战绩 0未登记 1胜 2负 3平',
  `result_points` int DEFAULT NULL COMMENT '战绩积分',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_match_member` (`match_id`,`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='约局报名';

DROP TABLE IF EXISTS `gd_message`;
CREATE TABLE `gd_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `msg_type` tinyint DEFAULT 3 COMMENT '消息类型',
  `title` varchar(100) DEFAULT NULL COMMENT '标题',
  `content` varchar(1000) DEFAULT NULL COMMENT '内容',
  `biz_id` bigint DEFAULT NULL COMMENT '业务ID',
  `read_flag` tinyint DEFAULT 0 COMMENT '已读',
  `wx_status` tinyint DEFAULT 0 COMMENT '订阅消息推送状态',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='消息通知';

DROP TABLE IF EXISTS `gd_event`;
CREATE TABLE `gd_event` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '赛事名称',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面',
  `event_type` tinyint DEFAULT 1 COMMENT '赛事类型',
  `base_id` bigint DEFAULT NULL COMMENT '举办基地',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `signup_end_time` datetime DEFAULT NULL COMMENT '报名截止',
  `max_players` int DEFAULT 64 COMMENT '人数上限',
  `signup_count` int DEFAULT 0 COMMENT '已报名',
  `champion_points` int DEFAULT 100 COMMENT '冠军积分',
  `play_mode` tinyint DEFAULT NULL COMMENT '参赛形式 1个人赛 2队伍赛',
  `format` tinyint DEFAULT 1 COMMENT '赛制 1积分编排赛 2随机团团转',
  `total_rounds` int DEFAULT NULL COMMENT '总轮数',
  `current_round` int DEFAULT 0 COMMENT '当前轮次',
  `rules` text COMMENT '赛事规则',
  `intro` text COMMENT '赛事介绍',
  `status` tinyint DEFAULT 0 COMMENT '0报名中 1进行中 2已结束 3已取消',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事';

DROP TABLE IF EXISTS `gd_event_signup`;
CREATE TABLE `gd_event_signup` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` bigint NOT NULL COMMENT '赛事',
  `member_id` bigint NOT NULL COMMENT '会员',
  `team_name` varchar(50) DEFAULT NULL COMMENT '队名',
  `phone` varchar(20) DEFAULT NULL COMMENT '电话',
  `partner_id` bigint DEFAULT NULL COMMENT '搭档(队伍赛组队)',
  `partner_status` tinyint DEFAULT 0 COMMENT '搭档状态 0无 1待确认 2已确认 3已拒绝',
  `status` tinyint DEFAULT 0 COMMENT '0已报名 1已取消',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事报名';

DROP TABLE IF EXISTS `gd_event_score`;
CREATE TABLE `gd_event_score` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` bigint NOT NULL COMMENT '赛事',
  `member_id` bigint NOT NULL COMMENT '会员',
  `ranking` int DEFAULT NULL COMMENT '名次',
  `points` int DEFAULT 0 COMMENT '积分',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_event_member` (`event_id`,`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事成绩积分';

DROP TABLE IF EXISTS `gd_course`;
CREATE TABLE `gd_course` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '课程名称',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面',
  `course_type` tinyint DEFAULT 1 COMMENT '课程类型',
  `teacher` varchar(50) DEFAULT NULL COMMENT '讲师',
  `base_id` bigint DEFAULT NULL COMMENT '上课基地',
  `start_time` datetime DEFAULT NULL COMMENT '开课时间',
  `hours` int DEFAULT 2 COMMENT '课时',
  `capacity` int DEFAULT 30 COMMENT '名额',
  `signup_count` int DEFAULT 0 COMMENT '已报名',
  `certificate` varchar(100) DEFAULT NULL COMMENT '认证证书',
  `intro` text COMMENT '介绍',
  `status` tinyint DEFAULT 0 COMMENT '0报名中 1已满 2已结课 3下架',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='认证课程';

DROP TABLE IF EXISTS `gd_course_signup`;
CREATE TABLE `gd_course_signup` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `course_id` bigint NOT NULL COMMENT '课程',
  `member_id` bigint NOT NULL COMMENT '会员',
  `phone` varchar(20) DEFAULT NULL COMMENT '电话',
  `status` tinyint DEFAULT 0 COMMENT '0已报名 1已取消 2已结业',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_course` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程报名';

DROP TABLE IF EXISTS `gd_point_log`;
CREATE TABLE `gd_point_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `change_points` int DEFAULT 0 COMMENT '变动积分',
  `after_points` int DEFAULT 0 COMMENT '变动后',
  `source_type` tinyint DEFAULT 1 COMMENT '来源',
  `biz_id` bigint DEFAULT NULL COMMENT '业务ID',
  `remark` varchar(255) DEFAULT NULL COMMENT '说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='积分流水';

DROP TABLE IF EXISTS `gd_rank_log`;
CREATE TABLE `gd_rank_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `before_level` int DEFAULT NULL COMMENT '原段位',
  `after_level` int DEFAULT NULL COMMENT '新段位',
  `remark` varchar(255) DEFAULT NULL COMMENT '说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='段位变更记录';

DROP TABLE IF EXISTS `gd_card_type`;
CREATE TABLE `gd_card_type` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(50) NOT NULL COMMENT '卡名称',
  `price` decimal(10,2) NOT NULL COMMENT '售价',
  `free_times` int NOT NULL COMMENT '免费次数',
  `valid_days` int NOT NULL COMMENT '有效天数',
  `description` varchar(500) DEFAULT NULL COMMENT '权益说明',
  `color` varchar(20) DEFAULT NULL COMMENT '卡面颜色',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '状态',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员卡类型';

DROP TABLE IF EXISTS `gd_card_order`;
CREATE TABLE `gd_card_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(40) NOT NULL COMMENT '订单号',
  `member_id` bigint NOT NULL COMMENT '会员',
  `card_type_id` bigint NOT NULL COMMENT '卡类型',
  `card_name` varchar(50) DEFAULT NULL COMMENT '卡名称',
  `base_id` bigint NOT NULL COMMENT '适用基地',
  `amount` decimal(10,2) DEFAULT 0 COMMENT '金额',
  `pay_status` tinyint DEFAULT 0 COMMENT '0待支付 1已支付 2已取消 3已退款',
  `pay_channel` tinyint DEFAULT NULL COMMENT '支付渠道',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `transaction_no` varchar(64) DEFAULT NULL COMMENT '支付流水号',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `activity_id` bigint DEFAULT NULL COMMENT '拼团活动',
  `team_id` bigint DEFAULT NULL COMMENT '拼团团队',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='开卡订单';

DROP TABLE IF EXISTS `gd_member_card`;
CREATE TABLE `gd_member_card` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `card_no` varchar(40) NOT NULL COMMENT '卡号',
  `member_id` bigint NOT NULL COMMENT '会员',
  `card_type_id` bigint DEFAULT NULL COMMENT '卡类型',
  `card_name` varchar(50) DEFAULT NULL COMMENT '卡名称',
  `base_id` bigint NOT NULL COMMENT '适用基地',
  `total_times` int DEFAULT 0 COMMENT '总次数',
  `remain_times` int DEFAULT 0 COMMENT '剩余次数',
  `expire_time` datetime DEFAULT NULL COMMENT '到期时间',
  `status` tinyint DEFAULT 0 COMMENT '0正常 1用完 2过期 3冻结',
  `order_id` bigint DEFAULT NULL COMMENT '订单',
  `remind_low` tinyint DEFAULT 0 COMMENT '已提醒次数不足',
  `remind_expire` tinyint DEFAULT 0 COMMENT '已提醒即将到期',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_card_no` (`card_no`),
  KEY `idx_member_base` (`member_id`,`base_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员持卡';

DROP TABLE IF EXISTS `gd_verify_record`;
CREATE TABLE `gd_verify_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `member_card_id` bigint DEFAULT NULL COMMENT '会员卡',
  `coupon_id` bigint DEFAULT NULL COMMENT '优惠券',
  `base_id` bigint DEFAULT NULL COMMENT '基地',
  `verify_type` tinyint DEFAULT 1 COMMENT '1会员卡 2免费券',
  `verify_way` tinyint DEFAULT 1 COMMENT '1扫码 2后台扣次',
  `times` int DEFAULT 1 COMMENT '扣减次数',
  `operator_name` varchar(100) DEFAULT NULL COMMENT '操作人',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `status` tinyint DEFAULT 0 COMMENT '0有效 1已撤销',
  `revoke_by` varchar(64) DEFAULT NULL COMMENT '撤销人',
  `revoke_time` datetime DEFAULT NULL COMMENT '撤销时间',
  `revoke_reason` varchar(255) DEFAULT NULL COMMENT '撤销原因',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_base` (`base_id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='核销记录';

DROP TABLE IF EXISTS `gd_coupon_template`;
CREATE TABLE `gd_coupon_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(50) NOT NULL COMMENT '券名称',
  `coupon_type` tinyint DEFAULT 1 COMMENT '券类型',
  `free_times` int DEFAULT 1 COMMENT '抵扣次数',
  `valid_days` int DEFAULT 30 COMMENT '有效天数',
  `issue_scene` tinyint DEFAULT 4 COMMENT '发放场景',
  `total_count` int DEFAULT -1 COMMENT '发放总量 -1不限',
  `issued_count` int DEFAULT 0 COMMENT '已发放',
  `base_id` bigint DEFAULT NULL COMMENT '适用基地(空为通用)',
  `bean_price` int DEFAULT 0 COMMENT '掼豆兑换价(0不可兑换)',
  `description` varchar(500) DEFAULT NULL COMMENT '使用说明',
  `status` tinyint DEFAULT 0 COMMENT '状态',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='优惠券模板';

DROP TABLE IF EXISTS `gd_member_coupon`;
CREATE TABLE `gd_member_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_code` varchar(40) NOT NULL COMMENT '券码',
  `template_id` bigint DEFAULT NULL COMMENT '模板',
  `coupon_name` varchar(50) DEFAULT NULL COMMENT '券名称',
  `member_id` bigint NOT NULL COMMENT '会员',
  `free_times` int DEFAULT 1 COMMENT '抵扣次数',
  `source` tinyint DEFAULT 3 COMMENT '来源',
  `status` tinyint DEFAULT 0 COMMENT '0未使用 1已使用 2已过期',
  `expire_time` datetime DEFAULT NULL COMMENT '到期时间',
  `use_time` datetime DEFAULT NULL COMMENT '使用时间',
  `use_base_id` bigint DEFAULT NULL COMMENT '使用基地',
  `base_id` bigint DEFAULT NULL COMMENT '适用基地',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`coupon_code`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员优惠券';

DROP TABLE IF EXISTS `gd_invite_record`;
CREATE TABLE `gd_invite_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `inviter_id` bigint NOT NULL COMMENT '邀请人',
  `invitee_id` bigint NOT NULL COMMENT '被邀请人',
  `reward_status` tinyint DEFAULT 0 COMMENT '奖励状态',
  `remark` varchar(255) DEFAULT NULL COMMENT '说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_inviter` (`inviter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='邀请记录';

DROP TABLE IF EXISTS `gd_event_table`;
CREATE TABLE `gd_event_table` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` bigint NOT NULL COMMENT '赛事',
  `round_no` int NOT NULL COMMENT '轮次',
  `table_no` int NOT NULL COMMENT '桌号',
  `side_a` varchar(100) DEFAULT NULL COMMENT 'A方报名ID',
  `side_b` varchar(100) DEFAULT NULL COMMENT 'B方报名ID(空为轮空)',
  `score_a` int DEFAULT NULL COMMENT 'A方小分',
  `score_b` int DEFAULT NULL COMMENT 'B方小分',
  `point_a` int DEFAULT NULL COMMENT 'A方场分',
  `point_b` int DEFAULT NULL COMMENT 'B方场分',
  `deals` varchar(2000) DEFAULT NULL COMMENT '每副结果JSON',
  `status` tinyint DEFAULT 0 COMMENT '0待录分 1待确认 2已确认 3有异议 4轮空',
  `submit_member_id` bigint DEFAULT NULL COMMENT '录分人',
  `submit_side` char(1) DEFAULT NULL COMMENT '录分方',
  `submit_time` datetime DEFAULT NULL COMMENT '录分时间',
  `confirm_member_id` bigint DEFAULT NULL COMMENT '确认人',
  `confirm_time` datetime DEFAULT NULL COMMENT '确认时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_event_round` (`event_id`,`round_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事对阵桌';

DROP TABLE IF EXISTS `gd_credit_log`;
CREATE TABLE `gd_credit_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `match_id` bigint DEFAULT NULL COMMENT '约局',
  `credit_type` tinyint NOT NULL COMMENT '1爽约 2临时退出 3按时完赛 4申诉退回 5后台调整',
  `change_score` int NOT NULL COMMENT '变动分值',
  `after_score` int DEFAULT NULL COMMENT '变动后',
  `reason` varchar(255) DEFAULT NULL COMMENT '原因',
  `reporter_id` bigint DEFAULT NULL COMMENT '记录人(会员)',
  `status` tinyint DEFAULT 0 COMMENT '0有效 1申诉中 2申诉通过 3申诉驳回',
  `appeal_reason` varchar(255) DEFAULT NULL COMMENT '申诉理由',
  `appeal_time` datetime DEFAULT NULL COMMENT '申诉时间',
  `handle_by` varchar(64) DEFAULT NULL COMMENT '处理人',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `handle_remark` varchar(255) DEFAULT NULL COMMENT '处理意见',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='约局信用记录';

DROP TABLE IF EXISTS `gd_base_table`;
CREATE TABLE `gd_base_table` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `base_id` bigint NOT NULL COMMENT '基地',
  `table_name` varchar(50) NOT NULL COMMENT '牌桌名称',
  `table_type` tinyint DEFAULT 1 COMMENT '1大厅 2包间',
  `capacity` int DEFAULT 4 COMMENT '容纳人数',
  `price` decimal(10,2) DEFAULT NULL COMMENT '台费(元/小时)',
  `status` tinyint DEFAULT 0 COMMENT '0可用 1停用',
  `sort` int DEFAULT 0 COMMENT '排序',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_base` (`base_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='基地牌桌';

DROP TABLE IF EXISTS `gd_table_booking`;
CREATE TABLE `gd_table_booking` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `booking_no` varchar(40) NOT NULL COMMENT '预约单号',
  `base_id` bigint NOT NULL COMMENT '基地',
  `table_id` bigint NOT NULL COMMENT '牌桌',
  `member_id` bigint NOT NULL COMMENT '预约会员',
  `match_id` bigint DEFAULT NULL COMMENT '关联约局',
  `book_date` date NOT NULL COMMENT '预约日期',
  `slot` varchar(20) NOT NULL COMMENT '时段',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `people` int DEFAULT 4 COMMENT '人数',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `status` tinyint DEFAULT 0 COMMENT '0待到店 1已到店 2已取消 3已过期',
  `checkin_time` datetime DEFAULT NULL COMMENT '到店时间',
  `checkin_by` varchar(100) DEFAULT NULL COMMENT '核销人',
  `verify_record_id` bigint DEFAULT NULL COMMENT '核销记录',
  `cancel_reason` varchar(255) DEFAULT NULL COMMENT '取消原因',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `fee_mode` tinyint DEFAULT NULL COMMENT '台费方式 1按小时 2按局',
  `fee_qty` decimal(6,1) DEFAULT NULL COMMENT '计费数量(小时或局数)',
  `fee_amount` decimal(10,2) DEFAULT NULL COMMENT '台费金额',
  `fee_status` tinyint DEFAULT 0 COMMENT '0未结算 1待支付 2已支付 3线下收款 4免收',
  `fee_channel` tinyint DEFAULT NULL COMMENT '支付渠道',
  `fee_time` datetime DEFAULT NULL COMMENT '台费支付时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_no` (`booking_no`),
  KEY `idx_table_date` (`table_id`,`book_date`,`slot`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='牌桌时段预约';

-- ---------------------------- 初始化数据 ----------------------------
INSERT INTO `sys_user` (`id`,`username`,`nickname`,`password`,`phone`,`email`,`gender`,`status`,`remark`,`create_by`,`create_time`) VALUES
(1,'admin','超级管理员','$2a$10$mUiZZVpszhBC.abYcbOWEu3LE.CdFcHat4N8tMRZcAhReJiGpXk/2','13900000000','admin@guandan.com',1,0,'系统内置超级管理员','system',NOW()),
(2,'yunying','运营小王','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2','13900000001','yy@guandan.com',2,0,'运营人员，负责赛事课程与营销','admin',NOW()),
(3,'kefu','客服小李','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2','13900000002','kf@guandan.com',1,0,'客服人员，只读+审核','admin',NOW()),
(4,'baseowner','新街口张馆长','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2','13900000003','owner@guandan.com',1,0,'基地馆长：仅可查看与核销本基地数据','admin',NOW());

UPDATE `sys_user` SET `base_id` = 1 WHERE `id` = 4;
INSERT INTO `sys_role` (`id`,`role_name`,`role_key`,`sort`,`status`,`remark`,`create_by`,`create_time`) VALUES
(1,'超级管理员','admin',1,0,'拥有全部权限','system',NOW()),
(2,'运营人员','operator',2,0,'业务运营全部权限，无系统管理','admin',NOW()),
(3,'客服审核','service',3,0,'查看业务数据、审核入驻申请','admin',NOW()),
(4,'基地馆长','baseowner',4,0,'合作基地负责人：数据范围限定为所属基地，可扫码核销与查看会员持卡、订单、约局','admin',NOW());

INSERT INTO `sys_user_role` (`user_id`,`role_id`) VALUES
(1,1),
(2,2),
(3,3),
(4,4);

DROP TABLE IF EXISTS `gd_match_review`;
CREATE TABLE `gd_match_review` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `match_id` bigint NOT NULL COMMENT '约局',
  `reviewer_id` bigint NOT NULL COMMENT '评价人',
  `target_id` bigint NOT NULL COMMENT '被评价人',
  `punctual` tinyint NOT NULL COMMENT '守时(1-5星)',
  `manner` tinyint NOT NULL COMMENT '牌品(1-5星)',
  `skill` tinyint NOT NULL COMMENT '牌技(1-5星)',
  `tags` varchar(200) DEFAULT NULL COMMENT '标签,逗号分隔',
  `content` varchar(200) DEFAULT NULL COMMENT '评价内容',
  `status` tinyint DEFAULT 0 COMMENT '0显示 1隐藏',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review` (`match_id`,`reviewer_id`,`target_id`),
  KEY `idx_target` (`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='局后互评';

DROP TABLE IF EXISTS `gd_member_follow`;
CREATE TABLE `gd_member_follow` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `follow_id` bigint NOT NULL COMMENT '关注对象',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follow` (`member_id`,`follow_id`),
  KEY `idx_follow` (`follow_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='牌友关注';

DROP TABLE IF EXISTS `gd_sign_in`;
CREATE TABLE `gd_sign_in` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `sign_date` date NOT NULL COMMENT '签到日期',
  `streak` int DEFAULT 1 COMMENT '连续签到天数',
  `beans` int DEFAULT 0 COMMENT '获得掼豆',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_date` (`member_id`,`sign_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='每日签到';

DROP TABLE IF EXISTS `gd_bean_log`;
CREATE TABLE `gd_bean_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `change_beans` int NOT NULL COMMENT '变动掼豆',
  `after_beans` int DEFAULT 0 COMMENT '变动后余额',
  `source_type` tinyint NOT NULL COMMENT '来源 1签到 2任务 3兑换 4后台调整 5回退',
  `task_code` varchar(20) DEFAULT NULL COMMENT '任务编码',
  `biz_id` bigint DEFAULT NULL COMMENT '业务ID',
  `remark` varchar(200) DEFAULT NULL COMMENT '说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`),
  KEY `idx_task` (`member_id`,`task_code`,`biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='掼豆流水';

DROP TABLE IF EXISTS `gd_activity`;
CREATE TABLE `gd_activity` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '活动名称',
  `activity_type` tinyint NOT NULL COMMENT '1拼团开卡 2限时领券 3集赞解锁',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面',
  `card_type_id` bigint DEFAULT NULL COMMENT '拼团会员卡类型',
  `group_size` int DEFAULT NULL COMMENT '成团人数',
  `group_price` decimal(10,2) DEFAULT NULL COMMENT '拼团价',
  `group_hours` int DEFAULT 24 COMMENT '成团时限(小时)',
  `coupon_template_id` bigint DEFAULT NULL COMMENT '领券模板',
  `per_limit` int DEFAULT 1 COMMENT '每人限领/限发起',
  `like_target` int DEFAULT NULL COMMENT '集赞目标数',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `joined_count` int DEFAULT 0 COMMENT '参与人次',
  `description` varchar(1000) DEFAULT NULL COMMENT '活动说明',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '0上架 1下架',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_time` (`start_time`,`end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='营销活动';

DROP TABLE IF EXISTS `gd_group_team`;
CREATE TABLE `gd_group_team` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `team_no` varchar(40) NOT NULL COMMENT '团号',
  `activity_id` bigint NOT NULL COMMENT '活动',
  `leader_id` bigint NOT NULL COMMENT '团长',
  `group_size` int NOT NULL COMMENT '成团人数',
  `joined_count` int DEFAULT 0 COMMENT '已支付参团人数',
  `status` tinyint DEFAULT 0 COMMENT '0拼团中 1已成团 2未成团',
  `expire_time` datetime NOT NULL COMMENT '截止时间',
  `success_time` datetime DEFAULT NULL COMMENT '成团时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_team_no` (`team_no`),
  KEY `idx_activity` (`activity_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='拼团团队';

DROP TABLE IF EXISTS `gd_article`;
CREATE TABLE `gd_article` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(100) NOT NULL COMMENT '标题',
  `category` tinyint NOT NULL COMMENT '分类',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面',
  `summary` varchar(300) DEFAULT NULL COMMENT '摘要',
  `content` text COMMENT '正文(## 小标题, - 列表)',
  `author` varchar(50) DEFAULT NULL COMMENT '作者',
  `course_id` bigint DEFAULT NULL COMMENT '关联认证课程',
  `view_count` int DEFAULT 0 COMMENT '阅读数',
  `recommend` tinyint DEFAULT 0 COMMENT '是否推荐',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '0发布 1下线',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_category` (`category`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='掼蛋学堂文章';

DROP TABLE IF EXISTS `gd_recharge_plan`;
CREATE TABLE `gd_recharge_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(50) NOT NULL COMMENT '套餐名称',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '充值金额',
  `gift_amount` decimal(10,2) DEFAULT 0.00 COMMENT '赠送金额',
  `description` varchar(255) DEFAULT NULL COMMENT '说明',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '0上架 1下架',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='储值充值套餐';

DROP TABLE IF EXISTS `gd_recharge_order`;
CREATE TABLE `gd_recharge_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(40) NOT NULL COMMENT '订单号',
  `member_id` bigint NOT NULL COMMENT '会员',
  `plan_id` bigint DEFAULT NULL COMMENT '套餐',
  `plan_name` varchar(50) DEFAULT NULL COMMENT '套餐名称',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '充值金额',
  `gift_amount` decimal(10,2) DEFAULT 0.00 COMMENT '赠送金额',
  `pay_status` tinyint DEFAULT 0 COMMENT '0待支付 1已支付 2已取消 3已退款',
  `pay_channel` tinyint DEFAULT NULL COMMENT '支付渠道',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `transaction_no` varchar(64) DEFAULT NULL COMMENT '支付流水号',
  `refund_amount` decimal(10,2) DEFAULT NULL COMMENT '退款金额',
  `refund_time` datetime DEFAULT NULL COMMENT '退款时间',
  `refund_reason` varchar(255) DEFAULT NULL COMMENT '退款原因',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='储值充值订单';

DROP TABLE IF EXISTS `gd_balance_log`;
CREATE TABLE `gd_balance_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `change_amount` decimal(10,2) NOT NULL COMMENT '变动金额',
  `after_amount` decimal(10,2) NOT NULL COMMENT '变动后余额',
  `biz_type` tinyint NOT NULL COMMENT '1充值 2充值赠送 3开卡 4商品 5台费 6充值退款 7后台调整 8消费退回',
  `biz_no` varchar(40) DEFAULT NULL COMMENT '业务单号',
  `remark` varchar(255) DEFAULT NULL COMMENT '说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='储值余额流水';

DROP TABLE IF EXISTS `gd_like_task`;
CREATE TABLE `gd_like_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `activity_id` bigint NOT NULL COMMENT '活动',
  `member_id` bigint NOT NULL COMMENT '发起会员',
  `target` int NOT NULL COMMENT '目标赞数',
  `liked_count` int DEFAULT 0 COMMENT '已获赞数',
  `status` tinyint DEFAULT 0 COMMENT '0进行中 1已解锁 2已过期',
  `expire_time` datetime NOT NULL COMMENT '截止时间',
  `unlock_time` datetime DEFAULT NULL COMMENT '解锁时间',
  `coupon_id` bigint DEFAULT NULL COMMENT '解锁获得的券',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_activity_member` (`activity_id`,`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='集赞任务';

DROP TABLE IF EXISTS `gd_like_record`;
CREATE TABLE `gd_like_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` bigint NOT NULL COMMENT '集赞任务',
  `member_id` bigint NOT NULL COMMENT '点赞会员',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_like` (`task_id`,`member_id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='集赞点赞记录';

DROP TABLE IF EXISTS `gd_merchant`;
CREATE TABLE `gd_merchant` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '商家名称',
  `category` tinyint DEFAULT 4 COMMENT '类目',
  `logo` varchar(255) DEFAULT NULL COMMENT 'Logo',
  `contact` varchar(50) DEFAULT NULL COMMENT '联系人',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `city` varchar(50) DEFAULT NULL COMMENT '城市',
  `address` varchar(255) DEFAULT NULL COMMENT '地址',
  `base_id` bigint DEFAULT NULL COMMENT '合作基地',
  `owner_id` bigint DEFAULT NULL COMMENT '负责人会员',
  `commission_rate` decimal(5,2) DEFAULT 10.00 COMMENT '平台抽成比例(%)',
  `settle_account` varchar(255) DEFAULT NULL COMMENT '结算收款账户',
  `intro` varchar(1000) DEFAULT NULL COMMENT '商家介绍',
  `license_img` varchar(255) DEFAULT NULL COMMENT '营业执照',
  `status` tinyint DEFAULT 0 COMMENT '0待审核 1已入驻 2已驳回 3已停业',
  `audit_remark` varchar(255) DEFAULT NULL COMMENT '审核意见',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_owner` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='入驻商家';

DROP TABLE IF EXISTS `gd_merchant_goods`;
CREATE TABLE `gd_merchant_goods` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `merchant_id` bigint NOT NULL COMMENT '商家',
  `name` varchar(100) NOT NULL COMMENT '商品名称',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面',
  `price` decimal(10,2) NOT NULL COMMENT '售价',
  `origin_price` decimal(10,2) DEFAULT NULL COMMENT '原价',
  `stock` int DEFAULT 0 COMMENT '库存',
  `sold_count` int DEFAULT 0 COMMENT '已售',
  `valid_days` int DEFAULT 30 COMMENT '购买后有效天数',
  `description` varchar(1000) DEFAULT NULL COMMENT '商品说明',
  `audit_status` tinyint DEFAULT 0 COMMENT '0待审核 1已通过 2已驳回',
  `audit_remark` varchar(255) DEFAULT NULL COMMENT '审核意见',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '0上架 1下架',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_merchant` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商家商品';

DROP TABLE IF EXISTS `gd_goods_order`;
CREATE TABLE `gd_goods_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(40) NOT NULL COMMENT '订单号',
  `member_id` bigint NOT NULL COMMENT '会员',
  `merchant_id` bigint NOT NULL COMMENT '商家',
  `goods_id` bigint NOT NULL COMMENT '商品',
  `goods_name` varchar(100) DEFAULT NULL COMMENT '商品名称',
  `quantity` int DEFAULT 1 COMMENT '数量',
  `amount` decimal(10,2) NOT NULL COMMENT '金额',
  `pay_status` tinyint DEFAULT 0 COMMENT '0待支付 1已支付 2已取消 3已退款',
  `pay_channel` tinyint DEFAULT NULL COMMENT '支付渠道',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `transaction_no` varchar(64) DEFAULT NULL COMMENT '支付流水号',
  `verify_code` varchar(12) DEFAULT NULL COMMENT '核销码',
  `verify_status` tinyint DEFAULT 0 COMMENT '0未使用 1已核销 2已退款',
  `verify_time` datetime DEFAULT NULL COMMENT '核销时间',
  `verify_by` varchar(64) DEFAULT NULL COMMENT '核销人',
  `expire_time` datetime DEFAULT NULL COMMENT '有效期至',
  `commission_amount` decimal(10,2) DEFAULT NULL COMMENT '平台抽成',
  `settle_id` bigint DEFAULT NULL COMMENT '结算单',
  `refund_reason` varchar(255) DEFAULT NULL COMMENT '退款原因',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_verify_code` (`verify_code`),
  KEY `idx_member` (`member_id`),
  KEY `idx_merchant` (`merchant_id`,`verify_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品订单';

DROP TABLE IF EXISTS `gd_settlement`;
CREATE TABLE `gd_settlement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `settle_no` varchar(40) NOT NULL COMMENT '结算单号',
  `merchant_id` bigint NOT NULL COMMENT '商家',
  `period` varchar(7) NOT NULL COMMENT '结算月份',
  `order_count` int DEFAULT 0 COMMENT '订单数',
  `gross_amount` decimal(12,2) DEFAULT 0.00 COMMENT '核销总额',
  `commission_amount` decimal(12,2) DEFAULT 0.00 COMMENT '平台抽成',
  `net_amount` decimal(12,2) DEFAULT 0.00 COMMENT '应结金额',
  `status` tinyint DEFAULT 0 COMMENT '0待打款 1已打款',
  `pay_time` datetime DEFAULT NULL COMMENT '打款时间',
  `pay_remark` varchar(255) DEFAULT NULL COMMENT '打款备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_settle_no` (`settle_no`),
  UNIQUE KEY `uk_merchant_period` (`merchant_id`,`period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商家结算单';

DROP TABLE IF EXISTS `gd_score_game`;
CREATE TABLE `gd_score_game` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '创建人',
  `title` varchar(100) DEFAULT NULL COMMENT '标题',
  `team_a` varchar(50) NOT NULL COMMENT 'A队名称',
  `team_b` varchar(50) NOT NULL COMMENT 'B队名称',
  `players` varchar(200) DEFAULT NULL COMMENT '玩家(逗号分隔)',
  `level_a` int DEFAULT 2 COMMENT 'A队当前级(2-14)',
  `level_b` int DEFAULT 2 COMMENT 'B队当前级(2-14)',
  `play_level` int DEFAULT 2 COMMENT '本局打的级',
  `round_count` int DEFAULT 0 COMMENT '已打局数',
  `winner` varchar(1) DEFAULT NULL COMMENT '获胜方 A/B',
  `match_id` bigint DEFAULT NULL COMMENT '关联约局',
  `status` tinyint DEFAULT 0 COMMENT '0进行中 1已结束',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='日常记分';

DROP TABLE IF EXISTS `gd_score_round`;
CREATE TABLE `gd_score_round` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `game_id` bigint NOT NULL COMMENT '记分',
  `round_no` int NOT NULL COMMENT '第几局',
  `win_side` varchar(1) NOT NULL COMMENT '头游所在方 A/B',
  `result` tinyint NOT NULL COMMENT '1双上 2头游+三游 3头游+末游',
  `play_level` int DEFAULT NULL COMMENT '本局打的级',
  `level_a` int DEFAULT NULL COMMENT '本局后A队级',
  `level_b` int DEFAULT NULL COMMENT '本局后B队级',
  `note` varchar(100) DEFAULT NULL COMMENT '说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_game` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='记分明细';

INSERT INTO `sys_menu` (`id`,`parent_id`,`menu_name`,`menu_type`,`path`,`component`,`perms`,`icon`,`sort`,`visible`,`status`,`create_by`,`create_time`) VALUES
(1,0,'工作台','M','/home',NULL,NULL,'House',1,0,0,'system',NOW()),
(2,1,'数据概览','C','dashboard','dashboard/index','gd:dashboard:view','DataAnalysis',1,0,0,'system',NOW()),
(3,0,'会员与订单','M','/member',NULL,NULL,'UserFilled',2,0,0,'system',NOW()),
(4,3,'会员用户','C','member','gd/member/index','gd:member:list','User',1,0,0,'system',NOW()),
(5,4,'查询','F',NULL,NULL,'gd:member:query',NULL,1,0,0,'system',NOW()),
(6,4,'新增','F',NULL,NULL,'gd:member:add',NULL,2,0,0,'system',NOW()),
(7,4,'修改','F',NULL,NULL,'gd:member:edit',NULL,3,0,0,'system',NOW()),
(8,4,'删除','F',NULL,NULL,'gd:member:remove',NULL,4,0,0,'system',NOW()),
(9,4,'导出','F',NULL,NULL,'gd:member:export',NULL,5,0,0,'system',NOW()),
(10,4,'导入','F',NULL,NULL,'gd:member:import',NULL,6,0,0,'system',NOW()),
(11,4,'积分调整','F',NULL,NULL,'gd:member:points',NULL,7,0,0,'system',NOW()),
(12,4,'段位修改','F',NULL,NULL,'gd:member:rank',NULL,8,0,0,'system',NOW()),
(13,3,'会员卡类型','C','cardType','gd/cardType/index','gd:cardType:list','Postcard',2,0,0,'system',NOW()),
(14,13,'查询','F',NULL,NULL,'gd:cardType:query',NULL,1,0,0,'system',NOW()),
(15,13,'新增','F',NULL,NULL,'gd:cardType:add',NULL,2,0,0,'system',NOW()),
(16,13,'修改','F',NULL,NULL,'gd:cardType:edit',NULL,3,0,0,'system',NOW()),
(17,13,'删除','F',NULL,NULL,'gd:cardType:remove',NULL,4,0,0,'system',NOW()),
(18,13,'导出','F',NULL,NULL,'gd:cardType:export',NULL,5,0,0,'system',NOW()),
(19,13,'导入','F',NULL,NULL,'gd:cardType:import',NULL,6,0,0,'system',NOW()),
(20,3,'开卡订单','C','cardOrder','gd/cardOrder/index','gd:cardOrder:list','Tickets',3,0,0,'system',NOW()),
(21,20,'查询','F',NULL,NULL,'gd:cardOrder:query',NULL,1,0,0,'system',NOW()),
(22,20,'代客下单','F',NULL,NULL,'gd:cardOrder:add',NULL,2,0,0,'system',NOW()),
(23,20,'修改','F',NULL,NULL,'gd:cardOrder:edit',NULL,3,0,0,'system',NOW()),
(24,20,'删除','F',NULL,NULL,'gd:cardOrder:remove',NULL,4,0,0,'system',NOW()),
(25,20,'导出','F',NULL,NULL,'gd:cardOrder:export',NULL,5,0,0,'system',NOW()),
(26,20,'确认收款','F',NULL,NULL,'gd:cardOrder:confirm',NULL,6,0,0,'system',NOW()),
(27,3,'会员持卡','C','memberCard','gd/memberCard/index','gd:memberCard:list','CreditCard',4,0,0,'system',NOW()),
(28,27,'查询','F',NULL,NULL,'gd:memberCard:query',NULL,1,0,0,'system',NOW()),
(29,27,'修改','F',NULL,NULL,'gd:memberCard:edit',NULL,2,0,0,'system',NOW()),
(30,27,'删除','F',NULL,NULL,'gd:memberCard:remove',NULL,3,0,0,'system',NOW()),
(31,27,'导出','F',NULL,NULL,'gd:memberCard:export',NULL,4,0,0,'system',NOW()),
(32,27,'后台扣次','F',NULL,NULL,'gd:memberCard:verify',NULL,5,0,0,'system',NOW()),
(33,27,'调整次数','F',NULL,NULL,'gd:memberCard:adjust',NULL,6,0,0,'system',NOW()),
(314,3,'充值套餐','C','rechargePlan','gd/rechargePlan/index','gd:rechargePlan:list','Wallet',7,0,0,'system',NOW()),
(315,314,'查询','F',NULL,NULL,'gd:rechargePlan:query',NULL,1,0,0,'system',NOW()),
(316,314,'新增','F',NULL,NULL,'gd:rechargePlan:add',NULL,2,0,0,'system',NOW()),
(317,314,'修改','F',NULL,NULL,'gd:rechargePlan:edit',NULL,3,0,0,'system',NOW()),
(318,314,'删除','F',NULL,NULL,'gd:rechargePlan:remove',NULL,4,0,0,'system',NOW()),
(319,314,'导出','F',NULL,NULL,'gd:rechargePlan:export',NULL,5,0,0,'system',NOW()),
(320,314,'导入','F',NULL,NULL,'gd:rechargePlan:import',NULL,6,0,0,'system',NOW()),
(321,3,'充值订单','C','rechargeOrder','gd/rechargeOrder/index','gd:rechargeOrder:list','Money',8,0,0,'system',NOW()),
(322,321,'查询','F',NULL,NULL,'gd:rechargeOrder:query',NULL,1,0,0,'system',NOW()),
(323,321,'导出','F',NULL,NULL,'gd:rechargeOrder:export',NULL,2,0,0,'system',NOW()),
(324,321,'退款','F',NULL,NULL,'gd:rechargeOrder:refund',NULL,3,0,0,'system',NOW()),
(325,3,'余额流水','C','balanceLog','gd/balanceLog/index','gd:balanceLog:list','Coin',9,0,0,'system',NOW()),
(326,325,'查询','F',NULL,NULL,'gd:balanceLog:query',NULL,1,0,0,'system',NOW()),
(327,325,'调整余额','F',NULL,NULL,'gd:balanceLog:add',NULL,2,0,0,'system',NOW()),
(328,325,'导出','F',NULL,NULL,'gd:balanceLog:export',NULL,3,0,0,'system',NOW()),
(34,3,'核销记录','C','verifyRecord','gd/verifyRecord/index','gd:verifyRecord:list','Finished',5,0,0,'system',NOW()),
(35,34,'查询','F',NULL,NULL,'gd:verifyRecord:query',NULL,1,0,0,'system',NOW()),
(36,34,'删除','F',NULL,NULL,'gd:verifyRecord:remove',NULL,2,0,0,'system',NOW()),
(37,34,'导出','F',NULL,NULL,'gd:verifyRecord:export',NULL,3,0,0,'system',NOW()),
(38,34,'扫码核销','F',NULL,NULL,'gd:verifyRecord:scan',NULL,4,0,0,'system',NOW()),
(39,34,'撤销核销','F',NULL,NULL,'gd:verifyRecord:revoke',NULL,5,0,0,'system',NOW()),
(40,0,'基地管理','M','/base',NULL,NULL,'OfficeBuilding',3,0,0,'system',NOW()),
(41,40,'基地信息','C','base','gd/base/index','gd:base:list','Shop',1,0,0,'system',NOW()),
(42,41,'查询','F',NULL,NULL,'gd:base:query',NULL,1,0,0,'system',NOW()),
(43,41,'新增','F',NULL,NULL,'gd:base:add',NULL,2,0,0,'system',NOW()),
(44,41,'修改','F',NULL,NULL,'gd:base:edit',NULL,3,0,0,'system',NOW()),
(45,41,'删除','F',NULL,NULL,'gd:base:remove',NULL,4,0,0,'system',NOW()),
(46,41,'导出','F',NULL,NULL,'gd:base:export',NULL,5,0,0,'system',NOW()),
(47,41,'导入','F',NULL,NULL,'gd:base:import',NULL,6,0,0,'system',NOW()),
(48,40,'入驻申请','C','baseApply','gd/baseApply/index','gd:baseApply:list','DocumentChecked',2,0,0,'system',NOW()),
(49,48,'查询','F',NULL,NULL,'gd:baseApply:query',NULL,1,0,0,'system',NOW()),
(50,48,'删除','F',NULL,NULL,'gd:baseApply:remove',NULL,2,0,0,'system',NOW()),
(51,48,'导出','F',NULL,NULL,'gd:baseApply:export',NULL,3,0,0,'system',NOW()),
(52,48,'审核','F',NULL,NULL,'gd:baseApply:audit',NULL,4,0,0,'system',NOW()),
(53,40,'牌桌管理','C','baseTable','gd/baseTable/index','gd:baseTable:list','Grid',3,0,0,'system',NOW()),
(54,53,'查询','F',NULL,NULL,'gd:baseTable:query',NULL,1,0,0,'system',NOW()),
(55,53,'新增','F',NULL,NULL,'gd:baseTable:add',NULL,2,0,0,'system',NOW()),
(56,53,'修改','F',NULL,NULL,'gd:baseTable:edit',NULL,3,0,0,'system',NOW()),
(57,53,'删除','F',NULL,NULL,'gd:baseTable:remove',NULL,4,0,0,'system',NOW()),
(58,53,'导出','F',NULL,NULL,'gd:baseTable:export',NULL,5,0,0,'system',NOW()),
(59,40,'牌桌预约','C','tableBooking','gd/tableBooking/index','gd:tableBooking:list','Calendar',4,0,0,'system',NOW()),
(60,59,'查询','F',NULL,NULL,'gd:tableBooking:query',NULL,1,0,0,'system',NOW()),
(61,59,'代客预约','F',NULL,NULL,'gd:tableBooking:add',NULL,2,0,0,'system',NOW()),
(62,59,'修改','F',NULL,NULL,'gd:tableBooking:edit',NULL,3,0,0,'system',NOW()),
(63,59,'删除','F',NULL,NULL,'gd:tableBooking:remove',NULL,4,0,0,'system',NOW()),
(64,59,'导出','F',NULL,NULL,'gd:tableBooking:export',NULL,5,0,0,'system',NOW()),
(65,59,'到店签到','F',NULL,NULL,'gd:tableBooking:checkin',NULL,6,0,0,'system',NOW()),
(66,59,'取消预约','F',NULL,NULL,'gd:tableBooking:cancel',NULL,7,0,0,'system',NOW()),
(329,59,'台费结算','F',NULL,NULL,'gd:tableBooking:fee',NULL,8,0,0,'system',NOW()),
(67,0,'约搭子','M','/match',NULL,NULL,'Connection',4,0,0,'system',NOW()),
(68,67,'约局管理','C','match','gd/match/index','gd:match:list','ChatDotRound',1,0,0,'system',NOW()),
(69,68,'查询','F',NULL,NULL,'gd:match:query',NULL,1,0,0,'system',NOW()),
(70,68,'新增','F',NULL,NULL,'gd:match:add',NULL,2,0,0,'system',NOW()),
(71,68,'修改','F',NULL,NULL,'gd:match:edit',NULL,3,0,0,'system',NOW()),
(72,68,'删除','F',NULL,NULL,'gd:match:remove',NULL,4,0,0,'system',NOW()),
(73,68,'导出','F',NULL,NULL,'gd:match:export',NULL,5,0,0,'system',NOW()),
(74,68,'导入','F',NULL,NULL,'gd:match:import',NULL,6,0,0,'system',NOW()),
(75,67,'报名记录','C','matchMember','gd/matchMember/index','gd:matchMember:list','List',2,0,0,'system',NOW()),
(76,75,'查询','F',NULL,NULL,'gd:matchMember:query',NULL,1,0,0,'system',NOW()),
(77,75,'删除','F',NULL,NULL,'gd:matchMember:remove',NULL,2,0,0,'system',NOW()),
(78,75,'导出','F',NULL,NULL,'gd:matchMember:export',NULL,3,0,0,'system',NOW()),
(79,67,'消息通知','C','message','gd/message/index','gd:message:list','Bell',3,0,0,'system',NOW()),
(80,79,'查询','F',NULL,NULL,'gd:message:query',NULL,1,0,0,'system',NOW()),
(81,79,'发送通知','F',NULL,NULL,'gd:message:add',NULL,2,0,0,'system',NOW()),
(82,79,'删除','F',NULL,NULL,'gd:message:remove',NULL,3,0,0,'system',NOW()),
(83,79,'导出','F',NULL,NULL,'gd:message:export',NULL,4,0,0,'system',NOW()),
(84,67,'信用记录','C','creditLog','gd/creditLog/index','gd:creditLog:list','Stamp',4,0,0,'system',NOW()),
(85,84,'查询','F',NULL,NULL,'gd:creditLog:query',NULL,1,0,0,'system',NOW()),
(86,84,'调整信用分','F',NULL,NULL,'gd:creditLog:add',NULL,2,0,0,'system',NOW()),
(87,84,'删除','F',NULL,NULL,'gd:creditLog:remove',NULL,3,0,0,'system',NOW()),
(88,84,'导出','F',NULL,NULL,'gd:creditLog:export',NULL,4,0,0,'system',NOW()),
(89,84,'申诉处理','F',NULL,NULL,'gd:creditLog:handle',NULL,5,0,0,'system',NOW()),
(90,67,'局后互评','C','matchReview','gd/matchReview/index','gd:matchReview:list','Star',5,0,0,'system',NOW()),
(91,90,'查询','F',NULL,NULL,'gd:matchReview:query',NULL,1,0,0,'system',NOW()),
(92,90,'隐藏/显示','F',NULL,NULL,'gd:matchReview:edit',NULL,2,0,0,'system',NOW()),
(93,90,'删除','F',NULL,NULL,'gd:matchReview:remove',NULL,3,0,0,'system',NOW()),
(94,90,'导出','F',NULL,NULL,'gd:matchReview:export',NULL,4,0,0,'system',NOW()),
(95,67,'牌友关系','C','memberFollow','gd/memberFollow/index','gd:memberFollow:list','Share',6,0,0,'system',NOW()),
(96,95,'查询','F',NULL,NULL,'gd:memberFollow:query',NULL,1,0,0,'system',NOW()),
(97,95,'解除关注','F',NULL,NULL,'gd:memberFollow:remove',NULL,2,0,0,'system',NOW()),
(98,95,'导出','F',NULL,NULL,'gd:memberFollow:export',NULL,3,0,0,'system',NOW()),
(99,0,'赛事课程','M','/event',NULL,NULL,'Trophy',5,0,0,'system',NOW()),
(100,99,'赛事管理','C','event','gd/event/index','gd:event:list','Trophy',1,0,0,'system',NOW()),
(101,100,'查询','F',NULL,NULL,'gd:event:query',NULL,1,0,0,'system',NOW()),
(102,100,'新增','F',NULL,NULL,'gd:event:add',NULL,2,0,0,'system',NOW()),
(103,100,'修改','F',NULL,NULL,'gd:event:edit',NULL,3,0,0,'system',NOW()),
(104,100,'删除','F',NULL,NULL,'gd:event:remove',NULL,4,0,0,'system',NOW()),
(105,100,'导出','F',NULL,NULL,'gd:event:export',NULL,5,0,0,'system',NOW()),
(106,100,'导入','F',NULL,NULL,'gd:event:import',NULL,6,0,0,'system',NOW()),
(107,99,'赛事报名','C','eventSignup','gd/eventSignup/index','gd:eventSignup:list','Tickets',2,0,0,'system',NOW()),
(108,107,'查询','F',NULL,NULL,'gd:eventSignup:query',NULL,1,0,0,'system',NOW()),
(109,107,'新增','F',NULL,NULL,'gd:eventSignup:add',NULL,2,0,0,'system',NOW()),
(110,107,'修改','F',NULL,NULL,'gd:eventSignup:edit',NULL,3,0,0,'system',NOW()),
(111,107,'删除','F',NULL,NULL,'gd:eventSignup:remove',NULL,4,0,0,'system',NOW()),
(112,107,'导出','F',NULL,NULL,'gd:eventSignup:export',NULL,5,0,0,'system',NOW()),
(113,107,'导入','F',NULL,NULL,'gd:eventSignup:import',NULL,6,0,0,'system',NOW()),
(114,99,'编排计分','C','eventArrange','gd/eventArrange/index','gd:eventArrange:list','Operation',3,0,0,'system',NOW()),
(115,114,'编排对阵','F',NULL,NULL,'gd:eventArrange:arrange',NULL,1,0,0,'system',NOW()),
(116,114,'裁判录分','F',NULL,NULL,'gd:eventArrange:score',NULL,2,0,0,'system',NOW()),
(117,114,'结束发积分','F',NULL,NULL,'gd:eventArrange:finish',NULL,3,0,0,'system',NOW()),
(118,99,'成绩积分录入','C','eventScore','gd/eventScore/index','gd:eventScore:list','Medal',4,0,0,'system',NOW()),
(119,118,'查询','F',NULL,NULL,'gd:eventScore:query',NULL,1,0,0,'system',NOW()),
(120,118,'新增','F',NULL,NULL,'gd:eventScore:add',NULL,2,0,0,'system',NOW()),
(121,118,'修改','F',NULL,NULL,'gd:eventScore:edit',NULL,3,0,0,'system',NOW()),
(122,118,'删除','F',NULL,NULL,'gd:eventScore:remove',NULL,4,0,0,'system',NOW()),
(123,118,'导出','F',NULL,NULL,'gd:eventScore:export',NULL,5,0,0,'system',NOW()),
(124,118,'导入','F',NULL,NULL,'gd:eventScore:import',NULL,6,0,0,'system',NOW()),
(125,99,'认证课程','C','course','gd/course/index','gd:course:list','Reading',4,0,0,'system',NOW()),
(126,125,'查询','F',NULL,NULL,'gd:course:query',NULL,1,0,0,'system',NOW()),
(127,125,'新增','F',NULL,NULL,'gd:course:add',NULL,2,0,0,'system',NOW()),
(128,125,'修改','F',NULL,NULL,'gd:course:edit',NULL,3,0,0,'system',NOW()),
(129,125,'删除','F',NULL,NULL,'gd:course:remove',NULL,4,0,0,'system',NOW()),
(130,125,'导出','F',NULL,NULL,'gd:course:export',NULL,5,0,0,'system',NOW()),
(131,125,'导入','F',NULL,NULL,'gd:course:import',NULL,6,0,0,'system',NOW()),
(132,99,'课程报名','C','courseSignup','gd/courseSignup/index','gd:courseSignup:list','Notebook',5,0,0,'system',NOW()),
(133,132,'查询','F',NULL,NULL,'gd:courseSignup:query',NULL,1,0,0,'system',NOW()),
(134,132,'新增','F',NULL,NULL,'gd:courseSignup:add',NULL,2,0,0,'system',NOW()),
(135,132,'修改','F',NULL,NULL,'gd:courseSignup:edit',NULL,3,0,0,'system',NOW()),
(136,132,'删除','F',NULL,NULL,'gd:courseSignup:remove',NULL,4,0,0,'system',NOW()),
(137,132,'导出','F',NULL,NULL,'gd:courseSignup:export',NULL,5,0,0,'system',NOW()),
(138,132,'导入','F',NULL,NULL,'gd:courseSignup:import',NULL,6,0,0,'system',NOW()),
(139,99,'掼蛋学堂','C','article','gd/article/index','gd:article:list','Notebook',6,0,0,'system',NOW()),
(140,139,'查询','F',NULL,NULL,'gd:article:query',NULL,1,0,0,'system',NOW()),
(141,139,'新增','F',NULL,NULL,'gd:article:add',NULL,2,0,0,'system',NOW()),
(142,139,'修改','F',NULL,NULL,'gd:article:edit',NULL,3,0,0,'system',NOW()),
(143,139,'删除','F',NULL,NULL,'gd:article:remove',NULL,4,0,0,'system',NOW()),
(144,139,'导出','F',NULL,NULL,'gd:article:export',NULL,5,0,0,'system',NOW()),
(145,139,'导入','F',NULL,NULL,'gd:article:import',NULL,6,0,0,'system',NOW()),
(330,99,'日常记分','C','scoreGame','gd/scoreGame/index','gd:scoreGame:list','Tickets',7,0,0,'system',NOW()),
(331,330,'查询','F',NULL,NULL,'gd:scoreGame:query',NULL,1,0,0,'system',NOW()),
(332,330,'删除','F',NULL,NULL,'gd:scoreGame:remove',NULL,2,0,0,'system',NOW()),
(333,330,'导出','F',NULL,NULL,'gd:scoreGame:export',NULL,3,0,0,'system',NOW()),
(146,99,'积分流水','C','pointLog','gd/pointLog/index','gd:pointLog:list','Coin',6,0,0,'system',NOW()),
(147,146,'查询','F',NULL,NULL,'gd:pointLog:query',NULL,1,0,0,'system',NOW()),
(148,146,'导出','F',NULL,NULL,'gd:pointLog:export',NULL,2,0,0,'system',NOW()),
(149,99,'段位记录','C','rankLog','gd/rankLog/index','gd:rankLog:list','Histogram',7,0,0,'system',NOW()),
(150,149,'查询','F',NULL,NULL,'gd:rankLog:query',NULL,1,0,0,'system',NOW()),
(151,149,'导出','F',NULL,NULL,'gd:rankLog:export',NULL,2,0,0,'system',NOW()),
(152,0,'营销管理','M','/marketing',NULL,NULL,'Present',6,0,0,'system',NOW()),
(153,152,'轮播图','C','banner','gd/banner/index','gd:banner:list','Picture',1,0,0,'system',NOW()),
(154,153,'查询','F',NULL,NULL,'gd:banner:query',NULL,1,0,0,'system',NOW()),
(155,153,'新增','F',NULL,NULL,'gd:banner:add',NULL,2,0,0,'system',NOW()),
(156,153,'修改','F',NULL,NULL,'gd:banner:edit',NULL,3,0,0,'system',NOW()),
(157,153,'删除','F',NULL,NULL,'gd:banner:remove',NULL,4,0,0,'system',NOW()),
(158,153,'导出','F',NULL,NULL,'gd:banner:export',NULL,5,0,0,'system',NOW()),
(159,153,'导入','F',NULL,NULL,'gd:banner:import',NULL,6,0,0,'system',NOW()),
(160,152,'优惠券模板','C','couponTemplate','gd/couponTemplate/index','gd:couponTemplate:list','Discount',2,0,0,'system',NOW()),
(161,160,'查询','F',NULL,NULL,'gd:couponTemplate:query',NULL,1,0,0,'system',NOW()),
(162,160,'新增','F',NULL,NULL,'gd:couponTemplate:add',NULL,2,0,0,'system',NOW()),
(163,160,'修改','F',NULL,NULL,'gd:couponTemplate:edit',NULL,3,0,0,'system',NOW()),
(164,160,'删除','F',NULL,NULL,'gd:couponTemplate:remove',NULL,4,0,0,'system',NOW()),
(165,160,'导出','F',NULL,NULL,'gd:couponTemplate:export',NULL,5,0,0,'system',NOW()),
(166,160,'导入','F',NULL,NULL,'gd:couponTemplate:import',NULL,6,0,0,'system',NOW()),
(167,160,'发放','F',NULL,NULL,'gd:couponTemplate:issue',NULL,7,0,0,'system',NOW()),
(168,152,'会员优惠券','C','memberCoupon','gd/memberCoupon/index','gd:memberCoupon:list','Ticket',3,0,0,'system',NOW()),
(169,168,'查询','F',NULL,NULL,'gd:memberCoupon:query',NULL,1,0,0,'system',NOW()),
(170,168,'修改','F',NULL,NULL,'gd:memberCoupon:edit',NULL,2,0,0,'system',NOW()),
(171,168,'删除','F',NULL,NULL,'gd:memberCoupon:remove',NULL,3,0,0,'system',NOW()),
(172,168,'导出','F',NULL,NULL,'gd:memberCoupon:export',NULL,4,0,0,'system',NOW()),
(173,168,'核销','F',NULL,NULL,'gd:memberCoupon:verify',NULL,5,0,0,'system',NOW()),
(174,152,'邀请记录','C','inviteRecord','gd/inviteRecord/index','gd:inviteRecord:list','Share',4,0,0,'system',NOW()),
(175,174,'查询','F',NULL,NULL,'gd:inviteRecord:query',NULL,1,0,0,'system',NOW()),
(176,174,'删除','F',NULL,NULL,'gd:inviteRecord:remove',NULL,2,0,0,'system',NOW()),
(177,174,'导出','F',NULL,NULL,'gd:inviteRecord:export',NULL,3,0,0,'system',NOW()),
(178,152,'裂变数据','C','fission','gd/fission/index','gd:inviteRecord:list','TrendCharts',5,0,0,'system',NOW()),
(179,152,'营销活动','C','activity','gd/activity/index','gd:activity:list','Promotion',6,0,0,'system',NOW()),
(180,179,'查询','F',NULL,NULL,'gd:activity:query',NULL,1,0,0,'system',NOW()),
(181,179,'新增','F',NULL,NULL,'gd:activity:add',NULL,2,0,0,'system',NOW()),
(182,179,'修改','F',NULL,NULL,'gd:activity:edit',NULL,3,0,0,'system',NOW()),
(183,179,'删除','F',NULL,NULL,'gd:activity:remove',NULL,4,0,0,'system',NOW()),
(184,179,'导出','F',NULL,NULL,'gd:activity:export',NULL,5,0,0,'system',NOW()),
(185,179,'导入','F',NULL,NULL,'gd:activity:import',NULL,6,0,0,'system',NOW()),
(186,152,'拼团记录','C','groupTeam','gd/groupTeam/index','gd:groupTeam:list','UserFilled',7,0,0,'system',NOW()),
(187,186,'查询','F',NULL,NULL,'gd:groupTeam:query',NULL,1,0,0,'system',NOW()),
(188,186,'导出','F',NULL,NULL,'gd:groupTeam:export',NULL,2,0,0,'system',NOW()),
(189,152,'掼豆流水','C','beanLog','gd/beanLog/index','gd:beanLog:list','Coin',8,0,0,'system',NOW()),
(190,189,'查询','F',NULL,NULL,'gd:beanLog:query',NULL,1,0,0,'system',NOW()),
(191,189,'调整掼豆','F',NULL,NULL,'gd:beanLog:add',NULL,2,0,0,'system',NOW()),
(192,189,'导出','F',NULL,NULL,'gd:beanLog:export',NULL,3,0,0,'system',NOW()),
(193,152,'签到记录','C','signIn','gd/signIn/index','gd:signIn:list','Calendar',9,0,0,'system',NOW()),
(194,193,'查询','F',NULL,NULL,'gd:signIn:query',NULL,1,0,0,'system',NOW()),
(195,193,'导出','F',NULL,NULL,'gd:signIn:export',NULL,2,0,0,'system',NOW()),
(334,152,'集赞记录','C','likeTask','gd/likeTask/index','gd:likeTask:list','Star',10,0,0,'system',NOW()),
(335,334,'查询','F',NULL,NULL,'gd:likeTask:query',NULL,1,0,0,'system',NOW()),
(336,334,'导出','F',NULL,NULL,'gd:likeTask:export',NULL,2,0,0,'system',NOW()),
(337,0,'商家管理','M','/merchant',NULL,NULL,'Shop',7,0,0,'system',NOW()),
(338,337,'入驻商家','C','merchant','gd/merchant/index','gd:merchant:list','Shop',1,0,0,'system',NOW()),
(339,338,'查询','F',NULL,NULL,'gd:merchant:query',NULL,1,0,0,'system',NOW()),
(340,338,'新增','F',NULL,NULL,'gd:merchant:add',NULL,2,0,0,'system',NOW()),
(341,338,'修改','F',NULL,NULL,'gd:merchant:edit',NULL,3,0,0,'system',NOW()),
(342,338,'删除','F',NULL,NULL,'gd:merchant:remove',NULL,4,0,0,'system',NOW()),
(343,338,'导出','F',NULL,NULL,'gd:merchant:export',NULL,5,0,0,'system',NOW()),
(344,338,'审核','F',NULL,NULL,'gd:merchant:audit',NULL,6,0,0,'system',NOW()),
(345,337,'商品管理','C','merchantGoods','gd/merchantGoods/index','gd:merchantGoods:list','Goods',2,0,0,'system',NOW()),
(346,345,'查询','F',NULL,NULL,'gd:merchantGoods:query',NULL,1,0,0,'system',NOW()),
(347,345,'新增','F',NULL,NULL,'gd:merchantGoods:add',NULL,2,0,0,'system',NOW()),
(348,345,'修改','F',NULL,NULL,'gd:merchantGoods:edit',NULL,3,0,0,'system',NOW()),
(349,345,'删除','F',NULL,NULL,'gd:merchantGoods:remove',NULL,4,0,0,'system',NOW()),
(350,345,'导出','F',NULL,NULL,'gd:merchantGoods:export',NULL,5,0,0,'system',NOW()),
(351,345,'审核','F',NULL,NULL,'gd:merchantGoods:audit',NULL,6,0,0,'system',NOW()),
(352,337,'商品订单','C','goodsOrder','gd/goodsOrder/index','gd:goodsOrder:list','List',3,0,0,'system',NOW()),
(353,352,'查询','F',NULL,NULL,'gd:goodsOrder:query',NULL,1,0,0,'system',NOW()),
(354,352,'导出','F',NULL,NULL,'gd:goodsOrder:export',NULL,2,0,0,'system',NOW()),
(355,352,'核销','F',NULL,NULL,'gd:goodsOrder:verify',NULL,3,0,0,'system',NOW()),
(356,352,'退款','F',NULL,NULL,'gd:goodsOrder:refund',NULL,4,0,0,'system',NOW()),
(357,337,'结算单','C','settlement','gd/settlement/index','gd:settlement:list','Money',4,0,0,'system',NOW()),
(358,357,'查询','F',NULL,NULL,'gd:settlement:query',NULL,1,0,0,'system',NOW()),
(359,357,'生成结算单','F',NULL,NULL,'gd:settlement:add',NULL,2,0,0,'system',NOW()),
(360,357,'导出','F',NULL,NULL,'gd:settlement:export',NULL,3,0,0,'system',NOW()),
(361,357,'确认打款','F',NULL,NULL,'gd:settlement:pay',NULL,4,0,0,'system',NOW()),
(196,0,'系统管理','M','/system',NULL,NULL,'Setting',8,0,0,'system',NOW()),
(197,196,'用户管理','C','user','system/user/index','system:user:list','User',1,0,0,'system',NOW()),
(198,197,'查询','F',NULL,NULL,'system:user:query',NULL,1,0,0,'system',NOW()),
(199,197,'新增','F',NULL,NULL,'system:user:add',NULL,2,0,0,'system',NOW()),
(200,197,'修改','F',NULL,NULL,'system:user:edit',NULL,3,0,0,'system',NOW()),
(201,197,'删除','F',NULL,NULL,'system:user:remove',NULL,4,0,0,'system',NOW()),
(202,197,'导出','F',NULL,NULL,'system:user:export',NULL,5,0,0,'system',NOW()),
(203,197,'导入','F',NULL,NULL,'system:user:import',NULL,6,0,0,'system',NOW()),
(204,197,'重置密码','F',NULL,NULL,'system:user:resetPwd',NULL,7,0,0,'system',NOW()),
(205,196,'角色管理','C','role','system/role/index','system:role:list','Avatar',2,0,0,'system',NOW()),
(206,205,'查询','F',NULL,NULL,'system:role:query',NULL,1,0,0,'system',NOW()),
(207,205,'新增','F',NULL,NULL,'system:role:add',NULL,2,0,0,'system',NOW()),
(208,205,'修改','F',NULL,NULL,'system:role:edit',NULL,3,0,0,'system',NOW()),
(209,205,'删除','F',NULL,NULL,'system:role:remove',NULL,4,0,0,'system',NOW()),
(210,205,'导出','F',NULL,NULL,'system:role:export',NULL,5,0,0,'system',NOW()),
(211,205,'导入','F',NULL,NULL,'system:role:import',NULL,6,0,0,'system',NOW()),
(212,205,'分配权限','F',NULL,NULL,'system:role:auth',NULL,7,0,0,'system',NOW()),
(213,196,'菜单权限','C','menu','system/menu/index','system:menu:list','Menu',3,0,0,'system',NOW()),
(214,213,'查询','F',NULL,NULL,'system:menu:query',NULL,1,0,0,'system',NOW()),
(215,213,'新增','F',NULL,NULL,'system:menu:add',NULL,2,0,0,'system',NOW()),
(216,213,'修改','F',NULL,NULL,'system:menu:edit',NULL,3,0,0,'system',NOW()),
(217,213,'删除','F',NULL,NULL,'system:menu:remove',NULL,4,0,0,'system',NOW()),
(218,196,'字典管理','C','dict','system/dict/index','system:dict:list','Collection',4,0,0,'system',NOW()),
(219,218,'查询','F',NULL,NULL,'system:dict:query',NULL,1,0,0,'system',NOW()),
(220,218,'新增','F',NULL,NULL,'system:dict:add',NULL,2,0,0,'system',NOW()),
(221,218,'修改','F',NULL,NULL,'system:dict:edit',NULL,3,0,0,'system',NOW()),
(222,218,'删除','F',NULL,NULL,'system:dict:remove',NULL,4,0,0,'system',NOW()),
(223,218,'导出','F',NULL,NULL,'system:dict:export',NULL,5,0,0,'system',NOW()),
(224,218,'导入','F',NULL,NULL,'system:dict:import',NULL,6,0,0,'system',NOW()),
(225,196,'参数配置','C','config','system/config/index','system:config:list','Tools',5,0,0,'system',NOW()),
(226,225,'查询','F',NULL,NULL,'system:config:query',NULL,1,0,0,'system',NOW()),
(227,225,'新增','F',NULL,NULL,'system:config:add',NULL,2,0,0,'system',NOW()),
(228,225,'修改','F',NULL,NULL,'system:config:edit',NULL,3,0,0,'system',NOW()),
(229,225,'删除','F',NULL,NULL,'system:config:remove',NULL,4,0,0,'system',NOW()),
(230,225,'导出','F',NULL,NULL,'system:config:export',NULL,5,0,0,'system',NOW()),
(231,225,'导入','F',NULL,NULL,'system:config:import',NULL,6,0,0,'system',NOW()),
(232,196,'文件管理','C','file','system/file/index','system:file:list','Folder',6,0,0,'system',NOW()),
(233,232,'查询','F',NULL,NULL,'system:file:query',NULL,1,0,0,'system',NOW()),
(234,232,'删除','F',NULL,NULL,'system:file:remove',NULL,2,0,0,'system',NOW()),
(235,232,'导出','F',NULL,NULL,'system:file:export',NULL,3,0,0,'system',NOW()),
(236,0,'日志管理','M','/log',NULL,NULL,'Document',9,0,0,'system',NOW()),
(237,236,'登录日志','C','login','log/login/index','log:login:list','Key',1,0,0,'system',NOW()),
(238,237,'查询','F',NULL,NULL,'log:login:query',NULL,1,0,0,'system',NOW()),
(239,237,'删除','F',NULL,NULL,'log:login:remove',NULL,2,0,0,'system',NOW()),
(240,237,'导出','F',NULL,NULL,'log:login:export',NULL,3,0,0,'system',NOW()),
(241,237,'清空','F',NULL,NULL,'log:login:clean',NULL,4,0,0,'system',NOW()),
(242,236,'操作日志','C','oper','log/oper/index','log:oper:list','Edit',2,0,0,'system',NOW()),
(243,242,'查询','F',NULL,NULL,'log:oper:query',NULL,1,0,0,'system',NOW()),
(244,242,'删除','F',NULL,NULL,'log:oper:remove',NULL,2,0,0,'system',NOW()),
(245,242,'导出','F',NULL,NULL,'log:oper:export',NULL,3,0,0,'system',NOW()),
(246,242,'清空','F',NULL,NULL,'log:oper:clean',NULL,4,0,0,'system',NOW()),
(247,236,'异常日志','C','error','log/error/index','log:error:list','Warning',3,0,0,'system',NOW()),
(248,247,'查询','F',NULL,NULL,'log:error:query',NULL,1,0,0,'system',NOW()),
(249,247,'处理','F',NULL,NULL,'log:error:edit',NULL,2,0,0,'system',NOW()),
(250,247,'删除','F',NULL,NULL,'log:error:remove',NULL,3,0,0,'system',NOW()),
(251,247,'导出','F',NULL,NULL,'log:error:export',NULL,4,0,0,'system',NOW()),
(252,247,'清空','F',NULL,NULL,'log:error:clean',NULL,5,0,0,'system',NOW()),
(253,0,'系统监控','M','/monitor',NULL,NULL,'Monitor',10,0,0,'system',NOW()),
(254,253,'定时任务','C','job','monitor/job/index','monitor:job:list','Timer',1,0,0,'system',NOW()),
(255,254,'查询','F',NULL,NULL,'monitor:job:query',NULL,1,0,0,'system',NOW()),
(256,254,'新增','F',NULL,NULL,'monitor:job:add',NULL,2,0,0,'system',NOW()),
(257,254,'修改','F',NULL,NULL,'monitor:job:edit',NULL,3,0,0,'system',NOW()),
(258,254,'删除','F',NULL,NULL,'monitor:job:remove',NULL,4,0,0,'system',NOW()),
(259,254,'导出','F',NULL,NULL,'monitor:job:export',NULL,5,0,0,'system',NOW()),
(260,254,'导入','F',NULL,NULL,'monitor:job:import',NULL,6,0,0,'system',NOW()),
(261,254,'启停/执行','F',NULL,NULL,'monitor:job:status',NULL,7,0,0,'system',NOW()),
(262,253,'任务日志','C','jobLog','monitor/jobLog/index','monitor:jobLog:list','Tickets',2,0,0,'system',NOW()),
(263,262,'查询','F',NULL,NULL,'monitor:jobLog:query',NULL,1,0,0,'system',NOW()),
(264,262,'删除','F',NULL,NULL,'monitor:jobLog:remove',NULL,2,0,0,'system',NOW()),
(265,262,'导出','F',NULL,NULL,'monitor:jobLog:export',NULL,3,0,0,'system',NOW()),
(266,262,'清空','F',NULL,NULL,'monitor:jobLog:clean',NULL,4,0,0,'system',NOW()),
(267,253,'服务监控','C','server','monitor/server/index','monitor:server:list','Odometer',3,0,0,'system',NOW()),
(268,267,'恢复与演练','F',NULL,NULL,'monitor:server:recover',NULL,1,0,0,'system',NOW()),
(269,253,'在线用户','C','online','monitor/online/index','monitor:online:list','Connection',4,0,0,'system',NOW()),
(270,269,'强制下线','F',NULL,NULL,'monitor:online:forceLogout',NULL,1,0,0,'system',NOW());

INSERT INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
(2,1),
(2,2),
(2,3),
(2,4),
(2,5),
(2,6),
(2,7),
(2,8),
(2,9),
(2,10),
(2,11),
(2,12),
(2,13),
(2,14),
(2,15),
(2,16),
(2,17),
(2,18),
(2,19),
(2,20),
(2,21),
(2,22),
(2,23),
(2,24),
(2,25),
(2,26),
(2,27),
(2,28),
(2,29),
(2,30),
(2,31),
(2,32),
(2,33),
(2,34),
(2,35),
(2,36),
(2,37),
(2,38),
(2,39),
(2,40),
(2,41),
(2,42),
(2,43),
(2,44),
(2,45),
(2,46),
(2,47),
(2,48),
(2,49),
(2,50),
(2,51),
(2,52),
(2,53),
(2,54),
(2,55),
(2,56),
(2,57),
(2,58),
(2,59),
(2,60),
(2,61),
(2,62),
(2,63),
(2,64),
(2,65),
(2,66),
(2,67),
(2,68),
(2,69),
(2,70),
(2,71),
(2,72),
(2,73),
(2,74),
(2,75),
(2,76),
(2,77),
(2,78),
(2,79),
(2,80),
(2,81),
(2,82),
(2,83),
(2,84),
(2,85),
(2,86),
(2,87),
(2,88),
(2,89),
(2,90),
(2,91),
(2,92),
(2,93),
(2,94),
(2,95),
(2,96),
(2,97),
(2,98),
(2,99),
(2,100),
(2,101),
(2,102),
(2,103),
(2,104),
(2,105),
(2,106),
(2,107),
(2,108),
(2,109),
(2,110),
(2,111),
(2,112),
(2,113),
(2,114),
(2,115),
(2,116),
(2,117),
(2,118),
(2,119),
(2,120),
(2,121),
(2,122),
(2,123),
(2,124),
(2,125),
(2,126),
(2,127),
(2,128),
(2,129),
(2,130),
(2,131),
(2,132),
(2,133),
(2,134),
(2,135),
(2,136),
(2,137),
(2,138),
(2,139),
(2,140),
(2,141),
(2,142),
(2,143),
(2,144),
(2,145),
(2,146),
(2,147),
(2,148),
(2,149),
(2,150),
(2,151),
(2,152),
(2,153),
(2,154),
(2,155),
(2,156),
(2,157),
(2,158),
(2,159),
(2,160),
(2,161),
(2,162),
(2,163),
(2,164),
(2,165),
(2,166),
(2,167),
(2,168),
(2,169),
(2,170),
(2,171),
(2,172),
(2,173),
(2,174),
(2,175),
(2,176),
(2,177),
(2,178),
(2,179),
(2,180),
(2,181),
(2,182),
(2,183),
(2,184),
(2,185),
(2,186),
(2,187),
(2,188),
(2,189),
(2,190),
(2,191),
(2,192),
(2,193),
(2,194),
(2,195),
(2,314),
(2,315),
(2,316),
(2,317),
(2,318),
(2,319),
(2,320),
(2,321),
(2,322),
(2,323),
(2,324),
(2,325),
(2,326),
(2,327),
(2,328),
(2,329),
(2,330),
(2,331),
(2,332),
(2,333),
(2,334),
(2,335),
(2,336),
(2,337),
(2,338),
(2,339),
(2,340),
(2,341),
(2,342),
(2,343),
(2,344),
(2,345),
(2,346),
(2,347),
(2,348),
(2,349),
(2,350),
(2,351),
(2,352),
(2,353),
(2,354),
(2,355),
(2,356),
(2,357),
(2,358),
(2,359),
(2,360),
(2,361),
(3,1),
(3,2),
(3,3),
(3,4),
(3,5),
(3,9),
(3,13),
(3,14),
(3,18),
(3,20),
(3,21),
(3,25),
(3,27),
(3,28),
(3,31),
(3,34),
(3,35),
(3,37),
(3,40),
(3,41),
(3,42),
(3,46),
(3,48),
(3,49),
(3,51),
(3,52),
(3,53),
(3,54),
(3,58),
(3,59),
(3,60),
(3,64),
(3,67),
(3,68),
(3,69),
(3,73),
(3,75),
(3,76),
(3,78),
(3,79),
(3,80),
(3,83),
(3,84),
(3,85),
(3,88),
(3,89),
(3,90),
(3,91),
(3,94),
(3,95),
(3,96),
(3,98),
(3,99),
(3,100),
(3,101),
(3,105),
(3,107),
(3,108),
(3,112),
(3,114),
(3,118),
(3,119),
(3,123),
(3,125),
(3,126),
(3,130),
(3,132),
(3,133),
(3,137),
(3,139),
(3,140),
(3,144),
(3,146),
(3,147),
(3,148),
(3,149),
(3,150),
(3,151),
(3,152),
(3,153),
(3,154),
(3,158),
(3,160),
(3,161),
(3,165),
(3,168),
(3,169),
(3,172),
(3,174),
(3,175),
(3,177),
(3,178),
(3,179),
(3,180),
(3,184),
(3,186),
(3,187),
(3,188),
(3,189),
(3,190),
(3,192),
(3,193),
(3,194),
(3,195),
(3,314),
(3,315),
(3,319),
(3,321),
(3,322),
(3,323),
(3,325),
(3,326),
(3,328),
(3,330),
(3,331),
(3,333),
(3,334),
(3,335),
(3,336),
(3,337),
(3,338),
(3,339),
(3,343),
(3,344),
(3,345),
(3,346),
(3,350),
(3,351),
(3,352),
(3,353),
(3,354),
(3,357),
(3,358),
(3,360),
(4,3),
(4,20),
(4,21),
(4,25),
(4,27),
(4,28),
(4,31),
(4,32),
(4,34),
(4,35),
(4,37),
(4,38),
(4,39),
(4,40),
(4,41),
(4,42),
(4,44),
(4,53),
(4,54),
(4,55),
(4,56),
(4,57),
(4,59),
(4,60),
(4,61),
(4,62),
(4,64),
(4,65),
(4,66),
(4,67),
(4,68),
(4,69),
(4,73),
(4,329),
(4,337),
(4,352),
(4,353),
(4,354),
(4,355);

INSERT INTO `sys_dict_type` (`id`,`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
(1,'用户性别','sys_user_gender',0,'用户性别列表','system',NOW()),
(2,'启用状态','sys_normal_disable',0,'启用状态列表','system',NOW()),
(3,'是否','sys_yes_no',0,'是否列表','system',NOW()),
(4,'执行状态','sys_common_status',0,'执行状态列表','system',NOW()),
(5,'操作类型','sys_oper_type',0,'操作类型列表','system',NOW()),
(6,'处理状态','sys_handle_status',0,'处理状态列表','system',NOW()),
(7,'任务分组','sys_job_group',0,'任务分组列表','system',NOW()),
(8,'任务状态','sys_job_status',0,'任务状态列表','system',NOW()),
(9,'用户类型','sys_user_type',0,'用户类型列表','system',NOW()),
(10,'段位','gd_rank_level',0,'段位列表','system',NOW()),
(11,'基地状态','gd_base_status',0,'基地状态列表','system',NOW()),
(12,'基地来源','gd_base_source',0,'基地来源列表','system',NOW()),
(13,'审核状态','gd_audit_status',0,'审核状态列表','system',NOW()),
(14,'跳转类型','gd_link_type',0,'跳转类型列表','system',NOW()),
(15,'约局状态','gd_match_status',0,'约局状态列表','system',NOW()),
(16,'报名状态','gd_join_status',0,'报名状态列表','system',NOW()),
(17,'消息类型','gd_msg_type',0,'消息类型列表','system',NOW()),
(18,'订阅消息推送','gd_wx_status',0,'订阅消息推送列表','system',NOW()),
(19,'赛事类型','gd_event_type',0,'赛事类型列表','system',NOW()),
(20,'赛事状态','gd_event_status',0,'赛事状态列表','system',NOW()),
(21,'课程类型','gd_course_type',0,'课程类型列表','system',NOW()),
(22,'课程状态','gd_course_status',0,'课程状态列表','system',NOW()),
(23,'课程报名状态','gd_course_signup_status',0,'课程报名状态列表','system',NOW()),
(24,'积分来源','gd_point_source',0,'积分来源列表','system',NOW()),
(25,'支付状态','gd_pay_status',0,'支付状态列表','system',NOW()),
(26,'支付渠道','gd_pay_channel',0,'支付渠道列表','system',NOW()),
(27,'会员卡状态','gd_card_status',0,'会员卡状态列表','system',NOW()),
(28,'核销类型','gd_verify_type',0,'核销类型列表','system',NOW()),
(29,'核销记录状态','gd_verify_status',0,'核销记录状态列表','system',NOW()),
(30,'服务状态','sys_service_status',0,'服务状态列表','system',NOW()),
(31,'核销方式','gd_verify_way',0,'核销方式列表','system',NOW()),
(32,'优惠券类型','gd_coupon_type',0,'优惠券类型列表','system',NOW()),
(33,'发放场景','gd_issue_scene',0,'发放场景列表','system',NOW()),
(34,'优惠券来源','gd_coupon_source',0,'优惠券来源列表','system',NOW()),
(35,'优惠券状态','gd_coupon_status',0,'优惠券状态列表','system',NOW()),
(36,'奖励状态','gd_reward_status',0,'奖励状态列表','system',NOW()),
(37,'参赛形式','gd_play_mode',0,'参赛形式列表','system',NOW()),
(38,'赛制','gd_event_format',0,'赛制列表','system',NOW()),
(39,'对阵桌状态','gd_table_status',0,'对阵桌状态列表','system',NOW()),
(40,'信用记录类型','gd_credit_type',0,'信用记录类型列表','system',NOW()),
(41,'信用记录状态','gd_credit_status',0,'信用记录状态列表','system',NOW()),
(42,'到场情况','gd_attend_status',0,'到场情况列表','system',NOW()),
(43,'约局战绩','gd_match_result',0,'约局战绩列表','system',NOW()),
(44,'评价状态','gd_review_status',0,'评价状态列表','system',NOW()),
(45,'搭档状态','gd_partner_status',0,'搭档状态列表','system',NOW()),
(46,'评价标签','gd_review_tag',0,'评价标签列表','system',NOW()),
(47,'牌桌类型','gd_table_type',0,'牌桌类型列表','system',NOW()),
(48,'预约状态','gd_booking_status',0,'预约状态列表','system',NOW()),
(49,'掼豆来源','gd_bean_source',0,'掼豆来源列表','system',NOW()),
(50,'活动类型','gd_activity_type',0,'活动类型列表','system',NOW()),
(51,'拼团状态','gd_group_status',0,'拼团状态列表','system',NOW()),
(52,'学堂分类','gd_article_category',0,'学堂分类列表','system',NOW()),
(53,'文章状态','gd_article_status',0,'文章状态列表','system',NOW()),
(64,'余额变动类型','gd_balance_type',0,'余额变动类型列表','system',NOW()),
(65,'集赞状态','gd_like_status',0,'集赞状态列表','system',NOW()),
(66,'商家类目','gd_merchant_category',0,'商家类目列表','system',NOW()),
(67,'商家状态','gd_merchant_status',0,'商家状态列表','system',NOW()),
(68,'商品核销状态','gd_goods_verify_status',0,'商品核销状态列表','system',NOW()),
(69,'结算状态','gd_settle_status',0,'结算状态列表','system',NOW()),
(70,'台费方式','gd_fee_mode',0,'台费方式列表','system',NOW()),
(71,'台费状态','gd_fee_status',0,'台费状态列表','system',NOW()),
(72,'记分状态','gd_score_status',0,'记分状态列表','system',NOW()),
(73,'记分结果','gd_score_result',0,'记分结果列表','system',NOW());

INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`) VALUES
('sys_user_gender','未知','0','info',1,0,'system',NOW()),
('sys_user_gender','男','1','primary',2,0,'system',NOW()),
('sys_user_gender','女','2','danger',3,0,'system',NOW()),
('sys_normal_disable','正常','0','success',1,0,'system',NOW()),
('sys_normal_disable','停用','1','danger',2,0,'system',NOW()),
('sys_yes_no','是','1','success',1,0,'system',NOW()),
('sys_yes_no','否','0','info',2,0,'system',NOW()),
('sys_common_status','成功','0','success',1,0,'system',NOW()),
('sys_common_status','失败','1','danger',2,0,'system',NOW()),
('sys_oper_type','其它','0','info',1,0,'system',NOW()),
('sys_oper_type','新增','1','success',2,0,'system',NOW()),
('sys_oper_type','修改','2','primary',3,0,'system',NOW()),
('sys_oper_type','删除','3','danger',4,0,'system',NOW()),
('sys_oper_type','授权','4','warning',5,0,'system',NOW()),
('sys_oper_type','导出','5','warning',6,0,'system',NOW()),
('sys_oper_type','导入','6','warning',7,0,'system',NOW()),
('sys_oper_type','清空','7','danger',8,0,'system',NOW()),
('sys_oper_type','审核','8','primary',9,0,'system',NOW()),
('sys_oper_type','强退','9','danger',10,0,'system',NOW()),
('sys_handle_status','未处理','0','danger',1,0,'system',NOW()),
('sys_handle_status','已处理','1','success',2,0,'system',NOW()),
('sys_job_group','系统任务','1','primary',1,0,'system',NOW()),
('sys_job_group','业务任务','2','success',2,0,'system',NOW()),
('sys_job_status','运行中','0','success',1,0,'system',NOW()),
('sys_job_status','已停止','1','info',2,0,'system',NOW()),
('sys_user_type','后台用户','admin','primary',1,0,'system',NOW()),
('sys_user_type','会员用户','app','success',2,0,'system',NOW()),
('gd_rank_level','新手','1','info',1,0,'system',NOW()),
('gd_rank_level','青铜','2','info',2,0,'system',NOW()),
('gd_rank_level','白银','3','primary',3,0,'system',NOW()),
('gd_rank_level','黄金','4','warning',4,0,'system',NOW()),
('gd_rank_level','铂金','5','success',5,0,'system',NOW()),
('gd_rank_level','钻石','6','primary',6,0,'system',NOW()),
('gd_rank_level','大师','7','danger',7,0,'system',NOW()),
('gd_rank_level','宗师','8','danger',8,0,'system',NOW()),
('gd_base_status','营业中','0','success',1,0,'system',NOW()),
('gd_base_status','已停业','1','info',2,0,'system',NOW()),
('gd_base_source','官方录入','0','primary',1,0,'system',NOW()),
('gd_base_source','入驻申请','1','success',2,0,'system',NOW()),
('gd_audit_status','待审核','0','warning',1,0,'system',NOW()),
('gd_audit_status','已通过','1','success',2,0,'system',NOW()),
('gd_audit_status','已驳回','2','danger',3,0,'system',NOW()),
('gd_link_type','不跳转','0','info',1,0,'system',NOW()),
('gd_link_type','赛事','1','primary',2,0,'system',NOW()),
('gd_link_type','课程','2','success',3,0,'system',NOW()),
('gd_link_type','基地','3','warning',4,0,'system',NOW()),
('gd_link_type','外部链接','4','info',5,0,'system',NOW()),
('gd_match_status','招募中','0','success',1,0,'system',NOW()),
('gd_match_status','已满员','1','warning',2,0,'system',NOW()),
('gd_match_status','已结束','2','info',3,0,'system',NOW()),
('gd_match_status','已取消','3','danger',4,0,'system',NOW()),
('gd_join_status','已报名','0','success',1,0,'system',NOW()),
('gd_join_status','已退出','1','info',2,0,'system',NOW()),
('gd_msg_type','约局通知','1','primary',1,0,'system',NOW()),
('gd_msg_type','审核结果','2','warning',2,0,'system',NOW()),
('gd_msg_type','系统通知','3','info',3,0,'system',NOW()),
('gd_msg_type','赛事通知','4','success',4,0,'system',NOW()),
('gd_msg_type','优惠券','5','danger',5,0,'system',NOW()),
('gd_msg_type','核销通知','6','primary',6,0,'system',NOW()),
('gd_msg_type','牌友动态','7','success',7,0,'system',NOW()),
('gd_msg_type','活动通知','8','danger',8,0,'system',NOW()),
('gd_wx_status','不推送','0','info',1,0,'system',NOW()),
('gd_wx_status','已推送','1','success',2,0,'system',NOW()),
('gd_wx_status','推送失败','2','danger',3,0,'system',NOW()),
('gd_wx_status','模拟推送','3','warning',4,0,'system',NOW()),
('gd_event_type','个人积分赛','1','primary',1,0,'system',NOW()),
('gd_event_type','双人搭档赛','2','success',2,0,'system',NOW()),
('gd_event_type','团体赛','3','warning',3,0,'system',NOW()),
('gd_event_type','公开邀请赛','4','danger',4,0,'system',NOW()),
('gd_event_status','报名中','0','success',1,0,'system',NOW()),
('gd_event_status','进行中','1','warning',2,0,'system',NOW()),
('gd_event_status','已结束','2','info',3,0,'system',NOW()),
('gd_event_status','已取消','3','danger',4,0,'system',NOW()),
('gd_course_type','入门课程','1','success',1,0,'system',NOW()),
('gd_course_type','进阶课程','2','primary',2,0,'system',NOW()),
('gd_course_type','裁判认证','3','warning',3,0,'system',NOW()),
('gd_course_type','教练认证','4','danger',4,0,'system',NOW()),
('gd_course_status','报名中','0','success',1,0,'system',NOW()),
('gd_course_status','已满员','1','warning',2,0,'system',NOW()),
('gd_course_status','已结课','2','info',3,0,'system',NOW()),
('gd_course_status','已下架','3','danger',4,0,'system',NOW()),
('gd_course_signup_status','已报名','0','success',1,0,'system',NOW()),
('gd_course_signup_status','已取消','1','info',2,0,'system',NOW()),
('gd_course_signup_status','已结业','2','primary',3,0,'system',NOW()),
('gd_point_source','赛事积分','1','success',1,0,'system',NOW()),
('gd_point_source','后台调整','2','warning',2,0,'system',NOW()),
('gd_point_source','约局奖励','3','primary',3,0,'system',NOW()),
('gd_point_source','积分回退','4','danger',4,0,'system',NOW()),
('gd_pay_status','待支付','0','warning',1,0,'system',NOW()),
('gd_pay_status','已支付','1','success',2,0,'system',NOW()),
('gd_pay_status','已取消','2','info',3,0,'system',NOW()),
('gd_pay_status','已退款','3','danger',4,0,'system',NOW()),
('gd_pay_channel','模拟支付','1','info',1,0,'system',NOW()),
('gd_pay_channel','微信支付','2','success',2,0,'system',NOW()),
('gd_pay_channel','线下收款','3','warning',3,0,'system',NOW()),
('gd_pay_channel','余额支付','4','primary',4,0,'system',NOW()),
('gd_card_status','正常','0','success',1,0,'system',NOW()),
('gd_card_status','已用完','1','info',2,0,'system',NOW()),
('gd_card_status','已过期','2','warning',3,0,'system',NOW()),
('gd_card_status','已冻结','3','danger',4,0,'system',NOW()),
('gd_verify_type','会员卡扣次','1','primary',1,0,'system',NOW()),
('gd_verify_type','免费券','2','success',2,0,'system',NOW()),
('gd_verify_status','有效','0','success',1,0,'system',NOW()),
('gd_verify_status','已撤销','1','info',2,0,'system',NOW()),
('sys_service_status','正常','UP','success',1,0,'system',NOW()),
('sys_service_status','降级运行','DEGRADED','warning',2,0,'system',NOW()),
('sys_service_status','异常','DOWN','danger',3,0,'system',NOW()),
('gd_verify_way','扫码核销','1','success',1,0,'system',NOW()),
('gd_verify_way','后台扣次','2','warning',2,0,'system',NOW()),
('gd_coupon_type','免费畅玩券','1','success',1,0,'system',NOW()),
('gd_issue_scene','邀请奖励-邀请人','1','primary',1,0,'system',NOW()),
('gd_issue_scene','邀请奖励-被邀请人','2','success',2,0,'system',NOW()),
('gd_issue_scene','新人注册','3','warning',3,0,'system',NOW()),
('gd_issue_scene','手动发放','4','info',4,0,'system',NOW()),
('gd_issue_scene','掼豆兑换','5','success',5,0,'system',NOW()),
('gd_issue_scene','限时活动','6','danger',6,0,'system',NOW()),
('gd_issue_scene','集赞解锁','7','primary',7,0,'system',NOW()),
('gd_coupon_source','邀请奖励','1','primary',1,0,'system',NOW()),
('gd_coupon_source','注册赠送','2','success',2,0,'system',NOW()),
('gd_coupon_source','后台发放','3','warning',3,0,'system',NOW()),
('gd_coupon_source','掼豆兑换','4','primary',4,0,'system',NOW()),
('gd_coupon_source','活动领取','5','danger',5,0,'system',NOW()),
('gd_coupon_source','集赞解锁','6','success',6,0,'system',NOW()),
('gd_coupon_status','未使用','0','success',1,0,'system',NOW()),
('gd_coupon_status','已使用','1','info',2,0,'system',NOW()),
('gd_coupon_status','已过期','2','warning',3,0,'system',NOW()),
('gd_reward_status','未发放','0','info',1,0,'system',NOW()),
('gd_reward_status','已发放','1','success',2,0,'system',NOW()),
('gd_play_mode','个人赛（每桌4人）','1','primary',1,0,'system',NOW()),
('gd_play_mode','队伍赛（每桌2队）','2','success',2,0,'system',NOW()),
('gd_event_format','积分编排赛','1','primary',1,0,'system',NOW()),
('gd_event_format','随机团团转','2','warning',2,0,'system',NOW()),
('gd_table_status','待录分','0','info',1,0,'system',NOW()),
('gd_table_status','待确认','1','warning',2,0,'system',NOW()),
('gd_table_status','已确认','2','success',3,0,'system',NOW()),
('gd_table_status','有异议','3','danger',4,0,'system',NOW()),
('gd_table_status','轮空','4','info',5,0,'system',NOW()),
('gd_credit_type','爽约未到场','1','danger',1,0,'system',NOW()),
('gd_credit_type','临时退出','2','warning',2,0,'system',NOW()),
('gd_credit_type','按时完赛','3','success',3,0,'system',NOW()),
('gd_credit_type','申诉退回','4','primary',4,0,'system',NOW()),
('gd_credit_type','后台调整','5','info',5,0,'system',NOW()),
('gd_credit_status','有效','0','info',1,0,'system',NOW()),
('gd_credit_status','申诉中','1','warning',2,0,'system',NOW()),
('gd_credit_status','申诉通过','2','success',3,0,'system',NOW()),
('gd_credit_status','申诉驳回','3','danger',4,0,'system',NOW()),
('gd_attend_status','未标记','0','info',1,0,'system',NOW()),
('gd_attend_status','已到场','1','success',2,0,'system',NOW()),
('gd_attend_status','未到场','2','danger',3,0,'system',NOW()),
('gd_match_result','未登记','0','info',1,0,'system',NOW()),
('gd_match_result','胜','1','success',2,0,'system',NOW()),
('gd_match_result','负','2','danger',3,0,'system',NOW()),
('gd_match_result','平','3','warning',4,0,'system',NOW()),
('gd_review_status','显示','0','success',1,0,'system',NOW()),
('gd_review_status','隐藏','1','info',2,0,'system',NOW()),
('gd_partner_status','无搭档','0','info',1,0,'system',NOW()),
('gd_partner_status','待确认','1','warning',2,0,'system',NOW()),
('gd_partner_status','已确认','2','success',3,0,'system',NOW()),
('gd_partner_status','已拒绝','3','danger',4,0,'system',NOW()),
('gd_review_tag','守时','守时','success',1,0,'system',NOW()),
('gd_review_tag','牌品好','牌品好','success',2,0,'system',NOW()),
('gd_review_tag','牌技高','牌技高','success',3,0,'system',NOW()),
('gd_review_tag','配合默契','配合默契','success',4,0,'system',NOW()),
('gd_review_tag','沟通友好','沟通友好','success',5,0,'system',NOW()),
('gd_review_tag','耐心教新手','耐心教新手','success',6,0,'system',NOW()),
('gd_review_tag','迟到','迟到','warning',7,0,'system',NOW()),
('gd_review_tag','催牌','催牌','warning',8,0,'system',NOW()),
('gd_review_tag','情绪激动','情绪激动','warning',9,0,'system',NOW()),
('gd_review_tag','中途离场','中途离场','warning',10,0,'system',NOW()),
('gd_table_type','大厅','1','primary',1,0,'system',NOW()),
('gd_table_type','包间','2','warning',2,0,'system',NOW()),
('gd_booking_status','待到店','0','warning',1,0,'system',NOW()),
('gd_booking_status','已到店','1','success',2,0,'system',NOW()),
('gd_booking_status','已取消','2','info',3,0,'system',NOW()),
('gd_booking_status','已过期','3','danger',4,0,'system',NOW()),
('gd_bean_source','每日签到','1','success',1,0,'system',NOW()),
('gd_bean_source','完成任务','2','primary',2,0,'system',NOW()),
('gd_bean_source','兑换优惠券','3','warning',3,0,'system',NOW()),
('gd_bean_source','后台调整','4','info',4,0,'system',NOW()),
('gd_bean_source','回退','5','danger',5,0,'system',NOW()),
('gd_activity_type','拼团开卡','1','danger',1,0,'system',NOW()),
('gd_activity_type','限时领券','2','warning',2,0,'system',NOW()),
('gd_activity_type','集赞解锁','3','success',3,0,'system',NOW()),
('gd_group_status','拼团中','0','warning',1,0,'system',NOW()),
('gd_group_status','已成团','1','success',2,0,'system',NOW()),
('gd_group_status','未成团','2','info',3,0,'system',NOW()),
('gd_article_category','规则入门','1','success',1,0,'system',NOW()),
('gd_article_category','技巧进阶','2','primary',2,0,'system',NOW()),
('gd_article_category','赛事解读','3','warning',3,0,'system',NOW()),
('gd_article_category','裁判知识','4','danger',4,0,'system',NOW()),
('gd_article_status','发布','0','success',1,0,'system',NOW()),
('gd_article_status','下线','1','info',2,0,'system',NOW()),
('gd_balance_type','充值','1','success',1,0,'system',NOW()),
('gd_balance_type','充值赠送','2','success',2,0,'system',NOW()),
('gd_balance_type','开卡消费','3','primary',3,0,'system',NOW()),
('gd_balance_type','商品消费','4','primary',4,0,'system',NOW()),
('gd_balance_type','台费消费','5','primary',5,0,'system',NOW()),
('gd_balance_type','充值退款','6','danger',6,0,'system',NOW()),
('gd_balance_type','后台调整','7','warning',7,0,'system',NOW()),
('gd_balance_type','消费退回','8','info',8,0,'system',NOW()),
('gd_like_status','进行中','0','warning',1,0,'system',NOW()),
('gd_like_status','已解锁','1','success',2,0,'system',NOW()),
('gd_like_status','已过期','2','info',3,0,'system',NOW()),
('gd_merchant_category','餐饮茶饮','1','warning',1,0,'system',NOW()),
('gd_merchant_category','棋牌用品','2','primary',2,0,'system',NOW()),
('gd_merchant_category','培训教练','3','success',3,0,'system',NOW()),
('gd_merchant_category','其他','4','info',4,0,'system',NOW()),
('gd_merchant_status','待审核','0','warning',1,0,'system',NOW()),
('gd_merchant_status','已入驻','1','success',2,0,'system',NOW()),
('gd_merchant_status','已驳回','2','danger',3,0,'system',NOW()),
('gd_merchant_status','已停业','3','info',4,0,'system',NOW()),
('gd_goods_verify_status','未使用','0','warning',1,0,'system',NOW()),
('gd_goods_verify_status','已核销','1','success',2,0,'system',NOW()),
('gd_goods_verify_status','已退款','2','info',3,0,'system',NOW()),
('gd_settle_status','待打款','0','warning',1,0,'system',NOW()),
('gd_settle_status','已打款','1','success',2,0,'system',NOW()),
('gd_fee_mode','按小时','1','primary',1,0,'system',NOW()),
('gd_fee_mode','按局','2','success',2,0,'system',NOW()),
('gd_fee_status','未结算','0','info',1,0,'system',NOW()),
('gd_fee_status','待支付','1','warning',2,0,'system',NOW()),
('gd_fee_status','已支付','2','success',3,0,'system',NOW()),
('gd_fee_status','线下收款','3','primary',4,0,'system',NOW()),
('gd_fee_status','免收','4','info',5,0,'system',NOW()),
('gd_score_status','进行中','0','warning',1,0,'system',NOW()),
('gd_score_status','已结束','1','success',2,0,'system',NOW()),
('gd_score_result','双上(升3级)','1','danger',1,0,'system',NOW()),
('gd_score_result','头游+三游(升2级)','2','warning',2,0,'system',NOW()),
('gd_score_result','头游+末游(升1级)','3','primary',3,0,'system',NOW());

INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`config_group`,`remark`,`create_by`,`create_time`) VALUES
('系统名称','sys.app.name','掼蛋小程序管理平台',1,'系统','显示在登录页与左上角','system',NOW()),
('会话超时(分钟)','sys.session.timeout','720',1,'安全','未勾选“记住我”时登录状态保持时长；勾选后保持30天','system',NOW()),
('登录验证码开关','sys.login.captcha','true',1,'安全','true 开启 4 位数字图形验证码','system',NOW()),
('登录失败锁定次数','sys.login.maxRetry','5',1,'安全','连续输错密码达到次数后锁定账号','system',NOW()),
('登录锁定时长(分钟)','sys.login.lockMinutes','10',1,'安全',NULL,'system',NOW()),
('用户初始密码','sys.user.initPassword','Gd123456',1,'安全','新增用户/重置密码时的默认密码','system',NOW()),
('临时文件保留天数','sys.disk.tempKeepDays','3',1,'运维','定时清理磁盘任务使用','system',NOW()),
('日志文件保留天数','sys.disk.logKeepDays','30',1,'运维','定时清理磁盘任务使用','system',NOW()),
('服务自动启动恢复','sys.monitor.autoRecover','true',1,'运维','全局开关：服务健康检查发现异常时按各监控项策略自动恢复','system',NOW()),
('数据库日志保留天数','sys.log.keepDays','180',1,'运维','日志清理任务使用','system',NOW()),
('合规敏感词','gd.compliance.words','赌,博彩,下注,押注,赌注,筹码,提现,返现,现金,彩金,赢钱,输钱,抽水,庄家,上分,下分',1,'合规','用户发布内容包含以下词语将被拦截，逗号分隔','system',NOW()),
('合规提示语','gd.compliance.notice','本平台倡导健康竞技，仅提供积分、段位服务，严禁任何形式的赌博行为。',1,'合规','展示在H5首页底部','system',NOW()),
('邀请规则说明','gd.invite.rule','1. 分享专属海报或链接邀请好友注册；
2. 好友注册成功后，双方各得 1 张免费畅玩券；
3. 每人每日最多获得 20 次邀请奖励；
4. 免费券仅可在合作基地核销使用，不可兑换现金。',1,'营销',NULL,'system',NOW()),
('每日邀请奖励上限','gd.invite.dailyLimit','20',1,'营销',NULL,'system',NOW()),
('模拟支付开关','gd.pay.mock','true',1,'支付','true 时H5开卡走模拟支付；接入微信支付后改为 false','system',NOW()),
('订阅消息推送开关','gd.wx.subscribe.enabled','false',1,'消息','false 时订阅消息走模拟通道，仅写站内消息','system',NOW()),
('爽约扣分','gd.credit.noShow','10',1,'信用','发起人标记“未到场”时扣减的信用分','system',NOW()),
('临时退出扣分','gd.credit.lateQuit','5',1,'信用','开局前 N 小时内退出约局扣减的信用分','system',NOW()),
('临时退出判定(小时)','gd.credit.lateQuitHours','2',1,'信用','距开局不足该小时数退出视为临时退出','system',NOW()),
('按时完赛加分','gd.credit.complete','1',1,'信用','满员约局正常结束，未爽约的参与者加分（上限 100）','system',NOW()),
('发起约局最低信用分','gd.credit.minCreate','80',1,'信用','低于该分值不能发起约局','system',NOW()),
('报名约局最低信用分','gd.credit.minJoin','60',1,'信用','低于该分值不能报名约局','system',NOW()),
('申诉期限(天)','gd.credit.appealDays','7',1,'信用','扣分后可申诉的天数','system',NOW()),
('到场标记期限(小时)','gd.credit.markHours','48',1,'信用','开局后发起人可标记到场情况的时长','system',NOW()),
('默认预约时段','gd.booking.slots','10:00-14:00,14:00-18:00,18:00-22:00',1,'预约','基地未单独设置时使用，逗号分隔','system',NOW()),
('可预约天数','gd.booking.maxDays','7',1,'预约','用户最多可预约未来几天的牌桌','system',NOW()),
('同时保留预约上限','gd.booking.maxActive','3',1,'预约','每人同时持有的未使用预约数量上限（约局锁桌不计）','system',NOW()),
('约局胜场积分','gd.record.win','3',1,'战绩','发起人登记战绩后，胜方每人获得的积分','system',NOW()),
('约局平局积分','gd.record.draw','1',1,'战绩','平局每人获得的积分','system',NOW()),
('约局负场积分','gd.record.lose','0',1,'战绩','负方每人获得的积分','system',NOW()),
('约局积分每日上限','gd.record.dailyCap','30',1,'战绩','每人每天通过约局战绩最多获得的积分，防止刷分','system',NOW()),
('互评期限(天)','gd.review.days','7',1,'战绩','开局后多少天内可以评价牌友','system',NOW()),
('积分自动晋级','gd.rank.autoUpgrade','1',1,'段位','1 开启：赛事成绩、约局战绩使积分达到门槛时自动晋级（只升不降）','system',NOW()),
('段位积分门槛','gd.rank.thresholds','0,100,300,600,1000,1600,2400,3500',1,'段位','依次为新手→宗师 8 个段位的最低积分，逗号分隔','system',NOW()),
('附近开局时间窗(小时)','gd.recommend.nearbyHours','24',1,'推荐','首页“附近即将开局”展示多少小时内开局的约局','system',NOW()),
('关注人数上限','gd.follow.max','500',1,'牌友','每位会员最多关注的人数','system',NOW()),
('每日签到掼豆','gd.bean.sign','5',1,'掼豆','每日签到获得的掼豆；掼豆与段位积分相互独立，只能兑换优惠券','system',NOW()),
('连签周期奖励','gd.bean.signBonus','20',1,'掼豆','连续签到满一个周期当天额外奖励','system',NOW()),
('连签周期(天)','gd.bean.signCycle','7',1,'掼豆','连续签到周期天数','system',NOW()),
('任务-完成约局','gd.bean.task.MATCH','10',1,'掼豆','满员约局结束且到场，每局奖励掼豆','system',NOW()),
('任务-完成约局每日上限','gd.bean.limit.MATCH','2',1,'掼豆','0 表示不限','system',NOW()),
('任务-评价牌友','gd.bean.task.REVIEW','3',1,'掼豆','局后评价牌友，每条奖励掼豆','system',NOW()),
('任务-评价牌友每日上限','gd.bean.limit.REVIEW','3',1,'掼豆',NULL,'system',NOW()),
('任务-学堂阅读','gd.bean.task.READ','2',1,'掼豆','读完一篇掼蛋学堂文章奖励掼豆','system',NOW()),
('任务-学堂阅读每日上限','gd.bean.limit.READ','3',1,'掼豆',NULL,'system',NOW()),
('任务-报名赛事','gd.bean.task.EVENT','10',1,'掼豆','每个赛事首次报名奖励一次','system',NOW()),
('每月兑换上限','gd.bean.exchangeMonthly','2',1,'掼豆','每人每月最多用掼豆兑换优惠券的次数','system',NOW()),
('续费提醒剩余次数','gd.card.remindTimes','2',1,'续费提醒','会员卡剩余次数小于等于该值时提醒一次','system',NOW()),
('续费提醒提前天数','gd.card.remindDays','7',1,'续费提醒','会员卡距到期不足该天数时提醒一次','system',NOW()),
('储值功能开关','gd.balance.enabled','true',1,'储值','false 时 H5 隐藏钱包与余额支付','system',NOW()),
('自定义充值最低金额','gd.balance.minRecharge','10',1,'储值','不选套餐、自定义金额充值时的最低金额（元）','system',NOW()),
('单笔充值上限','gd.balance.maxRecharge','5000',1,'储值','单笔充值金额上限（元）','system',NOW()),
('每人每日点赞上限','gd.like.dailyLimit','20',1,'集赞','每位会员每天最多为他人点赞的次数','system',NOW()),
('商家默认抽成(%)','gd.merchant.commission','10',1,'商家','新入驻商家默认平台抽成比例，可在商家资料中单独修改','system',NOW()),
('打A失败退回次数','gd.score.aFailLimit','3',1,'记分','打A连续失败达到次数后退回打2；0 表示不退回','system',NOW());

INSERT INTO `sys_service_monitor` (`service_code`,`service_name`,`endpoint`,`status`,`auto_recover`,`sort`,`create_by`,`create_time`) VALUES
('MYSQL','MySQL 数据库','JDBC 连接池（HikariCP）','UP',1,1,'system',NOW()),
('REDIS','Redis 缓存','会话 / 验证码 / 字典参数缓存','UP',1,2,'system',NOW()),
('STORAGE','文件存储','MinIO 存储桶 / 本地存储目录','UP',1,3,'system',NOW()),
('SCHEDULER','定时任务调度器','JobManager 动态 Cron 调度','UP',1,4,'system',NOW()),
('DISK','磁盘空间','临时目录与日志目录所在磁盘','UP',1,5,'system',NOW()),
('JVM','JVM 运行时','堆内存 / 线程','UP',1,6,'system',NOW());

INSERT INTO `sys_job` (`job_name`,`job_group`,`invoke_target`,`cron_expression`,`concurrent`,`status`,`remark`,`create_by`,`create_time`) VALUES
('定时清理磁盘',1,'sysTask.cleanDisk()','0 0 3 * * ?',0,0,'每天03:00清理临时文件与过期日志文件','system',NOW()),
('过期日志清理',1,'sysTask.cleanLogs()','0 30 3 * * ?',0,0,'每天03:30清理数据库过期日志','system',NOW()),
('服务健康检查',1,'sysTask.healthCheck()','0 */1 * * * ?',0,0,'每分钟检查MySQL/Redis/MinIO/调度器，异常自动恢复','system',NOW()),
('业务状态流转',2,'gdTask.refreshStatus()','0 */5 * * * ?',0,0,'约局、赛事、课程状态自动流转','system',NOW()),
('卡券过期处理',2,'gdTask.expire()','0 */10 * * * ?',0,0,'会员卡/优惠券过期、超时订单关闭、拼团超时退款','system',NOW()),
('会员卡续费提醒',2,'gdTask.remind()','0 0 10 * * ?',0,0,'每天10:00提醒次数不足/即将到期的会员卡（每张卡各提醒一次）','system',NOW()),
('商家月度结算',2,'gdTask.settle()','0 0 2 1 * ?',0,0,'每月1日02:00按上月已核销的商品订单生成商家结算单','system',NOW());

INSERT INTO `gd_base` (`id`,`name`,`cover`,`city`,`address`,`longitude`,`latitude`,`contact`,`phone`,`business_hours`,`table_count`,`intro`,`owner_id`,`status`,`recommend`,`source`,`sort`,`create_by`,`create_time`) VALUES
(1,'南京新街口掼蛋竞技馆','/api/files/seed/base1.png','南京市','秦淮区中山南路 88 号 5 楼',118.784011,32.040973,'张经理','025-86661234','10:00-23:00',24,'南京新街口掼蛋竞技馆，环境舒适，配备专业自动洗牌桌，提供茶水服务，定期举办会员积分赛。',1,0,1,0,1,'admin',DATE_ADD(NOW(), INTERVAL -5184000 SECOND)),
(2,'南京河西奥体掼蛋基地','/api/files/seed/base2.png','南京市','建邺区江东中路 222 号奥体中心东门',118.731,32.008,'李店长','025-86662345','09:00-22:00',30,'南京河西奥体掼蛋基地，环境舒适，配备专业自动洗牌桌，提供茶水服务，定期举办会员积分赛。',NULL,0,1,0,2,'admin',DATE_ADD(NOW(), INTERVAL -5097600 SECOND)),
(3,'苏州观前掼蛋会所','/api/files/seed/base3.png','苏州市','姑苏区观前街 168 号',120.627,31.312,'王老板','0512-65551234','11:00-24:00',18,'苏州观前掼蛋会所，环境舒适，配备专业自动洗牌桌，提供茶水服务，定期举办会员积分赛。',NULL,0,1,0,3,'admin',DATE_ADD(NOW(), INTERVAL -5011200 SECOND)),
(4,'无锡太湖掼蛋俱乐部','/api/files/seed/base4.png','无锡市','滨湖区梁溪路 51 号',120.272,31.551,'赵经理','0510-85551234','10:00-22:00',16,'无锡太湖掼蛋俱乐部，环境舒适，配备专业自动洗牌桌，提供茶水服务，定期举办会员积分赛。',NULL,0,1,0,4,'admin',DATE_ADD(NOW(), INTERVAL -4924800 SECOND)),
(5,'合肥政务区掼蛋中心','/api/files/seed/base5.png','合肥市','蜀山区潜山路 190 号',117.226,31.818,'陈店长','0551-65551234','10:00-23:00',20,'合肥政务区掼蛋中心，环境舒适，配备专业自动洗牌桌，提供茶水服务，定期举办会员积分赛。',NULL,0,0,0,5,'admin',DATE_ADD(NOW(), INTERVAL -4838400 SECOND)),
(6,'淮安掼蛋文化馆','/api/files/seed/base6.png','淮安市','清江浦区淮海东路 66 号',119.021,33.597,'周馆长','0517-83551234','09:00-21:00',28,'淮安掼蛋文化馆，环境舒适，配备专业自动洗牌桌，提供茶水服务，定期举办会员积分赛。',NULL,0,0,0,6,'admin',DATE_ADD(NOW(), INTERVAL -4752000 SECOND));

INSERT INTO `gd_member` (`id`,`nickname`,`phone`,`password`,`gender`,`city`,`invite_code`,`inviter_id`,`rank_level`,`points`,`match_count`,`credit_score`,`status`,`create_by`,`create_time`) VALUES
(1,'掼蛋王老张','13800000001','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0001',NULL,3,398,34,100,0,'system',DATE_ADD(NOW(), INTERVAL -2232000 SECOND)),
(2,'江南牌王','13800000002','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'南京市','GD0002',NULL,2,333,2,100,0,'system',DATE_ADD(NOW(), INTERVAL -3200400 SECOND)),
(3,'秦淮小李','13800000003','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0003',NULL,2,351,35,100,0,'system',DATE_ADD(NOW(), INTERVAL -2253600 SECOND)),
(4,'奥体阿强','13800000004','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'合肥市','GD0004',NULL,4,495,3,100,0,'system',DATE_ADD(NOW(), INTERVAL -3121200 SECOND)),
(5,'姑苏雅雅','13800000005','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0005',NULL,5,749,35,100,0,'system',DATE_ADD(NOW(), INTERVAL -2163600 SECOND)),
(6,'太湖渔夫','13800000006','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'合肥市','GD0006',4,2,314,19,100,0,'system',DATE_ADD(NOW(), INTERVAL -838800 SECOND)),
(7,'合肥大刘','13800000007','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'南京市','GD0007',1,5,646,23,100,0,'system',DATE_ADD(NOW(), INTERVAL -3261600 SECOND)),
(8,'淮安老周','13800000008','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'南京市','GD0008',1,2,380,31,100,0,'system',DATE_ADD(NOW(), INTERVAL -3114000 SECOND)),
(9,'新街口陈哥','13800000009','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'无锡市','GD0009',4,6,856,23,90,0,'system',DATE_ADD(NOW(), INTERVAL -1778400 SECOND)),
(10,'玄武小美','13800000010','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'苏州市','GD0010',2,3,423,33,100,0,'system',DATE_ADD(NOW(), INTERVAL -1303200 SECOND)),
(11,'鼓楼阿杰','13800000011','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0011',4,4,567,32,100,0,'system',DATE_ADD(NOW(), INTERVAL -1623600 SECOND)),
(12,'建邺老王','13800000012','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0012',3,4,522,4,100,0,'system',DATE_ADD(NOW(), INTERVAL -831600 SECOND)),
(13,'仙林学霸','13800000013','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'苏州市','GD0013',5,8,1102,38,100,0,'system',DATE_ADD(NOW(), INTERVAL -1764000 SECOND)),
(14,'江宁大鹏','13800000014','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'无锡市','GD0014',4,4,628,4,100,0,'system',DATE_ADD(NOW(), INTERVAL -352800 SECOND)),
(15,'六合阿芳','13800000015','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'无锡市','GD0015',5,1,199,22,100,0,'system',DATE_ADD(NOW(), INTERVAL -2451600 SECOND)),
(16,'浦口老钱','13800000016','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'无锡市','GD0016',3,1,238,3,100,0,'system',DATE_ADD(NOW(), INTERVAL -932400 SECOND)),
(17,'栖霞小赵','13800000017','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'无锡市','GD0017',2,3,433,5,100,0,'system',DATE_ADD(NOW(), INTERVAL -1339200 SECOND)),
(18,'溧水阿明','13800000018','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'无锡市','GD0018',4,2,354,35,100,0,'system',DATE_ADD(NOW(), INTERVAL -3052800 SECOND)),
(19,'高淳老孙','13800000019','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0019',3,3,466,11,100,0,'system',DATE_ADD(NOW(), INTERVAL -2098800 SECOND)),
(20,'雨花台小吴','13800000020','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'南京市','GD0020',2,2,299,16,100,0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND)),
(21,'牌桌诸葛','13800000021','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'合肥市','GD0021',2,3,361,36,100,0,'system',DATE_ADD(NOW(), INTERVAL -2307600 SECOND)),
(22,'同花顺子','13800000022','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'南京市','GD0022',5,3,392,29,100,0,'system',DATE_ADD(NOW(), INTERVAL -3441600 SECOND)),
(23,'炸弹达人','13800000023','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0023',4,8,1103,30,75,0,'system',DATE_ADD(NOW(), INTERVAL -2203200 SECOND)),
(24,'逢人配','13800000024','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'无锡市','GD0024',1,6,822,10,55,0,'system',DATE_ADD(NOW(), INTERVAL -1044000 SECOND)),
(25,'钢板高手','13800000025','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'合肥市','GD0025',5,2,327,9,100,0,'system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(26,'连对小能手','13800000026','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0026',3,5,625,39,100,0,'system',DATE_ADD(NOW(), INTERVAL -3369600 SECOND)),
(27,'天王炸','13800000027','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'无锡市','GD0027',3,4,518,7,100,0,'system',DATE_ADD(NOW(), INTERVAL -1969200 SECOND)),
(28,'三带二','13800000028','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'南京市','GD0028',4,2,364,9,100,0,'system',DATE_ADD(NOW(), INTERVAL -2646000 SECOND)),
(29,'红心A','13800000029','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',1,'合肥市','GD0029',3,2,327,1,100,0,'system',DATE_ADD(NOW(), INTERVAL -2671200 SECOND)),
(30,'一条龙','13800000030','$2a$10$FssmdKGXjUFVIdzcsE2qsudtNI9YR71HXxDsS1M/4dh4YWfsa2qZ2',2,'南京市','GD0030',3,3,495,33,100,0,'system',DATE_ADD(NOW(), INTERVAL -856800 SECOND));

INSERT INTO `gd_banner` (`title`,`image`,`link_type`,`link_value`,`sort`,`status`,`create_by`,`create_time`) VALUES
('2026 江苏掼蛋公开赛火热报名中','/api/files/seed/banner1.png',1,'1',1,0,'admin',NOW()),
('掼蛋裁判员认证课程 第三期','/api/files/seed/banner2.png',2,'3',2,0,'admin',NOW()),
('邀请好友，双方各得免费畅玩券','/api/files/seed/banner3.png',0,NULL,3,0,'admin',NOW());

INSERT INTO `gd_match` (`id`,`title`,`base_id`,`start_time`,`duration`,`max_players`,`joined_count`,`level_limit`,`description`,`creator_id`,`status`,`full_notified`,`create_by`,`create_time`) VALUES
(1,'周末下午来一局',2,DATE_ADD(NOW(), INTERVAL 79200 SECOND),3,4,3,3,'文明竞技，按积分规则记录段位，请准时到场。',23,0,0,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND)),
(2,'下班后约两把',5,DATE_ADD(NOW(), INTERVAL 28800 SECOND),3,4,3,NULL,'文明竞技，按积分规则记录段位，请准时到场。',18,0,0,'system',DATE_ADD(NOW(), INTERVAL -57600 SECOND)),
(3,'高手局，黄金以上',5,DATE_ADD(NOW(), INTERVAL 18000 SECOND),3,4,2,4,'文明竞技，按积分规则记录段位，请准时到场。',24,0,0,'system',DATE_ADD(NOW(), INTERVAL -68400 SECOND)),
(4,'新手友好局，欢迎小白',2,DATE_ADD(NOW(), INTERVAL 165600 SECOND),3,4,3,3,'文明竞技，按积分规则记录段位，请准时到场。',1,0,0,'system',DATE_ADD(NOW(), INTERVAL 79200 SECOND)),
(5,'双人搭档练习',2,DATE_ADD(NOW(), INTERVAL 356400 SECOND),3,4,1,NULL,'文明竞技，按积分规则记录段位，请准时到场。',12,0,0,'system',DATE_ADD(NOW(), INTERVAL 270000 SECOND)),
(6,'晚场掼蛋，不见不散',5,DATE_ADD(NOW(), INTERVAL 18000 SECOND),3,4,3,NULL,'文明竞技，按积分规则记录段位，请准时到场。',7,0,0,'system',DATE_ADD(NOW(), INTERVAL -68400 SECOND)),
(7,'午休快乐局',6,DATE_ADD(NOW(), INTERVAL 356400 SECOND),3,4,1,NULL,'文明竞技，按积分规则记录段位，请准时到场。',26,0,0,'system',DATE_ADD(NOW(), INTERVAL 270000 SECOND)),
(8,'老友记牌局',6,DATE_ADD(NOW(), INTERVAL 262800 SECOND),3,4,2,3,'文明竞技，按积分规则记录段位，请准时到场。',16,0,0,'system',DATE_ADD(NOW(), INTERVAL 176400 SECOND)),
(9,'积分冲段局',2,DATE_ADD(NOW(), INTERVAL -154800 SECOND),3,4,4,NULL,'文明竞技，按积分规则记录段位，请准时到场。',15,2,0,'system',DATE_ADD(NOW(), INTERVAL -241200 SECOND)),
(10,'周日早场',5,DATE_ADD(NOW(), INTERVAL -255600 SECOND),3,4,4,4,'文明竞技，按积分规则记录段位，请准时到场。',19,2,0,'system',DATE_ADD(NOW(), INTERVAL -342000 SECOND)),
(11,'周末下午来一局',1,DATE_ADD(NOW(), INTERVAL 176400 SECOND),3,4,2,NULL,'文明竞技，按积分规则记录段位，请准时到场。',18,0,0,'system',DATE_ADD(NOW(), INTERVAL 90000 SECOND)),
(12,'下班后约两把',2,DATE_ADD(NOW(), INTERVAL 435600 SECOND),3,4,2,NULL,'文明竞技，按积分规则记录段位，请准时到场。',14,3,0,'system',DATE_ADD(NOW(), INTERVAL 349200 SECOND)),
(13,'昨晚复盘局',1,DATE_ADD(NOW(), INTERVAL -72000 SECOND),3,4,4,NULL,'文明竞技，按积分规则记录段位，请准时到场。',1,2,1,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(14,'周三夜场',1,DATE_ADD(NOW(), INTERVAL -259200 SECOND),3,4,4,NULL,'文明竞技，按积分规则记录段位，请准时到场。',2,2,1,'system',DATE_ADD(NOW(), INTERVAL -345600 SECOND)),
(15,'明晚牌友局',1,DATE_ADD(NOW(), INTERVAL 118800 SECOND),3,4,2,NULL,'文明竞技，按积分规则记录段位，请准时到场。',3,0,0,'system',DATE_ADD(NOW(), INTERVAL 32400 SECOND)),
(16,'今晚差一人',1,DATE_ADD(NOW(), INTERVAL 21600 SECOND),3,4,3,NULL,'文明竞技，按积分规则记录段位，请准时到场。',8,0,0,'system',DATE_ADD(NOW(), INTERVAL -64800 SECOND)),
(17,'河西晚场',2,DATE_ADD(NOW(), INTERVAL 36000 SECOND),3,4,2,NULL,'文明竞技，按积分规则记录段位，请准时到场。',11,0,0,'system',DATE_ADD(NOW(), INTERVAL -50400 SECOND));

INSERT INTO `gd_match_member` (`match_id`,`member_id`,`status`,`create_by`,`create_time`,`result`,`result_points`) VALUES
(1,23,0,'system',DATE_ADD(NOW(), INTERVAL 7200 SECOND),0,NULL),
(1,17,0,'system',DATE_ADD(NOW(), INTERVAL 7200 SECOND),0,NULL),
(1,12,0,'system',DATE_ADD(NOW(), INTERVAL 7200 SECOND),0,NULL),
(2,18,0,'system',DATE_ADD(NOW(), INTERVAL -43200 SECOND),0,NULL),
(2,22,0,'system',DATE_ADD(NOW(), INTERVAL -43200 SECOND),0,NULL),
(2,8,0,'system',DATE_ADD(NOW(), INTERVAL -43200 SECOND),0,NULL),
(3,24,0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND),0,NULL),
(3,7,0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND),0,NULL),
(4,1,0,'system',DATE_ADD(NOW(), INTERVAL 93600 SECOND),0,NULL),
(4,17,0,'system',DATE_ADD(NOW(), INTERVAL 93600 SECOND),0,NULL),
(4,10,0,'system',DATE_ADD(NOW(), INTERVAL 93600 SECOND),0,NULL),
(5,12,0,'system',DATE_ADD(NOW(), INTERVAL 284400 SECOND),0,NULL),
(6,7,0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND),0,NULL),
(6,8,0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND),0,NULL),
(6,17,0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND),0,NULL),
(7,26,0,'system',DATE_ADD(NOW(), INTERVAL 284400 SECOND),0,NULL),
(8,16,0,'system',DATE_ADD(NOW(), INTERVAL 190800 SECOND),0,NULL),
(8,14,0,'system',DATE_ADD(NOW(), INTERVAL 190800 SECOND),0,NULL),
(9,15,0,'system',DATE_ADD(NOW(), INTERVAL -226800 SECOND),0,NULL),
(9,25,0,'system',DATE_ADD(NOW(), INTERVAL -226800 SECOND),0,NULL),
(9,3,0,'system',DATE_ADD(NOW(), INTERVAL -226800 SECOND),0,NULL),
(9,6,0,'system',DATE_ADD(NOW(), INTERVAL -226800 SECOND),0,NULL),
(10,19,0,'system',DATE_ADD(NOW(), INTERVAL -327600 SECOND),0,NULL),
(10,27,0,'system',DATE_ADD(NOW(), INTERVAL -327600 SECOND),0,NULL),
(10,22,0,'system',DATE_ADD(NOW(), INTERVAL -327600 SECOND),0,NULL),
(10,5,0,'system',DATE_ADD(NOW(), INTERVAL -327600 SECOND),0,NULL),
(11,18,0,'system',DATE_ADD(NOW(), INTERVAL 104400 SECOND),0,NULL),
(11,1,0,'system',DATE_ADD(NOW(), INTERVAL 104400 SECOND),0,NULL),
(12,14,0,'system',DATE_ADD(NOW(), INTERVAL 363600 SECOND),0,NULL),
(12,28,0,'system',DATE_ADD(NOW(), INTERVAL 363600 SECOND),0,NULL),
(13,1,0,'system',DATE_ADD(NOW(), INTERVAL -144000 SECOND),0,NULL),
(13,2,0,'system',DATE_ADD(NOW(), INTERVAL -144000 SECOND),0,NULL),
(13,3,0,'system',DATE_ADD(NOW(), INTERVAL -144000 SECOND),0,NULL),
(13,4,0,'system',DATE_ADD(NOW(), INTERVAL -144000 SECOND),0,NULL),
(14,2,0,'system',DATE_ADD(NOW(), INTERVAL -331200 SECOND),1,3),
(14,1,0,'system',DATE_ADD(NOW(), INTERVAL -331200 SECOND),1,3),
(14,5,0,'system',DATE_ADD(NOW(), INTERVAL -331200 SECOND),2,0),
(14,6,0,'system',DATE_ADD(NOW(), INTERVAL -331200 SECOND),2,0),
(15,3,0,'system',DATE_ADD(NOW(), INTERVAL 46800 SECOND),0,NULL),
(15,7,0,'system',DATE_ADD(NOW(), INTERVAL 46800 SECOND),0,NULL),
(16,8,0,'system',DATE_ADD(NOW(), INTERVAL -50400 SECOND),0,NULL),
(16,9,0,'system',DATE_ADD(NOW(), INTERVAL -50400 SECOND),0,NULL),
(16,10,0,'system',DATE_ADD(NOW(), INTERVAL -50400 SECOND),0,NULL),
(17,11,0,'system',DATE_ADD(NOW(), INTERVAL -36000 SECOND),0,NULL),
(17,12,0,'system',DATE_ADD(NOW(), INTERVAL -36000 SECOND),0,NULL);

INSERT INTO `gd_member_follow` (`member_id`,`follow_id`,`create_by`,`create_time`) VALUES
(1,2,'system',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(2,1,'system',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(1,3,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND)),
(3,1,'system',DATE_ADD(NOW(), INTERVAL -1209600 SECOND)),
(1,5,'system',DATE_ADD(NOW(), INTERVAL -777600 SECOND)),
(5,1,'system',DATE_ADD(NOW(), INTERVAL -777600 SECOND)),
(1,7,'system',DATE_ADD(NOW(), INTERVAL -259200 SECOND)),
(8,1,'system',DATE_ADD(NOW(), INTERVAL -518400 SECOND)),
(9,1,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND)),
(2,3,'system',DATE_ADD(NOW(), INTERVAL -1036800 SECOND)),
(3,2,'system',DATE_ADD(NOW(), INTERVAL -1036800 SECOND)),
(4,1,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(6,2,'system',DATE_ADD(NOW(), INTERVAL -345600 SECOND)),
(2,6,'system',DATE_ADD(NOW(), INTERVAL -345600 SECOND)),
(10,1,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND));

INSERT INTO `gd_match_review` (`match_id`,`reviewer_id`,`target_id`,`punctual`,`manner`,`skill`,`tags`,`content`,`status`,`create_by`,`create_time`) VALUES
(14,2,1,5,5,4,'守时,配合默契','老张出牌稳，配合很舒服，下次还约！',0,'system',DATE_ADD(NOW(), INTERVAL -252000 SECOND)),
(14,5,1,5,4,5,'牌技高,守时','记牌太准了，学到了',0,'system',DATE_ADD(NOW(), INTERVAL -248400 SECOND)),
(14,6,1,4,5,4,'牌品好,沟通友好',NULL,0,'system',DATE_ADD(NOW(), INTERVAL -244800 SECOND)),
(14,1,2,5,5,4,'配合默契,守时','搭档默契',0,'system',DATE_ADD(NOW(), INTERVAL -252000 SECOND)),
(14,6,5,3,4,3,'迟到','晚到了十分钟',0,'system',DATE_ADD(NOW(), INTERVAL -244800 SECOND)),
(13,2,1,5,5,5,'守时,牌品好,耐心教新手','昨晚手气不错，人也好',0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND)),
(14,5,6,4,2,3,'情绪激动','输牌后有点急，内容已被平台隐藏',1,'system',DATE_ADD(NOW(), INTERVAL -248400 SECOND));

INSERT INTO `gd_event` (`id`,`name`,`cover`,`event_type`,`base_id`,`start_time`,`end_time`,`signup_end_time`,`max_players`,`signup_count`,`champion_points`,`play_mode`,`format`,`total_rounds`,`current_round`,`rules`,`intro`,`status`,`create_by`,`create_time`) VALUES
(1,'2026 江苏掼蛋公开赛（南京站）','/api/files/seed/event1.png',4,1,DATE_ADD(NOW(), INTERVAL 864000 SECOND),DATE_ADD(NOW(), INTERVAL 950400 SECOND),DATE_ADD(NOW(), INTERVAL 691200 SECOND),128,5,200,2,1,5,0,'采用中国掼蛋竞技规则，瑞士移位制，按局分计算积分；严禁任何形式的赌博行为。','本赛事为纯竞技积分赛事，成绩计入平台积分与段位排行榜。',0,'admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(2,'新街口月度积分赛·十二月','/api/files/seed/event2.png',1,1,DATE_ADD(NOW(), INTERVAL 345600 SECOND),DATE_ADD(NOW(), INTERVAL 367200 SECOND),DATE_ADD(NOW(), INTERVAL 259200 SECOND),64,5,100,1,1,3,0,'采用中国掼蛋竞技规则，瑞士移位制，按局分计算积分；严禁任何形式的赌博行为。','本赛事为纯竞技积分赛事，成绩计入平台积分与段位排行榜。',0,'admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(3,'苏州观前双人搭档赛','/api/files/seed/event3.png',2,3,DATE_ADD(NOW(), INTERVAL 1296000 SECOND),DATE_ADD(NOW(), INTERVAL 1324800 SECOND),DATE_ADD(NOW(), INTERVAL 1123200 SECOND),48,5,120,2,1,3,0,'采用中国掼蛋竞技规则，瑞士移位制，按局分计算积分；严禁任何形式的赌博行为。','本赛事为纯竞技积分赛事，成绩计入平台积分与段位排行榜。',0,'admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(4,'奥体基地十一月冠军赛','/api/files/seed/event4.png',1,2,DATE_ADD(NOW(), INTERVAL -1036800 SECOND),DATE_ADD(NOW(), INTERVAL -1008000 SECOND),DATE_ADD(NOW(), INTERVAL -1209600 SECOND),64,8,100,1,1,3,0,'采用中国掼蛋竞技规则，瑞士移位制，按局分计算积分；严禁任何形式的赌博行为。','本赛事为纯竞技积分赛事，成绩计入平台积分与段位排行榜。',2,'admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(5,'太湖杯团体邀请赛','/api/files/seed/event5.png',3,4,DATE_ADD(NOW(), INTERVAL -7200 SECOND),DATE_ADD(NOW(), INTERVAL 21600 SECOND),DATE_ADD(NOW(), INTERVAL -86400 SECOND),32,8,150,2,1,3,1,'采用中国掼蛋竞技规则，瑞士移位制，按局分计算积分；严禁任何形式的赌博行为。','本赛事为纯竞技积分赛事，成绩计入平台积分与段位排行榜。',1,'admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND));

INSERT INTO `gd_event_signup` (`event_id`,`member_id`,`team_name`,`phone`,`status`,`create_by`,`create_time`,`partner_id`,`partner_status`) VALUES
(1,9,NULL,'13800000009',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(1,7,NULL,'13800000007',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(1,10,NULL,'13800000010',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(1,17,NULL,'13800000017',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(1,8,NULL,'13800000008',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(2,25,NULL,'13800000025',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(2,19,NULL,'13800000019',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(2,11,NULL,'13800000011',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(2,9,NULL,'13800000009',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(2,18,NULL,'13800000018',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(3,14,NULL,'13800000014',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(3,27,NULL,'13800000027',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(3,5,NULL,'13800000005',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(3,30,NULL,'13800000030',0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,0),
(4,24,NULL,'13800000024',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(4,12,NULL,'13800000012',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(4,15,NULL,'13800000015',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(4,22,NULL,'13800000022',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(4,19,NULL,'13800000019',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(4,17,NULL,'13800000017',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(4,14,NULL,'13800000014',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(4,25,NULL,'13800000025',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,5,'钟山队','13800000005',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,18,'秦淮队','13800000018',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,30,'太湖队','13800000030',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,17,'姑苏队','13800000017',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,27,'玄武队','13800000027',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,1,'鼓楼队','13800000001',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,15,'滨湖队','13800000015',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(5,6,'梁溪队','13800000006',0,'system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND),NULL,0),
(3,2,'新街口双子星','13800000002',0,'system',DATE_ADD(NOW(), INTERVAL -18000 SECOND),1,1);

INSERT INTO `gd_event_score` (`event_id`,`member_id`,`ranking`,`points`,`remark`,`create_by`,`create_time`) VALUES
(4,24,1,100,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(4,12,2,88,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(4,15,3,76,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(4,22,4,64,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(4,19,5,52,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(4,17,6,40,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(4,14,7,28,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(4,25,8,16,'','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND));

INSERT INTO `gd_point_log` (`member_id`,`change_points`,`after_points`,`source_type`,`biz_id`,`remark`,`create_by`,`create_time`) VALUES
(24,100,822,1,4,'【奥体基地十一月冠军赛】第 1 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(12,88,522,1,4,'【奥体基地十一月冠军赛】第 2 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(15,76,199,1,4,'【奥体基地十一月冠军赛】第 3 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(22,64,392,1,4,'【奥体基地十一月冠军赛】第 4 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(19,52,466,1,4,'【奥体基地十一月冠军赛】第 5 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(17,40,433,1,4,'【奥体基地十一月冠军赛】第 6 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(14,28,628,1,4,'【奥体基地十一月冠军赛】第 7 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND)),
(25,16,327,1,4,'【奥体基地十一月冠军赛】第 8 名','admin',DATE_ADD(NOW(), INTERVAL -950400 SECOND));

INSERT INTO `gd_point_log` (`member_id`,`change_points`,`after_points`,`source_type`,`biz_id`,`remark`,`create_by`,`create_time`) VALUES
(1,120,120,1,4,'【奥体基地十月积分赛】第 3 名','admin',DATE_ADD(NOW(), INTERVAL -3456000 SECOND)),
(1,30,150,3,NULL,'约局完成奖励','system',DATE_ADD(NOW(), INTERVAL -2851200 SECOND)),
(1,180,330,1,4,'【新街口周末积分赛】冠军','admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(1,-12,318,4,NULL,'赛事成绩更正回退','admin',DATE_ADD(NOW(), INTERVAL -1641600 SECOND)),
(1,80,395,2,NULL,'参与平台推广活动奖励','admin',DATE_ADD(NOW(), INTERVAL -518400 SECOND)),
(1,3,398,3,14,'约局【周三夜场】胜','system',DATE_ADD(NOW(), INTERVAL -244800 SECOND));

INSERT INTO `gd_rank_log` (`member_id`,`before_level`,`after_level`,`remark`,`create_by`,`create_time`) VALUES
(1,2,3,'积分达标晋升白银','admin',DATE_ADD(NOW(), INTERVAL -1641600 SECOND)),
(3,3,4,'冠军赛成绩优异晋升','admin',DATE_ADD(NOW(), INTERVAL -864000 SECOND)),
(7,4,5,'积分达标晋升','admin',DATE_ADD(NOW(), INTERVAL -432000 SECOND));

INSERT INTO `gd_course` (`id`,`name`,`cover`,`course_type`,`teacher`,`base_id`,`start_time`,`hours`,`capacity`,`signup_count`,`certificate`,`intro`,`status`,`create_by`,`create_time`) VALUES
(1,'掼蛋入门：规则与基本打法','/api/files/seed/course1.png',1,'王教练',1,DATE_ADD(NOW(), INTERVAL 259200 SECOND),2,30,6,NULL,'从零开始学习掼蛋规则、牌型与基本配合。',0,'admin',DATE_ADD(NOW(), INTERVAL -604800 SECOND)),
(2,'进阶：记牌与搭档配合','/api/files/seed/course2.png',2,'李老师',2,DATE_ADD(NOW(), INTERVAL 518400 SECOND),3,24,4,NULL,'提升记牌能力、读牌技巧与搭档默契。',0,'admin',DATE_ADD(NOW(), INTERVAL -518400 SECOND)),
(3,'掼蛋裁判员认证（第三期）','/api/files/seed/course3.png',3,'省掼蛋协会',1,DATE_ADD(NOW(), INTERVAL 1036800 SECOND),8,40,3,'掼蛋裁判员资格证书','系统学习竞赛规则与裁判执裁流程，考核通过颁发证书。',0,'admin',DATE_ADD(NOW(), INTERVAL -432000 SECOND)),
(4,'掼蛋教练员认证','/api/files/seed/course4.png',4,'陈大师',3,DATE_ADD(NOW(), INTERVAL 1728000 SECOND),12,20,2,'掼蛋教练员资格证书','面向基地经营者与资深玩家的教练培训。',0,'admin',DATE_ADD(NOW(), INTERVAL -259200 SECOND));

INSERT INTO `gd_course_signup` (`course_id`,`member_id`,`phone`,`status`,`create_by`,`create_time`) VALUES
(1,20,'13800000020',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(1,1,'13800000001',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(1,25,'13800000025',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(1,26,'13800000026',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(1,5,'13800000005',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(1,6,'13800000006',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(2,5,'13800000005',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(2,16,'13800000016',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(2,20,'13800000020',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(2,24,'13800000024',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(3,4,'13800000004',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(3,18,'13800000018',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(3,2,'13800000002',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(4,11,'13800000011',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(4,22,'13800000022',0,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND));

INSERT INTO `gd_card_type` (`id`,`name`,`price`,`free_times`,`valid_days`,`description`,`color`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,'985元尊享卡',985.0,30,365,'指定基地全年 30 次免费畅玩，享赛事优先报名。仅限场地使用，不可提现、转赠。','#C9A063',1,0,'admin',NOW()),
(2,'211元畅玩卡',211.0,6,90,'指定基地 90 天内 6 次免费畅玩。仅限场地使用，不可提现、转赠。','#4A7CF6',2,0,'admin',NOW());

INSERT INTO `gd_card_order` (`id`,`order_no`,`member_id`,`card_type_id`,`card_name`,`base_id`,`amount`,`pay_status`,`pay_channel`,`pay_time`,`transaction_no`,`create_by`,`create_time`) VALUES
(1,'GD202611040700000001',17,2,'211元畅玩卡',4,211.0,1,1,DATE_ADD(NOW(), INTERVAL -2170800 SECOND),'MOCK0000000001','system',DATE_ADD(NOW(), INTERVAL -2170800 SECOND)),
(2,'GD202611121000000002',2,1,'985元尊享卡',4,985.0,1,1,DATE_ADD(NOW(), INTERVAL -1468800 SECOND),'MOCK0000000002','system',DATE_ADD(NOW(), INTERVAL -1468800 SECOND)),
(3,'GD202611070200000003',15,2,'211元畅玩卡',2,211.0,1,1,DATE_ADD(NOW(), INTERVAL -1929600 SECOND),'MOCK0000000003','system',DATE_ADD(NOW(), INTERVAL -1929600 SECOND)),
(4,'GD202611120400000004',17,1,'985元尊享卡',3,985.0,1,1,DATE_ADD(NOW(), INTERVAL -1490400 SECOND),'MOCK0000000004','system',DATE_ADD(NOW(), INTERVAL -1490400 SECOND)),
(5,'GD202611270300000005',13,2,'211元畅玩卡',3,211.0,1,1,DATE_ADD(NOW(), INTERVAL -198000 SECOND),'MOCK0000000005','system',DATE_ADD(NOW(), INTERVAL -198000 SECOND)),
(6,'GD202611061400000006',10,1,'985元尊享卡',2,985.0,1,1,DATE_ADD(NOW(), INTERVAL -1972800 SECOND),'MOCK0000000006','system',DATE_ADD(NOW(), INTERVAL -1972800 SECOND)),
(7,'GD202611220700000007',29,1,'985元尊享卡',4,985.0,1,1,DATE_ADD(NOW(), INTERVAL -615600 SECOND),'MOCK0000000007','system',DATE_ADD(NOW(), INTERVAL -615600 SECOND)),
(8,'GD202611062100000008',27,1,'985元尊享卡',2,985.0,1,1,DATE_ADD(NOW(), INTERVAL -1947600 SECOND),'MOCK0000000008','system',DATE_ADD(NOW(), INTERVAL -1947600 SECOND)),
(9,'GD202611052300000009',12,2,'211元畅玩卡',1,211.0,1,1,DATE_ADD(NOW(), INTERVAL -2026800 SECOND),'MOCK0000000009','system',DATE_ADD(NOW(), INTERVAL -2026800 SECOND)),
(10,'GD202611151000000010',11,2,'211元畅玩卡',4,211.0,1,1,DATE_ADD(NOW(), INTERVAL -1209600 SECOND),'MOCK0000000010','system',DATE_ADD(NOW(), INTERVAL -1209600 SECOND)),
(11,'GD202611260300000011',10,2,'211元畅玩卡',1,211.0,1,1,DATE_ADD(NOW(), INTERVAL -284400 SECOND),'MOCK0000000011','system',DATE_ADD(NOW(), INTERVAL -284400 SECOND)),
(12,'GD202611280500000012',3,2,'211元畅玩卡',3,211.0,1,1,DATE_ADD(NOW(), INTERVAL -104400 SECOND),'MOCK0000000012','system',DATE_ADD(NOW(), INTERVAL -104400 SECOND)),
(13,'GD202611170600000013',28,2,'211元畅玩卡',3,211.0,1,1,DATE_ADD(NOW(), INTERVAL -1051200 SECOND),'MOCK0000000013','system',DATE_ADD(NOW(), INTERVAL -1051200 SECOND)),
(14,'GD202611280500000014',11,1,'985元尊享卡',3,985.0,1,1,DATE_ADD(NOW(), INTERVAL -104400 SECOND),'MOCK0000000014','system',DATE_ADD(NOW(), INTERVAL -104400 SECOND)),
(15,'GD202611261500000015',21,1,'985元尊享卡',3,985.0,1,1,DATE_ADD(NOW(), INTERVAL -241200 SECOND),'MOCK0000000015','system',DATE_ADD(NOW(), INTERVAL -241200 SECOND)),
(16,'GD202611290000000016',9,1,'985元尊享卡',4,985.0,2,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -36000 SECOND)),
(17,'GD202611271800000017',30,2,'211元畅玩卡',2,211.0,0,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -144000 SECOND)),
(18,'GD202611280500000018',4,1,'985元尊享卡',3,985.0,0,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -104400 SECOND)),
(99,'GD202609251000000099',1,1,'985元尊享卡',1,985.0,1,1,DATE_ADD(NOW(), INTERVAL -5616000 SECOND),'MOCK0000000099','system',DATE_ADD(NOW(), INTERVAL -5616000 SECOND)),
(100,'GD202610301000000100',1,2,'211元畅玩卡',2,211.0,1,1,DATE_ADD(NOW(), INTERVAL -2592000 SECOND),'MOCK0000000100','system',DATE_ADD(NOW(), INTERVAL -2592000 SECOND));

INSERT INTO `gd_member_card` (`id`,`card_no`,`member_id`,`card_type_id`,`card_name`,`base_id`,`total_times`,`remain_times`,`expire_time`,`status`,`order_id`,`create_by`,`create_time`) VALUES
(1,'C2026110400001',17,2,'211元畅玩卡',4,6,2,DATE_ADD(NOW(), INTERVAL 5605200 SECOND),0,1,'system',DATE_ADD(NOW(), INTERVAL -2170800 SECOND)),
(2,'C2026111200002',2,1,'985元尊享卡',4,30,30,DATE_ADD(NOW(), INTERVAL 30067200 SECOND),0,2,'system',DATE_ADD(NOW(), INTERVAL -1468800 SECOND)),
(3,'C2026110700003',15,2,'211元畅玩卡',2,6,3,DATE_ADD(NOW(), INTERVAL 5846400 SECOND),0,3,'system',DATE_ADD(NOW(), INTERVAL -1929600 SECOND)),
(4,'C2026111200004',17,1,'985元尊享卡',3,30,27,DATE_ADD(NOW(), INTERVAL 30045600 SECOND),0,4,'system',DATE_ADD(NOW(), INTERVAL -1490400 SECOND)),
(5,'C2026112700005',13,2,'211元畅玩卡',3,6,3,DATE_ADD(NOW(), INTERVAL 7578000 SECOND),0,5,'system',DATE_ADD(NOW(), INTERVAL -198000 SECOND)),
(6,'C2026110600006',10,1,'985元尊享卡',2,30,28,DATE_ADD(NOW(), INTERVAL 29563200 SECOND),0,6,'system',DATE_ADD(NOW(), INTERVAL -1972800 SECOND)),
(7,'C2026112200007',29,1,'985元尊享卡',4,30,27,DATE_ADD(NOW(), INTERVAL 30920400 SECOND),0,7,'system',DATE_ADD(NOW(), INTERVAL -615600 SECOND)),
(8,'C2026110600008',27,1,'985元尊享卡',2,30,26,DATE_ADD(NOW(), INTERVAL 29588400 SECOND),0,8,'system',DATE_ADD(NOW(), INTERVAL -1947600 SECOND)),
(9,'C2026110500009',12,2,'211元畅玩卡',1,6,6,DATE_ADD(NOW(), INTERVAL 5749200 SECOND),0,9,'system',DATE_ADD(NOW(), INTERVAL -2026800 SECOND)),
(10,'C2026111500010',11,2,'211元畅玩卡',4,6,3,DATE_ADD(NOW(), INTERVAL 6566400 SECOND),0,10,'system',DATE_ADD(NOW(), INTERVAL -1209600 SECOND)),
(11,'C2026112600011',10,2,'211元畅玩卡',1,6,6,DATE_ADD(NOW(), INTERVAL 7491600 SECOND),0,11,'system',DATE_ADD(NOW(), INTERVAL -284400 SECOND)),
(12,'C2026112800012',3,2,'211元畅玩卡',3,6,4,DATE_ADD(NOW(), INTERVAL 7671600 SECOND),0,12,'system',DATE_ADD(NOW(), INTERVAL -104400 SECOND)),
(13,'C2026111700013',28,2,'211元畅玩卡',3,6,2,DATE_ADD(NOW(), INTERVAL 6724800 SECOND),0,13,'system',DATE_ADD(NOW(), INTERVAL -1051200 SECOND)),
(14,'C2026112800014',11,1,'985元尊享卡',3,30,27,DATE_ADD(NOW(), INTERVAL 31431600 SECOND),0,14,'system',DATE_ADD(NOW(), INTERVAL -104400 SECOND)),
(15,'C2026112600015',21,1,'985元尊享卡',3,30,29,DATE_ADD(NOW(), INTERVAL 31294800 SECOND),0,15,'system',DATE_ADD(NOW(), INTERVAL -241200 SECOND)),
(99,'C2026110100099',1,1,'985元尊享卡',1,30,26,DATE_ADD(NOW(), INTERVAL 25920000 SECOND),0,99,'system',DATE_ADD(NOW(), INTERVAL -5616000 SECOND)),
(100,'C2026110100100',1,2,'211元畅玩卡',2,6,5,DATE_ADD(NOW(), INTERVAL 5184000 SECOND),0,100,'system',DATE_ADD(NOW(), INTERVAL -2592000 SECOND));

INSERT INTO `gd_verify_record` (`member_id`,`member_card_id`,`coupon_id`,`base_id`,`verify_type`,`verify_way`,`times`,`operator_name`,`remark`,`create_by`,`create_time`) VALUES
(17,1,NULL,4,1,1,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -2077200 SECOND)),
(17,1,NULL,4,1,1,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1990800 SECOND)),
(17,1,NULL,4,1,1,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1904400 SECOND)),
(17,1,NULL,4,1,1,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1818000 SECOND)),
(15,3,NULL,2,1,2,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1836000 SECOND)),
(15,3,NULL,2,1,2,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1749600 SECOND)),
(15,3,NULL,2,1,1,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1663200 SECOND)),
(17,4,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1396800 SECOND)),
(17,4,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1310400 SECOND)),
(17,4,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1224000 SECOND)),
(13,5,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -104400 SECOND)),
(13,5,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -18000 SECOND)),
(13,5,NULL,3,1,2,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL 68400 SECOND)),
(10,6,NULL,2,1,1,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1879200 SECOND)),
(10,6,NULL,2,1,1,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1792800 SECOND)),
(29,7,NULL,4,1,1,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -522000 SECOND)),
(29,7,NULL,4,1,1,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -435600 SECOND)),
(29,7,NULL,4,1,2,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -349200 SECOND)),
(27,8,NULL,2,1,1,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1854000 SECOND)),
(27,8,NULL,2,1,1,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1767600 SECOND)),
(27,8,NULL,2,1,1,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1681200 SECOND)),
(27,8,NULL,2,1,1,1,'张经理（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1594800 SECOND)),
(11,10,NULL,4,1,1,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1116000 SECOND)),
(11,10,NULL,4,1,2,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1029600 SECOND)),
(11,10,NULL,4,1,2,1,'张经理（无锡太湖掼蛋俱乐部）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -943200 SECOND)),
(3,12,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -10800 SECOND)),
(3,12,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL 75600 SECOND)),
(28,13,NULL,3,1,2,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -957600 SECOND)),
(28,13,NULL,3,1,2,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -871200 SECOND)),
(28,13,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -784800 SECOND)),
(28,13,NULL,3,1,2,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -698400 SECOND)),
(11,14,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -10800 SECOND)),
(11,14,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL 75600 SECOND)),
(11,14,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL 162000 SECOND)),
(21,15,NULL,3,1,1,1,'张经理（苏州观前掼蛋会所）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -147600 SECOND)),
(1,99,NULL,1,1,1,1,'张经理（南京新街口掼蛋竞技馆）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -5349600 SECOND)),
(1,99,NULL,1,1,1,1,'张经理（南京新街口掼蛋竞技馆）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -4744800 SECOND)),
(1,99,NULL,1,1,1,1,'张经理（南京新街口掼蛋竞技馆）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -4140000 SECOND)),
(1,99,NULL,1,1,1,1,'张经理（南京新街口掼蛋竞技馆）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -3535200 SECOND)),
(1,100,NULL,2,1,2,1,'运营专员','后台扣次','system',DATE_ADD(NOW(), INTERVAL -2246400 SECOND));

INSERT INTO `gd_coupon_template` (`id`,`name`,`coupon_type`,`free_times`,`valid_days`,`issue_scene`,`total_count`,`issued_count`,`base_id`,`description`,`status`,`create_by`,`create_time`) VALUES
(1,'邀请好友奖励券',1,1,30,1,-1,25,NULL,'邀请好友注册成功获得，全部合作基地通用 1 次免费畅玩',0,'admin',NOW()),
(2,'好友见面礼券',1,1,30,2,-1,25,NULL,'通过好友邀请注册获得，全部合作基地通用 1 次免费畅玩',0,'admin',NOW()),
(3,'新人注册礼券',1,1,15,3,10000,30,NULL,'新用户注册即送 1 次免费畅玩',0,'admin',NOW()),
(4,'新街口开业体验券',1,1,7,4,200,0,1,'仅限南京新街口掼蛋竞技馆使用',0,'admin',NOW());

INSERT INTO `gd_member_coupon` (`coupon_code`,`template_id`,`coupon_name`,`member_id`,`free_times`,`source`,`status`,`expire_time`,`use_time`,`use_base_id`,`base_id`,`create_by`,`create_time`) VALUES
('Q00000001',1,'邀请好友奖励券',4,1,1,0,DATE_ADD(NOW(), INTERVAL 1753200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -838800 SECOND)),
('Q00000002',2,'好友见面礼券',6,1,1,1,DATE_ADD(NOW(), INTERVAL 1753200 SECOND),DATE_ADD(NOW(), INTERVAL -579600 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -838800 SECOND)),
('Q00000003',1,'邀请好友奖励券',1,1,1,0,DATE_ADD(NOW(), INTERVAL -669600 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -3261600 SECOND)),
('Q00000004',2,'好友见面礼券',7,1,1,1,DATE_ADD(NOW(), INTERVAL -669600 SECOND),DATE_ADD(NOW(), INTERVAL -3002400 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -3261600 SECOND)),
('Q00000005',1,'邀请好友奖励券',1,1,1,0,DATE_ADD(NOW(), INTERVAL -522000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -3114000 SECOND)),
('Q00000006',2,'好友见面礼券',8,1,1,0,DATE_ADD(NOW(), INTERVAL -522000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -3114000 SECOND)),
('Q00000007',1,'邀请好友奖励券',4,1,1,0,DATE_ADD(NOW(), INTERVAL 813600 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1778400 SECOND)),
('Q00000008',2,'好友见面礼券',9,1,1,1,DATE_ADD(NOW(), INTERVAL 813600 SECOND),DATE_ADD(NOW(), INTERVAL -1519200 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -1778400 SECOND)),
('Q00000009',1,'邀请好友奖励券',2,1,1,1,DATE_ADD(NOW(), INTERVAL 1288800 SECOND),DATE_ADD(NOW(), INTERVAL -1044000 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -1303200 SECOND)),
('Q00000010',2,'好友见面礼券',10,1,1,0,DATE_ADD(NOW(), INTERVAL 1288800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1303200 SECOND)),
('Q00000011',1,'邀请好友奖励券',4,1,1,0,DATE_ADD(NOW(), INTERVAL 968400 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1623600 SECOND)),
('Q00000012',2,'好友见面礼券',11,1,1,0,DATE_ADD(NOW(), INTERVAL 968400 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1623600 SECOND)),
('Q00000013',1,'邀请好友奖励券',3,1,1,0,DATE_ADD(NOW(), INTERVAL 1760400 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -831600 SECOND)),
('Q00000014',2,'好友见面礼券',12,1,1,0,DATE_ADD(NOW(), INTERVAL 1760400 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -831600 SECOND)),
('Q00000015',1,'邀请好友奖励券',5,1,1,0,DATE_ADD(NOW(), INTERVAL 828000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1764000 SECOND)),
('Q00000016',2,'好友见面礼券',13,1,1,0,DATE_ADD(NOW(), INTERVAL 828000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1764000 SECOND)),
('Q00000017',1,'邀请好友奖励券',4,1,1,0,DATE_ADD(NOW(), INTERVAL 2239200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -352800 SECOND)),
('Q00000018',2,'好友见面礼券',14,1,1,1,DATE_ADD(NOW(), INTERVAL 2239200 SECOND),DATE_ADD(NOW(), INTERVAL -93600 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -352800 SECOND)),
('Q00000019',1,'邀请好友奖励券',5,1,1,1,DATE_ADD(NOW(), INTERVAL 140400 SECOND),DATE_ADD(NOW(), INTERVAL -2192400 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -2451600 SECOND)),
('Q00000020',2,'好友见面礼券',15,1,1,1,DATE_ADD(NOW(), INTERVAL 140400 SECOND),DATE_ADD(NOW(), INTERVAL -2192400 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -2451600 SECOND)),
('Q00000021',1,'邀请好友奖励券',3,1,1,0,DATE_ADD(NOW(), INTERVAL 1659600 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -932400 SECOND)),
('Q00000022',2,'好友见面礼券',16,1,1,1,DATE_ADD(NOW(), INTERVAL 1659600 SECOND),DATE_ADD(NOW(), INTERVAL -673200 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -932400 SECOND)),
('Q00000023',1,'邀请好友奖励券',2,1,1,0,DATE_ADD(NOW(), INTERVAL 1252800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1339200 SECOND)),
('Q00000024',2,'好友见面礼券',17,1,1,0,DATE_ADD(NOW(), INTERVAL 1252800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1339200 SECOND)),
('Q00000025',1,'邀请好友奖励券',4,1,1,0,DATE_ADD(NOW(), INTERVAL -460800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -3052800 SECOND)),
('Q00000026',2,'好友见面礼券',18,1,1,0,DATE_ADD(NOW(), INTERVAL -460800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -3052800 SECOND)),
('Q00000027',1,'邀请好友奖励券',3,1,1,1,DATE_ADD(NOW(), INTERVAL 493200 SECOND),DATE_ADD(NOW(), INTERVAL -1839600 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -2098800 SECOND)),
('Q00000028',2,'好友见面礼券',19,1,1,1,DATE_ADD(NOW(), INTERVAL 493200 SECOND),DATE_ADD(NOW(), INTERVAL -1839600 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -2098800 SECOND)),
('Q00000029',1,'邀请好友奖励券',2,1,1,0,DATE_ADD(NOW(), INTERVAL 2538000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND)),
('Q00000030',2,'好友见面礼券',20,1,1,1,DATE_ADD(NOW(), INTERVAL 2538000 SECOND),DATE_ADD(NOW(), INTERVAL 205200 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND)),
('Q00000031',1,'邀请好友奖励券',2,1,1,0,DATE_ADD(NOW(), INTERVAL 284400 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -2307600 SECOND)),
('Q00000032',2,'好友见面礼券',21,1,1,1,DATE_ADD(NOW(), INTERVAL 284400 SECOND),DATE_ADD(NOW(), INTERVAL -2048400 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -2307600 SECOND)),
('Q00000033',1,'邀请好友奖励券',5,1,1,0,DATE_ADD(NOW(), INTERVAL -849600 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -3441600 SECOND)),
('Q00000034',2,'好友见面礼券',22,1,1,1,DATE_ADD(NOW(), INTERVAL -849600 SECOND),DATE_ADD(NOW(), INTERVAL -3182400 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -3441600 SECOND)),
('Q00000035',1,'邀请好友奖励券',4,1,1,0,DATE_ADD(NOW(), INTERVAL 388800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -2203200 SECOND)),
('Q00000036',2,'好友见面礼券',23,1,1,1,DATE_ADD(NOW(), INTERVAL 388800 SECOND),DATE_ADD(NOW(), INTERVAL -1944000 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -2203200 SECOND)),
('Q00000037',1,'邀请好友奖励券',1,1,1,0,DATE_ADD(NOW(), INTERVAL 1548000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1044000 SECOND)),
('Q00000038',2,'好友见面礼券',24,1,1,0,DATE_ADD(NOW(), INTERVAL 1548000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1044000 SECOND)),
('Q00000039',1,'邀请好友奖励券',5,1,1,0,DATE_ADD(NOW(), INTERVAL 2322000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
('Q00000040',2,'好友见面礼券',25,1,1,0,DATE_ADD(NOW(), INTERVAL 2322000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
('Q00000041',1,'邀请好友奖励券',3,1,1,1,DATE_ADD(NOW(), INTERVAL -777600 SECOND),DATE_ADD(NOW(), INTERVAL -3110400 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -3369600 SECOND)),
('Q00000042',2,'好友见面礼券',26,1,1,1,DATE_ADD(NOW(), INTERVAL -777600 SECOND),DATE_ADD(NOW(), INTERVAL -3110400 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -3369600 SECOND)),
('Q00000043',1,'邀请好友奖励券',3,1,1,1,DATE_ADD(NOW(), INTERVAL 622800 SECOND),DATE_ADD(NOW(), INTERVAL -1710000 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -1969200 SECOND)),
('Q00000044',2,'好友见面礼券',27,1,1,0,DATE_ADD(NOW(), INTERVAL 622800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -1969200 SECOND)),
('Q00000045',1,'邀请好友奖励券',4,1,1,0,DATE_ADD(NOW(), INTERVAL -54000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -2646000 SECOND)),
('Q00000046',2,'好友见面礼券',28,1,1,0,DATE_ADD(NOW(), INTERVAL -54000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -2646000 SECOND)),
('Q00000047',1,'邀请好友奖励券',3,1,1,0,DATE_ADD(NOW(), INTERVAL -79200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -2671200 SECOND)),
('Q00000048',2,'好友见面礼券',29,1,1,0,DATE_ADD(NOW(), INTERVAL -79200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -2671200 SECOND)),
('Q00000049',1,'邀请好友奖励券',3,1,1,0,DATE_ADD(NOW(), INTERVAL 1735200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -856800 SECOND)),
('Q00000050',2,'好友见面礼券',30,1,1,0,DATE_ADD(NOW(), INTERVAL 1735200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -856800 SECOND));

INSERT INTO `gd_invite_record` (`inviter_id`,`invitee_id`,`reward_status`,`remark`,`create_by`,`create_time`) VALUES
(4,6,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -838800 SECOND)),
(1,7,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -3261600 SECOND)),
(1,8,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -3114000 SECOND)),
(4,9,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -1778400 SECOND)),
(2,10,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -1303200 SECOND)),
(4,11,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -1623600 SECOND)),
(3,12,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -831600 SECOND)),
(5,13,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -1764000 SECOND)),
(4,14,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -352800 SECOND)),
(5,15,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -2451600 SECOND)),
(3,16,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -932400 SECOND)),
(2,17,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -1339200 SECOND)),
(4,18,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -3052800 SECOND)),
(3,19,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -2098800 SECOND)),
(2,20,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -54000 SECOND)),
(2,21,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -2307600 SECOND)),
(5,22,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -3441600 SECOND)),
(4,23,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -2203200 SECOND)),
(1,24,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -1044000 SECOND)),
(5,25,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(3,26,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -3369600 SECOND)),
(3,27,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -1969200 SECOND)),
(4,28,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -2646000 SECOND)),
(3,29,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -2671200 SECOND)),
(3,30,1,'邀请人获券 1 张，被邀请人获券 1 张','system',DATE_ADD(NOW(), INTERVAL -856800 SECOND));

INSERT INTO `gd_base_apply` (`member_id`,`base_name`,`contact`,`phone`,`city`,`address`,`longitude`,`latitude`,`table_count`,`business_hours`,`intro`,`status`,`audit_remark`,`audit_by`,`audit_time`,`create_by`,`create_time`) VALUES
(8,'淮安清江浦掼蛋茶社','周先生','13800000008','淮安市','清江浦区承德路 12 号',119.015,33.601,12,'10:00-22:00','茶社环境，适合朋友小聚竞技',0,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -18000 SECOND)),
(12,'建邺万达掼蛋空间','王女士','13800000012','南京市','建邺区江东中路 98 号万达广场 3F',118.735,32.035,15,'11:00-23:00','商场内新开竞技空间',0,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(15,'六合老街掼蛋馆','钱先生','13800000015','南京市','六合区雄州街道 5 号',118.841,32.342,8,'09:00-21:00','老街特色',2,'营业执照照片不清晰，请重新上传','超级管理员',DATE_ADD(NOW(), INTERVAL -172800 SECOND),'system',DATE_ADD(NOW(), INTERVAL -259200 SECOND));

INSERT INTO `gd_message` (`member_id`,`msg_type`,`title`,`content`,`biz_id`,`read_flag`,`wx_status`,`create_by`,`create_time`) VALUES
(1,1,'约局满员通知','【周末下午来一局】已满员！请准时到场。',1,0,3,'system',DATE_ADD(NOW(), INTERVAL -10800 SECOND)),
(1,4,'搭档组队邀请','江南牌王 邀请你作为搭档参加【苏州观前双人搭档赛】（队名：新街口双子星），请在赛事详情中确认',3,0,1,'system',DATE_ADD(NOW(), INTERVAL -18000 SECOND)),
(1,1,'牌友邀请你约局','邀请你参加【明晚牌友局】，还差 2 人',15,0,1,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND)),
(1,7,'收到牌友评价','有牌友评价了你在【昨晚复盘局】的表现，去个人主页看看吧',1,0,0,'system',DATE_ADD(NOW(), INTERVAL -54000 SECOND)),
(1,3,'欢迎加入掼蛋小程序','完善资料、开通会员卡，即可在合作基地免费畅玩。',NULL,1,0,'system',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(1,5,'获得优惠券','恭喜获得【邀请好友奖励券】，可到合作基地核销使用。',NULL,0,0,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND));

INSERT INTO `gd_base_table` (`id`,`base_id`,`table_name`,`table_type`,`capacity`,`price`,`status`,`sort`,`remark`,`create_by`,`create_time`) VALUES
(1,1,'A1 大厅',1,4,30,0,1,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(2,1,'A2 大厅',1,4,30,0,2,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(3,1,'A3 大厅',1,4,30,0,3,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(4,1,'A4 大厅',1,4,30,0,4,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(5,1,'V1 包间·兰',2,6,88,0,5,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(6,1,'V2 包间·竹',2,8,108,0,6,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(7,2,'A1 大厅',1,4,30,0,1,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(8,2,'A2 大厅',1,4,30,0,2,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(9,2,'A3 大厅',1,4,30,0,3,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(10,2,'A4 大厅',1,4,30,0,4,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(11,2,'V1 包间·兰',2,6,88,0,5,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(12,2,'V2 包间·竹',2,8,108,0,6,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(13,3,'A1 大厅',1,4,30,0,1,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(14,3,'A2 大厅',1,4,30,0,2,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(15,3,'A3 大厅',1,4,30,0,3,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(16,3,'A4 大厅',1,4,30,0,4,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(17,3,'V1 包间·兰',2,6,88,0,5,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(18,3,'V2 包间·竹',2,8,108,0,6,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(19,4,'A1 大厅',1,4,30,0,1,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(20,4,'A2 大厅',1,4,30,0,2,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(21,4,'A3 大厅',1,4,30,0,3,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(22,4,'A4 大厅',1,4,30,0,4,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(23,4,'V1 包间·兰',2,6,88,0,5,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(24,4,'V2 包间·竹',2,8,108,0,6,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(25,5,'A1 大厅',1,4,30,0,1,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(26,5,'A2 大厅',1,4,30,0,2,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(27,5,'A3 大厅',1,4,30,0,3,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(28,5,'A4 大厅',1,4,30,0,4,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(29,5,'V1 包间·兰',2,6,88,0,5,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(30,5,'V2 包间·竹',2,8,108,0,6,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(31,6,'A1 大厅',1,4,30,0,1,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(32,6,'A2 大厅',1,4,30,0,2,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(33,6,'A3 大厅',1,4,30,0,3,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(34,6,'A4 大厅',1,4,30,0,4,'自动洗牌桌','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(35,6,'V1 包间·兰',2,6,88,0,5,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(36,6,'V2 包间·竹',2,8,108,0,6,'独立包间，含茶水','admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND));

INSERT INTO `gd_table_booking` (`booking_no`,`base_id`,`table_id`,`member_id`,`match_id`,`book_date`,`slot`,`start_time`,`end_time`,`people`,`phone`,`status`,`checkin_time`,`checkin_by`,`verify_record_id`,`cancel_reason`,`remark`,`create_by`,`create_time`) VALUES
('B20261130000001',1,1,1,NULL,DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)),'18:00-22:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)), '18:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)), '22:00:00'),4,'13800000001',0,NULL,NULL,NULL,NULL,'朋友聚会','system',DATE_ADD(NOW(), INTERVAL 28800 SECOND)),
('B20261126000002',1,5,1,NULL,DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)),'14:00-18:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)), '14:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)), '18:00:00'),4,'13800000001',1,TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)), '14:00:08'),'张经理（南京新街口掼蛋竞技馆）',NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -331200 SECOND)),
('B20261130000003',1,2,3,NULL,DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)),'18:00-22:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)), '18:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)), '22:00:00'),4,'13800000003',0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL 28800 SECOND)),
('B20261130000004',1,3,5,NULL,DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)),'14:00-18:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)), '14:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 1 DAY)), '18:00:00'),4,'13800000005',0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL 14400 SECOND)),
('B20261201000005',2,7,7,NULL,DATE(DATE_ADD(NOW(), INTERVAL 2 DAY)),'10:00-14:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 2 DAY)), '10:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 2 DAY)), '14:00:00'),4,'13800000007',0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL 86400 SECOND)),
('B20261128000006',2,12,12,NULL,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),'18:00-22:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)), '18:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)), '22:00:00'),4,'13800000012',3,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -144000 SECOND)),
('B20261202000007',3,13,15,NULL,DATE(DATE_ADD(NOW(), INTERVAL 3 DAY)),'14:00-18:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 3 DAY)), '14:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL 3 DAY)), '18:00:00'),4,'13800000015',2,NULL,NULL,NULL,'用户取消',NULL,'system',DATE_ADD(NOW(), INTERVAL 187200 SECOND)),
('B20261127000008',1,4,20,NULL,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),'10:00-14:00',TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)), '10:00:00'),TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)), '14:00:00'),4,'13800000020',1,TIMESTAMP(DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)), '10:00:08'),'张经理（南京新街口掼蛋竞技馆）',NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -259200 SECOND));

INSERT INTO `gd_credit_log` (`member_id`,`match_id`,`credit_type`,`change_score`,`after_score`,`reason`,`reporter_id`,`status`,`appeal_reason`,`appeal_time`,`handle_by`,`handle_time`,`handle_remark`,`create_by`,`create_time`) VALUES
(23,NULL,1,-10,90,'约局【周日早场】未到场（发起人标记）',4,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -777600 SECOND)),
(23,NULL,1,-10,80,'约局【晚场掼蛋，不见不散】未到场（发起人标记）',6,1,'当天临时加班，已提前在群里告知发起人',DATE_ADD(NOW(), INTERVAL -172800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -259200 SECOND)),
(23,NULL,2,-5,75,'开局前 2 小时内退出约局【老友记牌局】',23,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(24,NULL,1,-10,90,'约局【高手局，黄金以上】未到场（发起人标记）',2,3,'忘记了',DATE_ADD(NOW(), INTERVAL -1036800 SECOND),'客服专员',DATE_ADD(NOW(), INTERVAL -950400 SECOND),'发起人与其他参与者均确认未到场，驳回','system',DATE_ADD(NOW(), INTERVAL -1123200 SECOND)),
(24,NULL,1,-10,80,'约局【积分冲段局】未到场（发起人标记）',11,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -691200 SECOND)),
(24,NULL,1,-10,70,'约局【下班后约两把】未到场（发起人标记）',3,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -432000 SECOND)),
(24,NULL,2,-5,65,'开局前 2 小时内退出约局【午休快乐局】',24,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -259200 SECOND)),
(24,NULL,1,-10,55,'约局【周末下午来一局】未到场（发起人标记）',1,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(9,NULL,1,-10,90,'约局【新手友好局，欢迎小白】未到场（发起人标记）',14,2,'到了但发起人未看到，有基地核销记录为证',DATE_ADD(NOW(), INTERVAL -518400 SECOND),'客服专员',DATE_ADD(NOW(), INTERVAL -432000 SECOND),'核实基地核销记录属实，予以退回','system',DATE_ADD(NOW(), INTERVAL -604800 SECOND)),
(9,NULL,4,10,100,'申诉通过，退回扣分',NULL,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -432000 SECOND)),
(9,NULL,1,-10,90,'约局【双人搭档练习】未到场（发起人标记）',10,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND)),
(1,NULL,3,1,100,'按时完成约局【周末下午来一局】',NULL,0,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -345600 SECOND));

INSERT INTO `gd_event_table` (`event_id`,`round_no`,`table_no`,`side_a`,`side_b`,`score_a`,`score_b`,`point_a`,`point_b`,`deals`,`status`,`submit_member_id`,`submit_side`,`submit_time`,`confirm_member_id`,`confirm_time`,`remark`,`create_by`,`create_time`) VALUES
(5,1,1,'23','24',17,7,2,0,'[{"w":"A","t":1},{"w":"B","t":3},{"w":"A","t":2},{"w":"A","t":3}]',2,5,'A',DATE_ADD(NOW(), INTERVAL -3600 SECOND),18,DATE_ADD(NOW(), INTERVAL -3420 SECOND),NULL,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND)),
(5,1,2,'25','26',7,17,0,2,'[{"w":"B","t":1},{"w":"B","t":2},{"w":"A","t":3},{"w":"B","t":3}]',2,30,'A',DATE_ADD(NOW(), INTERVAL -3600 SECOND),17,DATE_ADD(NOW(), INTERVAL -3420 SECOND),NULL,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND)),
(5,1,3,'27','29',14,10,2,0,'[{"w":"A","t":2},{"w":"A","t":2},{"w":"B","t":1},{"w":"A","t":3}]',1,27,'A',DATE_ADD(NOW(), INTERVAL -600 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND)),
(5,1,4,'30','28',NULL,NULL,NULL,NULL,NULL,0,NULL,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND));

INSERT INTO `gd_article` (`id`,`title`,`category`,`course_id`,`author`,`summary`,`content`,`recommend`,`sort`,`view_count`,`cover`,`status`,`create_by`,`create_time`) VALUES
(1,'三分钟看懂掼蛋：牌具、座位与胜负',1,1,'王教练','掼蛋用两副牌四人对抗，对家为搭档。弄清座位、级牌和升级方式，就能上桌了。','## 牌具与座位
- 使用两副完整扑克牌，共 108 张（含 4 张王）。
- 四人参与，相对而坐的两人为一队，搭档配合是掼蛋的灵魂。
- 每人 27 张牌，首局从 2 打起，打几就以几为“级牌”。

## 级牌与逢人配
- 当前打几级，该点数的牌就是级牌，大小仅次于大小王。
- 红桃级牌称为“逢人配”，可以替代除大小王以外的任意牌，组成顺子、炸弹等牌型。

## 一局的胜负
- 先出完牌的为头游，依次为二游、三游、末游。
- 头游与二游同队（双上）：本队升 3 级；头游与三游同队：升 2 级；头游与末游同队：升 1 级。
- 率先打过 A 的队伍获胜。打 A 时需要本队拿到头游且搭档不是末游，才算过 A。

## 小提示
新手先把“谁是搭档、现在打几、红桃级牌能当什么”这三件事记牢，再去琢磨牌型。',1,1,320,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -2419200 SECOND)),
(2,'掼蛋全部牌型与大小一图看懂',1,1,'王教练','单张、对子、三带二、顺子、钢板、木板和炸弹，掌握牌型大小是出牌的基础。','## 常规牌型
- 单张、对子、三张（三同张）。
- 三带二：三张相同点数带一对。
- 顺子：5 张连续单牌，例如 3-4-5-6-7，最大到 10-J-Q-K-A。
- 三连对（木板）：3 个连续对子，例如 445566。
- 二连三（钢板）：2 个连续的三张，例如 777888。

## 炸弹
- 4 张及以上相同点数即为炸弹，张数越多越大。
- 同花顺：5 张同花色连续牌，比 5 张炸大、比 6 张炸小。
- 四大天王（两大王两小王）为最大牌型，任何牌都管不住。

## 大小顺序
大小王 > 级牌 > A > K > … > 2（级牌位置随打的级数变化）。
炸弹顺序：4 炸 < 5 炸 < 同花顺 < 6 炸 < 7 炸 < 8 炸 < 四大天王。

## 跟牌规则
除炸弹外，只能用同牌型、同张数且更大的牌管上；炸弹可以管任何非炸弹牌型。',1,2,268,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -2246400 SECOND)),
(3,'进贡与还贡：新手最容易搞错的环节',1,1,'王教练','上一局的末游要向头游进贡，双下要两人进贡。手握两张大王可以抗贡。','## 什么时候进贡
- 从第二局开始，上一局的末游要把手中最大的一张牌（红桃级牌除外）进贡给头游。
- 如果上一局是“双下”（一队包揽三游和末游），两人都要进贡，大的给头游，小的给二游。

## 还贡
- 收到贡牌的一方，要还一张不大于 10 的牌给进贡者。
- 还贡后由进贡者先出牌；双下时由进贡大牌的一方先出。

## 抗贡
- 需要进贡的一方如果持有两张大王（双下时两人合计两张也算），可以抗贡，不用进贡。
- 抗贡后由上一局头游先出牌。

## 常见误区
- 红桃级牌不算“最大牌”，不用拿去进贡。
- 还贡的牌不能大于 10，挑一张对自己没用的小牌即可。',1,3,196,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -2073600 SECOND)),
(4,'记牌的三个层次：从记王到记炸弹',2,2,'李老师','记牌不必记全部 108 张，先记大小王和级牌，再记各点数剩余张数，逐步提高。','## 第一层：记关键牌
大小王和级牌一共 12 张（4 张王 + 8 张级牌），先把它们的去向记住，就能判断场上还有没有更大的单张和对子。

## 第二层：记炸弹可能
关注每个点数已经出了几张。一个点数出到 5 张以上，场上就不可能再有该点数的 4 炸了，可以放心出这一档的牌。

## 第三层：记对手的牌型偏好
- 对手长时间不接顺子，说明可能缺连牌。
- 对手主动拆对出单，往往是在保炸弹。

## 练习方法
每局结束后，回想对手最后剩下的牌和自己的判断是否一致。坚持复盘一周，记牌速度会明显提高。',1,4,412,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -1900800 SECOND)),
(5,'搭档配合：读懂对家的出牌信号',2,2,'李老师','掼蛋是团队游戏。顶牌、让牌、送牌都是信号，读懂搭档比打好自己的牌更重要。','## 顶牌
上家出小牌、下家（对手）跟牌时，用较大的牌顶住，避免对手顺利走牌，也给搭档留出空间。

## 让牌
搭档出牌后，如果自己的牌接上去收益不大，就选择不出，让搭档继续控制出牌权。

## 送牌
搭档手里牌少、需要特定牌型时，主动出该牌型的小牌，帮搭档走完。例如搭档剩一对，就送一个小对子。

## 常见信号
- 首出单张小牌：通常表示单张多、希望搭档接手。
- 搭档出炸弹：往往是要抢出牌权，下一手很可能需要你配合。

## 一句话
宁可自己当三游，也要保搭档拿头游，这才是双上的思路。',1,5,357,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(6,'残局处理：剩 10 张牌时怎么算',2,2,'李老师','残局阶段要先算清手数，留好炸弹和大牌，决定是自己冲头游还是保搭档。','## 先数手数
把剩余的牌拆成最少的出牌次数（手数）。手数越少越容易走完，比如 33 + 456789 + 炸弹，只需要三手。

## 炸弹留到最后
残局里炸弹的价值最高。除非能直接锁定头游或阻止对手走完，否则不要轻易使用。

## 判断谁来冲
- 自己手数比搭档少，就主动出牌冲头游。
- 搭档明显更快，就留大牌帮忙压制对手，给搭档送牌。

## 防守对手
对手剩一张牌时，尽量不要出单张；剩一对时尽量不出对子，用其他牌型抢出牌权。',0,6,145,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -1555200 SECOND)),
(7,'掼蛋竞赛中的瑞士移位与积分计算',3,NULL,'赛事组','正式比赛常用瑞士移位制按积分编排对阵，本文介绍场分、级差分与排名规则。','## 瑞士移位制
- 第一轮随机或按种子编排，之后每轮按当前积分相近的选手（队伍）对阵。
- 同一对手原则上不重复相遇，保证比赛公平。

## 积分怎么算
- 每局按升级结果记分，一轮比赛由若干局组成。
- 一轮结束后，赢方获得场分（例如胜 2 分、平 1 分、负 0 分），级差作为小分。

## 排名
按场分排序，场分相同时依次比较级差分、对手分，再相同则比较直接对阵结果。

## 在本平台查看
赛事详情页可以查看每轮对阵桌号和实时排名，裁判确认比分后积分自动更新。',0,7,233,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -1382400 SECOND)),
(8,'裁判员入门：执裁流程与常见判罚',4,3,'省掼蛋协会','裁判负责核对牌数、监督进贡还贡并处理违规。了解执裁流程是报考裁判认证的第一步。','## 执裁流程
- 赛前：检查牌具完整（108 张），核对参赛选手和座位。
- 发牌后：确认每人 27 张牌，处理发错牌的情况。
- 对局中：监督进贡、还贡和出牌顺序，记录每局升级结果。
- 赛后：与选手确认比分并签字，及时录入系统。

## 常见判罚
- 出错牌型、错过出牌顺序：按规程警告或收回。
- 对家之间以言语、手势传递信息：属于违规，视情节警告或判负。
- 超时出牌：按比赛规程提醒，累计可判罚。

## 心态
裁判要做到公平、冷静、耐心，所有判罚都依据竞赛规则，并向选手说明理由。

## 认证课程
完成学习并通过考核，可获得掼蛋裁判员资格证书，参与平台赛事执裁。',1,8,128,NULL,0,'admin',DATE_ADD(NOW(), INTERVAL -1209600 SECOND));

INSERT INTO `gd_coupon_template` (`id`,`name`,`coupon_type`,`free_times`,`valid_days`,`issue_scene`,`total_count`,`issued_count`,`base_id`,`bean_price`,`description`,`status`,`create_by`,`create_time`) VALUES
(5,'掼豆兑换畅玩券',1,1,30,5,-1,2,NULL,100,'使用 100 掼豆兑换，全部合作基地通用 1 次免费畅玩',0,'admin',NOW()),
(6,'双十二限时畅玩券',1,1,15,6,500,6,NULL,0,'双十二限时活动领取，全部合作基地通用 1 次免费畅玩',0,'admin',NOW());

INSERT INTO `gd_activity` (`id`,`name`,`activity_type`,`card_type_id`,`group_size`,`group_price`,`group_hours`,`coupon_template_id`,`per_limit`,`start_time`,`end_time`,`joined_count`,`description`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,'三人拼团·211元畅玩卡',1,2,3,168.0,24,NULL,1,DATE_ADD(NOW(), INTERVAL -432000 SECOND),DATE_ADD(NOW(), INTERVAL 1728000 SECOND),3,'3 人成团即享 168 元开通 211元畅玩卡（6 次 / 90 天）。24 小时内未成团自动全额退款。会员卡仅限场地使用，不可提现、转赠。',1,0,'admin',DATE_ADD(NOW(), INTERVAL -518400 SECOND)),
(2,'双人拼团·985元尊享卡',1,1,2,888.0,48,NULL,1,DATE_ADD(NOW(), INTERVAL -259200 SECOND),DATE_ADD(NOW(), INTERVAL 2160000 SECOND),0,'2 人成团即享 888 元开通 985元尊享卡（30 次 / 365 天）。48 小时内未成团自动全额退款。',2,0,'admin',DATE_ADD(NOW(), INTERVAL -345600 SECOND)),
(3,'双十二限时领券',2,NULL,NULL,NULL,NULL,6,1,DATE_ADD(NOW(), INTERVAL -86400 SECOND),DATE_ADD(NOW(), INTERVAL 1123200 SECOND),6,'活动期间每人限领 1 张免费畅玩券，数量有限，领完即止。',3,0,'admin',DATE_ADD(NOW(), INTERVAL -172800 SECOND)),
(4,'新街口开业体验周',2,NULL,NULL,NULL,NULL,4,1,DATE_ADD(NOW(), INTERVAL -2592000 SECOND),DATE_ADD(NOW(), INTERVAL -1382400 SECOND),0,'开业体验周限时领券活动，已结束。',4,0,'admin',DATE_ADD(NOW(), INTERVAL -2678400 SECOND));

INSERT INTO `gd_group_team` (`id`,`team_no`,`activity_id`,`leader_id`,`group_size`,`joined_count`,`status`,`expire_time`,`success_time`,`create_by`,`create_time`) VALUES
(1,'T20261129040001',1,5,3,2,0,DATE_ADD(NOW(), INTERVAL 64800 SECOND),NULL,'system',DATE_ADD(NOW(), INTERVAL -21600 SECOND)),
(2,'T20261127050002',1,7,3,3,1,DATE_ADD(NOW(), INTERVAL -104400 SECOND),DATE_ADD(NOW(), INTERVAL -158400 SECOND),'system',DATE_ADD(NOW(), INTERVAL -190800 SECOND)),
(3,'T20261124100003',2,10,2,1,2,DATE_ADD(NOW(), INTERVAL -259200 SECOND),NULL,'system',DATE_ADD(NOW(), INTERVAL -432000 SECOND));

INSERT INTO `gd_card_order` (`id`,`order_no`,`member_id`,`card_type_id`,`card_name`,`base_id`,`amount`,`pay_status`,`pay_channel`,`pay_time`,`transaction_no`,`remark`,`activity_id`,`team_id`,`create_by`,`create_time`) VALUES
(101,'GD202611290400000101',5,2,'211元畅玩卡',1,168.0,1,1,DATE_ADD(NOW(), INTERVAL -21600 SECOND),'MOCK0000000101','拼团【三人拼团·211元畅玩卡】团号 T20261129040001',1,1,'system',DATE_ADD(NOW(), INTERVAL -21600 SECOND)),
(102,'GD202611290600000102',6,2,'211元畅玩卡',1,168.0,1,1,DATE_ADD(NOW(), INTERVAL -14400 SECOND),'MOCK0000000102','拼团【三人拼团·211元畅玩卡】团号 T20261129040001',1,1,'system',DATE_ADD(NOW(), INTERVAL -14400 SECOND)),
(103,'GD202611270500000103',7,2,'211元畅玩卡',1,168.0,1,1,DATE_ADD(NOW(), INTERVAL -190800 SECOND),'MOCK0000000103','拼团【三人拼团·211元畅玩卡】团号 T20261127050002',1,2,'system',DATE_ADD(NOW(), INTERVAL -190800 SECOND)),
(104,'GD202611270800000104',8,2,'211元畅玩卡',1,168.0,1,1,DATE_ADD(NOW(), INTERVAL -180000 SECOND),'MOCK0000000104','拼团【三人拼团·211元畅玩卡】团号 T20261127050002',1,2,'system',DATE_ADD(NOW(), INTERVAL -180000 SECOND)),
(105,'GD202611271400000105',9,2,'211元畅玩卡',1,168.0,1,1,DATE_ADD(NOW(), INTERVAL -158400 SECOND),'MOCK0000000105','拼团【三人拼团·211元畅玩卡】团号 T20261127050002',1,2,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(106,'GD202611241000000106',10,1,'985元尊享卡',1,888.0,3,1,DATE_ADD(NOW(), INTERVAL -432000 SECOND),'MOCK0000000106','拼团【双人拼团·985元尊享卡】团号 T20261124100003；未成团已全额退款',2,3,'system',DATE_ADD(NOW(), INTERVAL -432000 SECOND));

INSERT INTO `gd_member_card` (`id`,`card_no`,`member_id`,`card_type_id`,`card_name`,`base_id`,`total_times`,`remain_times`,`expire_time`,`status`,`order_id`,`create_by`,`create_time`) VALUES
(101,'C2026112700101',7,2,'211元畅玩卡',1,6,6,DATE_ADD(NOW(), INTERVAL 7617600 SECOND),0,103,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(102,'C2026112700102',8,2,'211元畅玩卡',1,6,6,DATE_ADD(NOW(), INTERVAL 7617600 SECOND),0,104,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(103,'C2026112700103',9,2,'211元畅玩卡',1,6,6,DATE_ADD(NOW(), INTERVAL 7617600 SECOND),0,105,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND));

UPDATE `gd_member_card` SET `remain_times` = 2, `expire_time` = DATE_ADD(NOW(), INTERVAL 5 DAY), `remind_low` = 1, `remind_expire` = 1 WHERE `id` = 100;
INSERT INTO `gd_verify_record` (`member_id`,`member_card_id`,`coupon_id`,`base_id`,`verify_type`,`verify_way`,`times`,`operator_name`,`remark`,`create_by`,`create_time`) VALUES
(1,100,NULL,2,1,1,1,'李店长（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -1044000 SECOND)),
(1,100,NULL,2,1,1,1,'李店长（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -525600 SECOND)),
(1,100,NULL,2,1,1,1,'李店长（南京河西奥体掼蛋基地）','扫码核销','system',DATE_ADD(NOW(), INTERVAL -180000 SECOND));

INSERT INTO `gd_member_coupon` (`coupon_code`,`template_id`,`coupon_name`,`member_id`,`free_times`,`source`,`status`,`expire_time`,`use_time`,`use_base_id`,`base_id`,`create_by`,`create_time`) VALUES
('QB0000001',5,'掼豆兑换畅玩券',1,1,4,0,DATE_ADD(NOW(), INTERVAL 1900800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -691200 SECOND)),
('QB0000002',5,'掼豆兑换畅玩券',3,1,4,1,DATE_ADD(NOW(), INTERVAL 1555200 SECOND),DATE_ADD(NOW(), INTERVAL -864000 SECOND),1,NULL,'system',DATE_ADD(NOW(), INTERVAL -1036800 SECOND)),
('QA0000001',6,'双十二限时畅玩券',11,1,5,0,DATE_ADD(NOW(), INTERVAL 1213200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -82800 SECOND)),
('QA0000002',6,'双十二限时畅玩券',12,1,5,0,DATE_ADD(NOW(), INTERVAL 1216800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -79200 SECOND)),
('QA0000003',6,'双十二限时畅玩券',13,1,5,0,DATE_ADD(NOW(), INTERVAL 1220400 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -75600 SECOND)),
('QA0000004',6,'双十二限时畅玩券',14,1,5,0,DATE_ADD(NOW(), INTERVAL 1224000 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -72000 SECOND)),
('QA0000005',6,'双十二限时畅玩券',15,1,5,0,DATE_ADD(NOW(), INTERVAL 1227600 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -68400 SECOND)),
('QA0000006',6,'双十二限时畅玩券',16,1,5,0,DATE_ADD(NOW(), INTERVAL 1231200 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -64800 SECOND));

INSERT INTO `gd_sign_in` (`member_id`,`sign_date`,`streak`,`beans`,`create_by`,`create_time`) VALUES
(1,DATE(DATE_ADD(NOW(), INTERVAL -4 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -352800 SECOND)),
(1,DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)),2,5,'system',DATE_ADD(NOW(), INTERVAL -266400 SECOND)),
(1,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),3,5,'system',DATE_ADD(NOW(), INTERVAL -180000 SECOND)),
(1,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),4,5,'system',DATE_ADD(NOW(), INTERVAL -93600 SECOND)),
(2,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(3,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(4,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(5,DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(5,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),2,5,'system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(5,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),3,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(6,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(6,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),2,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(7,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(8,DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(8,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),2,5,'system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(8,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),3,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(9,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(10,DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(10,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),2,5,'system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(10,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),3,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(11,DATE(DATE_ADD(NOW(), INTERVAL -3 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(11,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),2,5,'system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(11,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),3,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(12,DATE(DATE_ADD(NOW(), INTERVAL -2 DAY)),1,5,'system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(12,DATE(DATE_ADD(NOW(), INTERVAL -1 DAY)),2,5,'system',DATE_ADD(NOW(), INTERVAL -97200 SECOND));

INSERT INTO `gd_bean_log` (`member_id`,`change_beans`,`after_beans`,`source_type`,`task_code`,`biz_id`,`remark`,`create_by`,`create_time`) VALUES
(1,10,10,2,'EVENT',5,'任务：报名赛事（太湖杯团体邀请赛）','system',DATE_ADD(NOW(), INTERVAL -1296000 SECOND)),
(3,100,100,4,NULL,NULL,'新手掼豆礼包（运营活动发放）','system',DATE_ADD(NOW(), INTERVAL -1036800 SECOND)),
(3,-100,0,3,NULL,5,'兑换【掼豆兑换畅玩券】','system',DATE_ADD(NOW(), INTERVAL -1033200 SECOND)),
(1,100,110,4,NULL,NULL,'新手掼豆礼包（运营活动发放）','system',DATE_ADD(NOW(), INTERVAL -864000 SECOND)),
(1,-100,10,3,NULL,5,'兑换【掼豆兑换畅玩券】','system',DATE_ADD(NOW(), INTERVAL -691200 SECOND)),
(1,5,15,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -352800 SECOND)),
(5,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(8,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(10,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(11,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -270000 SECOND)),
(1,5,20,1,'SIGN',NULL,'每日签到（连续 2 天）','system',DATE_ADD(NOW(), INTERVAL -266400 SECOND)),
(1,10,30,2,'MATCH',14,'任务：完成约局（周三夜场）','system',DATE_ADD(NOW(), INTERVAL -241200 SECOND)),
(1,3,33,2,'REVIEW',4,'任务：评价牌友','system',DATE_ADD(NOW(), INTERVAL -237600 SECOND)),
(5,5,10,1,'SIGN',NULL,'每日签到（连续 2 天）','system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(6,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(8,5,10,1,'SIGN',NULL,'每日签到（连续 2 天）','system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(10,5,10,1,'SIGN',NULL,'每日签到（连续 2 天）','system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(11,5,10,1,'SIGN',NULL,'每日签到（连续 2 天）','system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(12,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -183600 SECOND)),
(1,5,38,1,'SIGN',NULL,'每日签到（连续 3 天）','system',DATE_ADD(NOW(), INTERVAL -180000 SECOND)),
(1,2,40,2,'READ',1,'任务：学堂阅读（三分钟看懂掼蛋：牌具、座位与胜负）','system',DATE_ADD(NOW(), INTERVAL -172800 SECOND)),
(1,2,42,2,'READ',2,'任务：学堂阅读（掼蛋全部牌型与大小一图看懂）','system',DATE_ADD(NOW(), INTERVAL -169200 SECOND)),
(2,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(3,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(4,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(5,5,15,1,'SIGN',NULL,'每日签到（连续 3 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(6,5,10,1,'SIGN',NULL,'每日签到（连续 2 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(7,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(8,5,15,1,'SIGN',NULL,'每日签到（连续 3 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(9,5,5,1,'SIGN',NULL,'每日签到（连续 1 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(10,5,15,1,'SIGN',NULL,'每日签到（连续 3 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(11,5,15,1,'SIGN',NULL,'每日签到（连续 3 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(12,5,10,1,'SIGN',NULL,'每日签到（连续 2 天）','system',DATE_ADD(NOW(), INTERVAL -97200 SECOND)),
(1,5,47,1,'SIGN',NULL,'每日签到（连续 4 天）','system',DATE_ADD(NOW(), INTERVAL -93600 SECOND)),
(1,2,49,2,'READ',4,'任务：学堂阅读（记牌的三个层次：从记王到记炸弹）','system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(1,10,59,2,'MATCH',13,'任务：完成约局（昨晚复盘局）','system',DATE_ADD(NOW(), INTERVAL -57600 SECOND));

UPDATE `gd_member` SET `beans` = 59 WHERE `id` = 1;
UPDATE `gd_member` SET `beans` = 5 WHERE `id` = 2;
UPDATE `gd_member` SET `beans` = 5 WHERE `id` = 3;
UPDATE `gd_member` SET `beans` = 5 WHERE `id` = 4;
UPDATE `gd_member` SET `beans` = 15 WHERE `id` = 5;
UPDATE `gd_member` SET `beans` = 10 WHERE `id` = 6;
UPDATE `gd_member` SET `beans` = 5 WHERE `id` = 7;
UPDATE `gd_member` SET `beans` = 15 WHERE `id` = 8;
UPDATE `gd_member` SET `beans` = 5 WHERE `id` = 9;
UPDATE `gd_member` SET `beans` = 15 WHERE `id` = 10;
UPDATE `gd_member` SET `beans` = 15 WHERE `id` = 11;
UPDATE `gd_member` SET `beans` = 10 WHERE `id` = 12;
INSERT INTO `gd_message` (`member_id`,`msg_type`,`title`,`content`,`biz_id`,`read_flag`,`wx_status`,`create_by`,`create_time`) VALUES
(1,3,'会员卡次数即将用完','【211元畅玩卡】仅剩 2 次，续费后可继续在本基地免费畅玩。',100,0,3,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND)),
(1,3,'会员卡即将到期','【211元畅玩卡】5 天后到期，剩余 2 次，请尽快使用或续费。',100,0,3,'system',DATE_ADD(NOW(), INTERVAL -7200 SECOND)),
(1,8,'双十二限时领券开始啦','每人限领 1 张免费畅玩券，数量有限，先到先得。',3,0,0,'system',DATE_ADD(NOW(), INTERVAL -72000 SECOND)),
(5,8,'拼团支付成功','【三人拼团·211元畅玩卡】还差 1 人成团，快邀请牌友参团吧',1,0,0,'system',DATE_ADD(NOW(), INTERVAL -21600 SECOND)),
(7,8,'拼团成功','【三人拼团·211元畅玩卡】已成团，会员卡已发放到“会员中心”',2,1,0,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(8,8,'拼团成功','【三人拼团·211元畅玩卡】已成团，会员卡已发放到“会员中心”',2,1,0,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(9,8,'拼团成功','【三人拼团·211元畅玩卡】已成团，会员卡已发放到“会员中心”',2,1,0,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(10,8,'拼团未成功','【双人拼团·985元尊享卡】到期未成团，已支付的 ¥888.00 已原路退回',3,1,0,'system',DATE_ADD(NOW(), INTERVAL -259200 SECOND));

UPDATE `gd_base` SET `fee_mode` = 1 WHERE `id` IN (1,3,4,5,6);
UPDATE `gd_base` SET `fee_mode` = 2, `game_price` = 15.00 WHERE `id` = 2;
INSERT INTO `gd_recharge_plan` (`id`,`name`,`pay_amount`,`gift_amount`,`description`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,'充 100 元',100.0,0.0,'小额充值，随用随充',1,0,'admin',DATE_ADD(NOW(), INTERVAL -5184000 SECOND)),
(2,'充 200 送 20',200.0,20.0,'到账 220 元',2,0,'admin',DATE_ADD(NOW(), INTERVAL -5184000 SECOND)),
(3,'充 500 送 60',500.0,60.0,'到账 560 元，最受欢迎',3,0,'admin',DATE_ADD(NOW(), INTERVAL -5184000 SECOND)),
(4,'充 1000 送 150',1000.0,150.0,'到账 1150 元',4,0,'admin',DATE_ADD(NOW(), INTERVAL -5184000 SECOND));

INSERT INTO `gd_recharge_order` (`id`,`order_no`,`member_id`,`plan_id`,`plan_name`,`pay_amount`,`gift_amount`,`pay_status`,`pay_channel`,`pay_time`,`transaction_no`,`refund_amount`,`refund_time`,`refund_reason`,`create_by`,`create_time`) VALUES
(1,'R202611191000000001',1,4,'充 1000 送 150',1000.0,150.0,1,1,DATE_ADD(NOW(), INTERVAL -864000 SECOND),'MOCKR000000001',NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -864000 SECOND)),
(2,'R202611231000000002',3,2,'充 200 送 20',200.0,20.0,1,1,DATE_ADD(NOW(), INTERVAL -518400 SECOND),'MOCKR000000002',NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -518400 SECOND)),
(3,'R202611091000000003',5,3,'充 500 送 60',500.0,60.0,3,1,DATE_ADD(NOW(), INTERVAL -1728000 SECOND),'MOCKR000000003',500.0,DATE_ADD(NOW(), INTERVAL -1555200 SECOND),'误充，未消费申请退款','system',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(4,'R202611271000000004',7,1,'充 100 元',100.0,0.0,2,NULL,NULL,NULL,NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND)),
(5,'R202611251000000005',9,3,'充 500 送 60',500.0,60.0,1,1,DATE_ADD(NOW(), INTERVAL -345600 SECOND),'MOCKR000000005',NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -345600 SECOND));

UPDATE `gd_table_booking` SET `fee_mode`=1, `fee_qty`=3.0, `fee_amount`=264.00, `fee_status`=2, `fee_channel`=4, `fee_time`=DATE_ADD(`end_time`, INTERVAL -1 HOUR) WHERE `booking_no` LIKE 'B%000002';
UPDATE `gd_table_booking` SET `fee_mode`=1, `fee_qty`=4.0, `fee_amount`=120.00, `fee_status`=3, `fee_channel`=3, `fee_time`=`end_time` WHERE `booking_no` LIKE 'B%000008';
INSERT INTO `gd_merchant` (`id`,`name`,`category`,`logo`,`contact`,`phone`,`city`,`address`,`base_id`,`owner_id`,`commission_rate`,`settle_account`,`intro`,`license_img`,`status`,`audit_remark`,`audit_time`,`create_by`,`create_time`) VALUES
(1,'茶語·新街口店',1,NULL,'秦淮小李','13800000003','南京市','秦淮区中山南路 88 号 1 楼',1,3,10.0,'招商银行 ****6621（李*）','紧邻新街口掼蛋竞技馆，提供茶饮与夜宵，可送到牌桌。',NULL,1,'资料齐全，同意入驻',DATE_ADD(NOW(), INTERVAL -3888000 SECOND),'system',DATE_ADD(NOW(), INTERVAL -3974400 SECOND)),
(2,'掼蛋牌具旗舰店',2,NULL,'建邺老王','13800000012','南京市','建邺区江东中路 98 号',2,12,8.0,'工商银行 ****1088（王*）','专业掼蛋扑克、牌桌布、计分板，基地自提。',NULL,1,'同意入驻',DATE_ADD(NOW(), INTERVAL -3456000 SECOND),'system',DATE_ADD(NOW(), INTERVAL -3542400 SECOND)),
(3,'王教练私教工作室',3,NULL,'太湖渔夫','13800000006','无锡市','滨湖区梁溪路 51 号',4,6,15.0,'建设银行 ****3307（王*）','一对一掼蛋陪练与复盘，适合想冲段的牌友。',NULL,0,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND));

INSERT INTO `gd_merchant_goods` (`id`,`merchant_id`,`name`,`cover`,`price`,`origin_price`,`stock`,`sold_count`,`valid_days`,`description`,`audit_status`,`audit_remark`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,1,'牌桌茶饮双人套餐',NULL,38.0,48.0,200,6,30,'两杯招牌茶饮 + 一份果盘，到店出示核销码，送到牌桌。',1,NULL,1,0,'13800000003',DATE_ADD(NOW(), INTERVAL -3801600 SECOND)),
(2,1,'掼蛋夜宵拼盘（4 人份）',NULL,68.0,88.0,100,2,30,'卤味、炸串、水果四人份，22:00 前下单可送到牌桌。',1,NULL,2,0,'13800000003',DATE_ADD(NOW(), INTERVAL -3801600 SECOND)),
(3,2,'专业掼蛋扑克 2 副装',NULL,25.0,30.0,500,3,60,'比赛同款加厚扑克，两副一组，基地前台自提。',1,NULL,1,0,'13800000012',DATE_ADD(NOW(), INTERVAL -3369600 SECOND)),
(4,2,'静音牌桌布 + 计分板',NULL,99.0,129.0,50,0,60,'静音绒面牌桌布一张，附手动计分板。',0,NULL,2,0,'13800000012',DATE_ADD(NOW(), INTERVAL -7200 SECOND));

INSERT INTO `gd_goods_order` (`id`,`order_no`,`member_id`,`merchant_id`,`goods_id`,`goods_name`,`quantity`,`amount`,`pay_status`,`pay_channel`,`pay_time`,`transaction_no`,`verify_code`,`verify_status`,`verify_time`,`verify_by`,`expire_time`,`commission_amount`,`settle_id`,`refund_reason`,`create_by`,`create_time`) VALUES
(1,'G202610221000000001',2,1,1,'牌桌茶饮双人套餐',1,38.0,1,1,DATE_ADD(NOW(), INTERVAL -3283200 SECOND),'MOCKG000000001','73810977',1,DATE_ADD(NOW(), INTERVAL -3272400 SECOND),'茶語前台',DATE_ADD(NOW(), INTERVAL -691200 SECOND),3.8,1,NULL,'system',DATE_ADD(NOW(), INTERVAL -3283200 SECOND)),
(2,'G202610231000000002',5,1,2,'掼蛋夜宵拼盘（4 人份）',1,68.0,1,1,DATE_ADD(NOW(), INTERVAL -3196800 SECOND),'MOCKG000000002','73811954',1,DATE_ADD(NOW(), INTERVAL -3189600 SECOND),'茶語前台',DATE_ADD(NOW(), INTERVAL -604800 SECOND),6.8,1,NULL,'system',DATE_ADD(NOW(), INTERVAL -3196800 SECOND)),
(3,'G202610241000000003',8,1,1,'牌桌茶饮双人套餐',2,76.0,1,1,DATE_ADD(NOW(), INTERVAL -3110400 SECOND),'MOCKG000000003','73812931',1,DATE_ADD(NOW(), INTERVAL -3096000 SECOND),'茶語前台',DATE_ADD(NOW(), INTERVAL -518400 SECOND),7.6,1,NULL,'system',DATE_ADD(NOW(), INTERVAL -3110400 SECOND)),
(4,'G202610251000000004',10,2,3,'专业掼蛋扑克 2 副装',1,25.0,1,1,DATE_ADD(NOW(), INTERVAL -3024000 SECOND),'MOCKG000000004','73813908',1,DATE_ADD(NOW(), INTERVAL -2937600 SECOND),'牌具店前台',DATE_ADD(NOW(), INTERVAL 2160000 SECOND),2.0,2,NULL,'system',DATE_ADD(NOW(), INTERVAL -3024000 SECOND)),
(5,'G202611241000000005',1,1,1,'牌桌茶饮双人套餐',1,38.0,1,4,DATE_ADD(NOW(), INTERVAL -432000 SECOND),'BAL0000000005','73814885',1,DATE_ADD(NOW(), INTERVAL -424800 SECOND),'茶語前台',DATE_ADD(NOW(), INTERVAL 2160000 SECOND),3.8,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -432000 SECOND)),
(6,'G202611281000000006',1,1,2,'掼蛋夜宵拼盘（4 人份）',1,68.0,1,4,DATE_ADD(NOW(), INTERVAL -86400 SECOND),'BAL0000000006','73815862',0,NULL,NULL,DATE_ADD(NOW(), INTERVAL 2505600 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(7,'G202611251000000007',3,2,3,'专业掼蛋扑克 2 副装',2,50.0,1,4,DATE_ADD(NOW(), INTERVAL -345600 SECOND),'BAL0000000007','73816839',1,DATE_ADD(NOW(), INTERVAL -259200 SECOND),'牌具店前台',DATE_ADD(NOW(), INTERVAL 4838400 SECOND),4.0,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -345600 SECOND)),
(8,'G202611271000000008',11,1,1,'牌桌茶饮双人套餐',1,38.0,3,1,DATE_ADD(NOW(), INTERVAL -172800 SECOND),'MOCKG000000008','73817816',2,NULL,NULL,DATE_ADD(NOW(), INTERVAL 2419200 SECOND),NULL,NULL,'临时有事不去了','system',DATE_ADD(NOW(), INTERVAL -172800 SECOND));

INSERT INTO `gd_settlement` (`id`,`settle_no`,`merchant_id`,`period`,`order_count`,`gross_amount`,`commission_amount`,`net_amount`,`status`,`pay_time`,`pay_remark`,`create_by`,`create_time`) VALUES
(1,'S2026110001',1,DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 1 MONTH), '%Y-%m'),3,182.0,18.2,163.8,1,DATE_ADD(NOW(), INTERVAL -2246400 SECOND),'已通过对公转账打款','system',DATE_ADD(NOW(), INTERVAL -2419200 SECOND)),
(2,'S2026110002',2,DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 1 MONTH), '%Y-%m'),1,25.0,2.0,23.0,0,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -2419200 SECOND));

INSERT INTO `gd_coupon_template` (`id`,`name`,`coupon_type`,`free_times`,`valid_days`,`issue_scene`,`total_count`,`issued_count`,`base_id`,`bean_price`,`description`,`status`,`create_by`,`create_time`) VALUES
(9,'集赞解锁畅玩券',1,1,30,7,1000,1,NULL,0,'集满赞数解锁，全部合作基地通用 1 次免费畅玩',0,'admin',NOW());

INSERT INTO `gd_activity` (`id`,`name`,`activity_type`,`card_type_id`,`group_size`,`group_price`,`group_hours`,`coupon_template_id`,`per_limit`,`like_target`,`start_time`,`end_time`,`joined_count`,`description`,`sort`,`status`,`create_by`,`create_time`) VALUES
(5,'集 10 个赞 免费打一场',3,NULL,NULL,NULL,NULL,9,1,10,DATE_ADD(NOW(), INTERVAL -345600 SECOND),DATE_ADD(NOW(), INTERVAL 1382400 SECOND),3,'发起后分享给牌友，集满 10 个赞即可解锁 1 张免费畅玩券。每位牌友只能为同一个人点一次赞。',0,0,'admin',DATE_ADD(NOW(), INTERVAL -432000 SECOND));

INSERT INTO `gd_like_task` (`id`,`activity_id`,`member_id`,`target`,`liked_count`,`status`,`expire_time`,`unlock_time`,`coupon_id`,`create_by`,`create_time`) VALUES
(1,5,1,10,6,0,DATE_ADD(NOW(), INTERVAL 1382400 SECOND),NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -172800 SECOND)),
(2,5,4,10,10,1,DATE_ADD(NOW(), INTERVAL 1382400 SECOND),DATE_ADD(NOW(), INTERVAL -187200 SECOND),NULL,'system',DATE_ADD(NOW(), INTERVAL -259200 SECOND)),
(3,5,8,10,3,0,DATE_ADD(NOW(), INTERVAL 1382400 SECOND),NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -86400 SECOND));

INSERT INTO `gd_like_record` (`task_id`,`member_id`,`create_by`,`create_time`) VALUES
(1,2,'system',DATE_ADD(NOW(), INTERVAL -169200 SECOND)),
(1,3,'system',DATE_ADD(NOW(), INTERVAL -165600 SECOND)),
(1,5,'system',DATE_ADD(NOW(), INTERVAL -162000 SECOND)),
(1,6,'system',DATE_ADD(NOW(), INTERVAL -158400 SECOND)),
(1,7,'system',DATE_ADD(NOW(), INTERVAL -154800 SECOND)),
(1,9,'system',DATE_ADD(NOW(), INTERVAL -151200 SECOND)),
(2,5,'system',DATE_ADD(NOW(), INTERVAL -255600 SECOND)),
(2,6,'system',DATE_ADD(NOW(), INTERVAL -252000 SECOND)),
(2,7,'system',DATE_ADD(NOW(), INTERVAL -248400 SECOND)),
(2,8,'system',DATE_ADD(NOW(), INTERVAL -244800 SECOND)),
(2,9,'system',DATE_ADD(NOW(), INTERVAL -241200 SECOND)),
(2,10,'system',DATE_ADD(NOW(), INTERVAL -237600 SECOND)),
(2,11,'system',DATE_ADD(NOW(), INTERVAL -234000 SECOND)),
(2,12,'system',DATE_ADD(NOW(), INTERVAL -230400 SECOND)),
(2,13,'system',DATE_ADD(NOW(), INTERVAL -226800 SECOND)),
(2,14,'system',DATE_ADD(NOW(), INTERVAL -223200 SECOND)),
(3,1,'system',DATE_ADD(NOW(), INTERVAL -82800 SECOND)),
(3,2,'system',DATE_ADD(NOW(), INTERVAL -79200 SECOND)),
(3,10,'system',DATE_ADD(NOW(), INTERVAL -75600 SECOND));

INSERT INTO `gd_member_coupon` (`coupon_code`,`template_id`,`coupon_name`,`member_id`,`free_times`,`source`,`status`,`expire_time`,`use_time`,`use_base_id`,`base_id`,`create_by`,`create_time`) VALUES
('QL0000001',9,'集赞解锁畅玩券',4,1,6,0,DATE_ADD(NOW(), INTERVAL 2404800 SECOND),NULL,NULL,NULL,'system',DATE_ADD(NOW(), INTERVAL -187200 SECOND));

UPDATE `gd_like_task` SET `coupon_id` = (SELECT `id` FROM `gd_member_coupon` WHERE `coupon_code` = 'QL0000001') WHERE `id` = 2;
UPDATE `gd_member` SET `balance` = 780.00 WHERE `id` = 1;
UPDATE `gd_member` SET `balance` = 170.00 WHERE `id` = 3;
UPDATE `gd_member` SET `balance` = 0.00 WHERE `id` = 5;
UPDATE `gd_member` SET `balance` = 560.00 WHERE `id` = 9;
INSERT INTO `gd_balance_log` (`member_id`,`change_amount`,`after_amount`,`biz_type`,`biz_no`,`remark`,`create_by`,`create_time`) VALUES
(1,1000.0,1000.0,1,'R202611191000000001','充值【充 1000 送 150】','system',DATE_ADD(NOW(), INTERVAL -864000 SECOND)),
(1,150.0,1150.0,2,'R202611191000000001','充值赠送【充 1000 送 150】','system',DATE_ADD(NOW(), INTERVAL -864000 SECOND)),
(3,200.0,200.0,1,'R202611231000000002','充值【充 200 送 20】','system',DATE_ADD(NOW(), INTERVAL -518400 SECOND)),
(3,20.0,220.0,2,'R202611231000000002','充值赠送【充 200 送 20】','system',DATE_ADD(NOW(), INTERVAL -518400 SECOND)),
(5,500.0,500.0,1,'R202611091000000003','充值【充 500 送 60】','system',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(5,60.0,560.0,2,'R202611091000000003','充值赠送【充 500 送 60】','system',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(5,-560.0,0.0,6,'R202611091000000003','充值退款：退回本金 ¥500.00，扣回赠送 ¥60.00','system',DATE_ADD(NOW(), INTERVAL -1555200 SECOND)),
(9,500.0,500.0,1,'R202611251000000005','充值【充 500 送 60】','system',DATE_ADD(NOW(), INTERVAL -345600 SECOND)),
(9,60.0,560.0,2,'R202611251000000005','充值赠送【充 500 送 60】','system',DATE_ADD(NOW(), INTERVAL -345600 SECOND)),
(1,-264.0,886.0,5,'B000002','台费：南京新街口掼蛋竞技馆 V1 包间·兰 3 小时','system',DATE_ADD(NOW(), INTERVAL -234000 SECOND)),
(1,-38.0,848.0,4,'G5','商品：牌桌茶饮双人套餐 ×1','system',DATE_ADD(NOW(), INTERVAL -432000 SECOND)),
(1,-68.0,780.0,4,'G6','商品：掼蛋夜宵拼盘（4 人份） ×1','system',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
(3,-50.0,170.0,4,'G7','商品：专业掼蛋扑克 2 副装 ×2','system',DATE_ADD(NOW(), INTERVAL -345600 SECOND));

INSERT INTO `gd_score_game` (`id`,`member_id`,`title`,`team_a`,`team_b`,`players`,`level_a`,`level_b`,`play_level`,`round_count`,`winner`,`match_id`,`status`,`create_by`,`create_time`) VALUES
(1,1,'周五老友局','老张队','小李队','掼蛋王老张,江南牌王,秦淮小李,奥体阿强',8,7,7,5,NULL,NULL,0,'13800000001',DATE_ADD(NOW(), INTERVAL -10800 SECOND)),
(2,1,'上周日夜场','新街口队','河西队','掼蛋王老张,新街口陈哥,江南牌王,建邺老王',14,4,14,9,'A',NULL,1,'13800000001',DATE_ADD(NOW(), INTERVAL -518400 SECOND));

INSERT INTO `gd_score_round` (`game_id`,`round_no`,`win_side`,`result`,`play_level`,`level_a`,`level_b`,`note`,`create_by`,`create_time`) VALUES
(1,1,'A',1,2,5,2,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -9300 SECOND)),
(1,2,'B',2,5,5,4,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -7800 SECOND)),
(1,3,'A',3,4,6,4,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -6300 SECOND)),
(1,4,'A',2,6,8,4,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -4800 SECOND)),
(1,5,'B',1,8,8,7,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -3300 SECOND)),
(2,1,'A',1,2,5,2,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -516900 SECOND)),
(2,2,'A',1,5,8,2,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -515400 SECOND)),
(2,3,'B',3,8,8,3,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -513900 SECOND)),
(2,4,'A',2,3,10,3,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -512400 SECOND)),
(2,5,'A',1,10,13,3,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -510900 SECOND)),
(2,6,'A',2,13,14,3,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -509400 SECOND)),
(2,7,'B',3,14,14,4,'对方打A未过（第1次）','13800000001',DATE_ADD(NOW(), INTERVAL -507900 SECOND)),
(2,8,'A',2,4,14,4,NULL,'13800000001',DATE_ADD(NOW(), INTERVAL -506400 SECOND)),
(2,9,'A',1,14,14,4,'过A，本场结束','13800000001',DATE_ADD(NOW(), INTERVAL -504900 SECOND));

INSERT INTO `gd_message` (`member_id`,`msg_type`,`title`,`content`,`biz_id`,`read_flag`,`wx_status`,`create_by`,`create_time`) VALUES
(4,8,'集赞成功','【集 10 个赞 免费打一场】已集满 10 个赞，集赞解锁畅玩券已放入“我的优惠券”',2,0,0,'system',DATE_ADD(NOW(), INTERVAL -187200 SECOND)),
(1,8,'牌友为你点赞','江南牌王 为你的集赞【集 10 个赞 免费打一场】点了赞，还差 4 个',1,0,0,'system',DATE_ADD(NOW(), INTERVAL -169200 SECOND)),
(3,2,'商家入驻审核通过','你的商家【茶語·新街口店】已通过审核，可在“我的 → 商家工作台”管理商品与核销订单',1,1,0,'system',DATE_ADD(NOW(), INTERVAL -3888000 SECOND));

-- ============================================================================
-- 智弈掼蛋竞技平台 v2.5 增量升级脚本（对标 docs/07 P0/P1/P2 全部差异能力）
-- 新增 9 张表（总表数 47 -> 56）+ 5 张既有表字段扩展 + 字典/参数/菜单权限/演示数据
-- 合规说明：金额统一采用 fee_amount / pay_amount / sale_price 中性命名，零提现涉赌
-- ============================================================================

-- 1. 扩展既有表字段
ALTER TABLE `gd_event`
  ADD COLUMN `fee_amount` decimal(10,2) DEFAULT 0.00 COMMENT '报名服务费(元，0表示免费)' AFTER `champion_points`,
  ADD COLUMN `scoring_rule_version` varchar(32) DEFAULT 'V2026.1' COMMENT '计分规则版本快照' AFTER `total_rounds`,
  ADD COLUMN `org_id` bigint DEFAULT NULL COMMENT '所属俱乐部/门店ID' AFTER `base_id`;

ALTER TABLE `gd_event_signup`
  ADD COLUMN `pay_status` tinyint DEFAULT 1 COMMENT '缴费状态：0待支付 1已支付/免费 2退款中 3已退款' AFTER `partner_status`,
  ADD COLUMN `payment_order_no` varchar(64) DEFAULT NULL COMMENT '关联支付订单号' AFTER `pay_status`;

ALTER TABLE `gd_base`
  ADD COLUMN `org_id` bigint DEFAULT NULL COMMENT '所属俱乐部/门店ID' AFTER `owner_id`;

ALTER TABLE `gd_course`
  ADD COLUMN `instructor_id` bigint DEFAULT NULL COMMENT '关联讲师/裁判IP档案ID' AFTER `teacher`;

ALTER TABLE `gd_coupon_template`
  ADD COLUMN `play_type` tinyint DEFAULT 0 COMMENT '玩法：0普通 1集赞解锁 2老带新双向' AFTER `issue_scene`,
  ADD COLUMN `stack_group` varchar(32) DEFAULT 'DEFAULT' COMMENT '叠加组(同组互斥，不同组可叠加)' AFTER `play_type`,
  ADD COLUMN `like_target` int DEFAULT 0 COMMENT '集赞目标数(play_type=1时生效)' AFTER `stack_group`,
  ADD COLUMN `discount_amount` decimal(10,2) DEFAULT 0.00 COMMENT '赛事报名/商品立减金额(元)' AFTER `like_target`;

-- 2. 新增 9 张核心业务表
DROP TABLE IF EXISTS `gd_award`;
CREATE TABLE `gd_award` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` bigint NOT NULL COMMENT '赛事ID',
  `member_id` bigint NOT NULL COMMENT '获奖会员ID',
  `team_name` varchar(60) DEFAULT NULL COMMENT '队伍名称',
  `award_title` varchar(60) NOT NULL COMMENT '奖项名称(冠军/亚军/季军/最佳搭档等)',
  `ranking` int DEFAULT 1 COMMENT '名次',
  `points_awarded` int DEFAULT 0 COMMENT '奖励积分',
  `cert_no` varchar(64) NOT NULL COMMENT '唯一电子证书编号',
  `issue_time` datetime DEFAULT NULL COMMENT '颁发时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '颁奖评语',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cert_no` (`cert_no`),
  KEY `idx_event_member` (`event_id`,`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事颁奖与电子证书';

DROP TABLE IF EXISTS `gd_payment_order`;
CREATE TABLE `gd_payment_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(64) NOT NULL COMMENT '业务订单号',
  `biz_type` tinyint NOT NULL DEFAULT 1 COMMENT '业务类型：1赛事报名 2商家套餐 3会员开卡',
  `biz_id` bigint NOT NULL COMMENT '关联业务ID',
  `biz_title` varchar(120) NOT NULL COMMENT '业务标题',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `fee_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '应付服务费(元)',
  `discount_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠券抵扣(元)',
  `pay_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '实付金额(元)',
  `coupon_ids` varchar(120) DEFAULT NULL COMMENT '使用的会员券ID(逗号分隔)',
  `pay_status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待支付 1已支付 2退款审核中 3已退款 4已关闭',
  `pay_channel` tinyint NOT NULL DEFAULT 1 COMMENT '支付方式：1模拟微信支付 2后台确认',
  `transaction_id` varchar(80) DEFAULT NULL COMMENT '幂等支付流水号',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `refund_reason` varchar(255) DEFAULT NULL COMMENT '退款原因/审核意见',
  `refund_time` datetime DEFAULT NULL COMMENT '退款时间',
  `expire_time` datetime DEFAULT NULL COMMENT '超时关单时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_tx_id` (`transaction_id`),
  KEY `idx_member_status` (`member_id`,`pay_status`),
  KEY `idx_biz` (`biz_type`,`biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='统一支付与退款流水(合规模拟支付)';

DROP TABLE IF EXISTS `gd_org`;
CREATE TABLE `gd_org` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '组织名称(俱乐部/门店)',
  `org_type` tinyint NOT NULL DEFAULT 1 COMMENT '类型：1竞技俱乐部 2连锁门店',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面图',
  `city` varchar(50) DEFAULT NULL COMMENT '所在城市',
  `address` varchar(200) DEFAULT NULL COMMENT '总部地址',
  `contact` varchar(50) DEFAULT NULL COMMENT '负责人姓名',
  `phone` varchar(30) DEFAULT NULL COMMENT '联系电话',
  `owner_member_id` bigint DEFAULT NULL COMMENT '负责人会员ID',
  `intro` varchar(500) DEFAULT NULL COMMENT '组织简介与竞技理念',
  `member_count` int DEFAULT 1 COMMENT '成员数',
  `audit_status` tinyint NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核 1已通过 2已驳回',
  `audit_remark` varchar(255) DEFAULT NULL COMMENT '审核意见',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0正常 1停用',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_status` (`audit_status`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='俱乐部与连锁门店组织';

DROP TABLE IF EXISTS `gd_org_member`;
CREATE TABLE `gd_org_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `org_id` bigint NOT NULL COMMENT '组织ID',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `org_role` tinyint NOT NULL DEFAULT 3 COMMENT '角色：1负责人 2管理员 3正式成员',
  `join_status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：0待审核 1已加入 2已退出',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_org_member` (`org_id`,`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='俱乐部/门店成员关联';

DROP TABLE IF EXISTS `gd_merchant_item`;
CREATE TABLE `gd_merchant_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `base_id` bigint NOT NULL COMMENT '所属合作基地ID',
  `org_id` bigint DEFAULT NULL COMMENT '所属组织ID',
  `name` varchar(100) NOT NULL COMMENT '商品/套餐名称',
  `category` tinyint NOT NULL DEFAULT 1 COMMENT '分类：1茗茶饮品 2简餐小食 3场地套餐 4竞技周边',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面图',
  `origin_price` decimal(10,2) DEFAULT NULL COMMENT '门市原价(元)',
  `sale_price` decimal(10,2) NOT NULL COMMENT '优惠售价(元)',
  `stock` int NOT NULL DEFAULT 99 COMMENT '库存数量',
  `sold_count` int NOT NULL DEFAULT 0 COMMENT '已售份数',
  `valid_days` int NOT NULL DEFAULT 30 COMMENT '核销有效天数',
  `intro` varchar(500) DEFAULT NULL COMMENT '套餐内容说明',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0上架 1下架',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_base_status` (`base_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商家引流商品与场地套餐';

DROP TABLE IF EXISTS `gd_merchant_order`;
CREATE TABLE `gd_merchant_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(64) NOT NULL COMMENT '订单号',
  `item_id` bigint NOT NULL COMMENT '商品ID',
  `item_name` varchar(100) NOT NULL COMMENT '商品名称快照',
  `base_id` bigint NOT NULL COMMENT '核销基地ID',
  `member_id` bigint NOT NULL COMMENT '购买会员ID',
  `quantity` int NOT NULL DEFAULT 1 COMMENT '购买份数',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '实付金额(元)',
  `verify_code` varchar(32) NOT NULL COMMENT '到店核销码',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：0待支付 1待核销 2已核销 3已取消 4已退款',
  `verify_time` datetime DEFAULT NULL COMMENT '核销时间',
  `verify_by` varchar(64) DEFAULT NULL COMMENT '核销操作人',
  `expire_time` datetime DEFAULT NULL COMMENT '核销截止时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mo_no` (`order_no`),
  UNIQUE KEY `uk_mo_verify` (`verify_code`),
  KEY `idx_member_status` (`member_id`,`status`),
  KEY `idx_base_status` (`base_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商家引流商品核销订单';

DROP TABLE IF EXISTS `gd_growth_event`;
CREATE TABLE `gd_growth_event` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `event_type` tinyint NOT NULL DEFAULT 1 COMMENT '类型：1段位晋升 2赛事荣誉 3课程结业 4成长里程碑',
  `title` varchar(100) NOT NULL COMMENT '节点标题',
  `subtitle` varchar(200) DEFAULT NULL COMMENT '节点详情',
  `rank_level` int DEFAULT 1 COMMENT '当时段位(1-8)',
  `points_snapshot` int DEFAULT 0 COMMENT '当时累计积分',
  `biz_id` bigint DEFAULT NULL COMMENT '关联业务ID',
  `happen_time` datetime NOT NULL COMMENT '发生时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member_time` (`member_id`,`happen_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='选手成长档案时间轴';

DROP TABLE IF EXISTS `gd_instructor`;
CREATE TABLE `gd_instructor` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(50) NOT NULL COMMENT '讲师/裁判姓名',
  `role_type` tinyint NOT NULL DEFAULT 1 COMMENT '身份：1认证讲师 2认证裁判 3双证导师',
  `title` varchar(80) DEFAULT NULL COMMENT '头衔称号',
  `avatar` varchar(255) DEFAULT NULL COMMENT '形象照',
  `cert_no` varchar(64) NOT NULL COMMENT '官方认证编号',
  `cert_level` tinyint NOT NULL DEFAULT 1 COMMENT '资质级别：1国家级 2省级 3市级',
  `verified` tinyint NOT NULL DEFAULT 1 COMMENT '平台核验蓝标：1已核验 0待核验',
  `org_id` bigint DEFAULT NULL COMMENT '所属俱乐部/机构ID',
  `specialty` varchar(150) DEFAULT NULL COMMENT '擅长领域',
  `bio` varchar(600) DEFAULT NULL COMMENT '个人履历与荣誉简介',
  `course_count` int DEFAULT 0 COMMENT '累计授课数',
  `event_count` int DEFAULT 0 COMMENT '累计执裁场次',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0正常 1停用',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inst_cert` (`cert_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='官方认证讲师与裁判IP档案';

DROP TABLE IF EXISTS `gd_coupon_like`;
CREATE TABLE `gd_coupon_like` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `template_id` bigint NOT NULL COMMENT '优惠券模板ID',
  `owner_member_id` bigint NOT NULL COMMENT '发起人会员ID',
  `share_code` varchar(32) NOT NULL COMMENT '助力分享码',
  `liked_count` int NOT NULL DEFAULT 0 COMMENT '当前已获赞数',
  `target_count` int NOT NULL DEFAULT 3 COMMENT '目标赞数',
  `unlocked` tinyint NOT NULL DEFAULT 0 COMMENT '是否已解锁发券：0进行中 1已解锁',
  `helper_ids` varchar(500) DEFAULT '' COMMENT '已助力会员ID列表',
  `helper_names` varchar(500) DEFAULT '' COMMENT '已助力昵称列表',
  `expire_time` datetime NOT NULL COMMENT '截止时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_like_code` (`share_code`),
  KEY `idx_owner_tpl` (`owner_member_id`,`template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='集赞解锁优惠券任务';

-- 3. 扩展字典类型与字典项
INSERT INTO `sys_dict_type` (`id`,`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
(54,'支付业务类型','gd_pay_biz_type',0,'统一支付流水业务分类','system',NOW()),
(55,'订单支付状态','gd_order_pay_status',0,'赛事/商家订单支付退款状态','system',NOW()),
(56,'组织类型','gd_org_type',0,'俱乐部/连锁门店','system',NOW()),
(57,'组织角色','gd_org_role',0,'组织内部成员角色','system',NOW()),
(58,'组织加入状态','gd_org_join_status',0,'成员加入审核状态','system',NOW()),
(59,'商家商品分类','gd_item_category',0,'茶饮/餐食/场地套餐/周边','system',NOW()),
(60,'商家订单状态','gd_merchant_order_status',0,'商家引流核销订单状态','system',NOW()),
(61,'导师身份','gd_instructor_role',0,'讲师/裁判/双证导师','system',NOW()),
(62,'认证级别','gd_cert_level',0,'国家级/省级/市级','system',NOW()),
(63,'优惠券玩法','gd_coupon_play_type',0,'普通/集赞解锁/老带新双向','system',NOW());

INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`) VALUES
('gd_event_format','单循环(贝格尔表)','3','success',3,0,'system',NOW()),
('gd_event_format','双循环(贝格尔表)','4','info',4,0,'system',NOW()),
('gd_event_format','单败淘汰赛','5','danger',5,0,'system',NOW()),
('gd_pay_biz_type','赛事报名','1','primary',1,0,'system',NOW()),
('gd_pay_biz_type','商家套餐','2','success',2,0,'system',NOW()),
('gd_pay_biz_type','会员开卡','3','warning',3,0,'system',NOW()),
('gd_order_pay_status','待支付','0','warning',1,0,'system',NOW()),
('gd_order_pay_status','已支付','1','success',2,0,'system',NOW()),
('gd_order_pay_status','退款审核中','2','danger',3,0,'system',NOW()),
('gd_order_pay_status','已退款','3','info',4,0,'system',NOW()),
('gd_order_pay_status','已关闭','4','info',5,0,'system',NOW()),
('gd_org_type','竞技俱乐部','1','primary',1,0,'system',NOW()),
('gd_org_type','连锁门店','2','success',2,0,'system',NOW()),
('gd_org_role','负责人','1','danger',1,0,'system',NOW()),
('gd_org_role','管理员','2','warning',2,0,'system',NOW()),
('gd_org_role','正式成员','3','primary',3,0,'system',NOW()),
('gd_org_join_status','待审核','0','warning',1,0,'system',NOW()),
('gd_org_join_status','已加入','1','success',2,0,'system',NOW()),
('gd_org_join_status','已退出','2','info',3,0,'system',NOW()),
('gd_item_category','茗茶饮品','1','success',1,0,'system',NOW()),
('gd_item_category','简餐小食','2','warning',2,0,'system',NOW()),
('gd_item_category','场地套餐','3','primary',3,0,'system',NOW()),
('gd_item_category','竞技周边','4','info',4,0,'system',NOW()),
('gd_merchant_order_status','待支付','0','warning',1,0,'system',NOW()),
('gd_merchant_order_status','待核销','1','primary',2,0,'system',NOW()),
('gd_merchant_order_status','已核销','2','success',3,0,'system',NOW()),
('gd_merchant_order_status','已取消','3','info',4,0,'system',NOW()),
('gd_merchant_order_status','已退款','4','danger',5,0,'system',NOW()),
('gd_instructor_role','认证讲师','1','primary',1,0,'system',NOW()),
('gd_instructor_role','认证裁判','2','warning',2,0,'system',NOW()),
('gd_instructor_role','双证导师','3','success',3,0,'system',NOW()),
('gd_cert_level','国家级','1','danger',1,0,'system',NOW()),
('gd_cert_level','省级','2','warning',2,0,'system',NOW()),
('gd_cert_level','市级','3','primary',3,0,'system',NOW()),
('gd_coupon_play_type','常规领券','0','info',1,0,'system',NOW()),
('gd_coupon_play_type','集赞解锁','1','warning',2,0,'system',NOW()),
('gd_coupon_play_type','老带新双向','2','success',3,0,'system',NOW());

-- 4. 新增系统参数（计分规则版本化 / 桌码防串桌签名 / 支付超时）
INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`config_group`,`remark`,`create_by`,`create_time`) VALUES
('默认计分规则版本','gd.scoring.ruleVersion','V2026.1',1,'赛事','6分制(双上6:0/单下5:1/平局4:2)，场分胜2平1负0，轮空1','system',NOW()),
('桌牌二维码签名密钥','gd.table.hmacSecret','GuandanTableHmac2026V25Secret',1,'赛事','用于桌牌二维码 HMAC-SHA256 签名防串桌校验','system',NOW()),
('赛事报名支付超时(分钟)','gd.event.payExpireMinutes','15',1,'支付','超过该分钟数未完成模拟支付将由定时任务自动关单释放名额','system',NOW());

-- 5. 新增 PC 端 7 个二级功能菜单与按钮权限（严格挂载在既有 1 级目录下）
INSERT INTO `sys_menu` (`id`,`parent_id`,`menu_name`,`menu_type`,`path`,`component`,`perms`,`icon`,`sort`,`visible`,`status`,`create_by`,`create_time`) VALUES
-- 挂载于 会员与订单 (parent=3)
(271,3,'支付与退款','C','paymentOrder','gd/paymentOrder/index','gd:paymentOrder:list','Wallet',6,0,0,'system',NOW()),
(272,271,'查询','F',NULL,NULL,'gd:paymentOrder:query',NULL,1,0,0,'system',NOW()),
(273,271,'确认收款','F',NULL,NULL,'gd:paymentOrder:edit',NULL,2,0,0,'system',NOW()),
(274,271,'退款审核','F',NULL,NULL,'gd:paymentOrder:refund',NULL,3,0,0,'system',NOW()),
(275,271,'导出','F',NULL,NULL,'gd:paymentOrder:export',NULL,4,0,0,'system',NOW()),
(276,271,'删除','F',NULL,NULL,'gd:paymentOrder:remove',NULL,5,0,0,'system',NOW()),
-- 挂载于 基地管理 (parent=40)
(277,40,'俱乐部与门店','C','org','gd/org/index','gd:org:list','School',5,0,0,'system',NOW()),
(278,277,'查询','F',NULL,NULL,'gd:org:query',NULL,1,0,0,'system',NOW()),
(279,277,'新增','F',NULL,NULL,'gd:org:add',NULL,2,0,0,'system',NOW()),
(280,277,'修改','F',NULL,NULL,'gd:org:edit',NULL,3,0,0,'system',NOW()),
(281,277,'删除','F',NULL,NULL,'gd:org:remove',NULL,4,0,0,'system',NOW()),
(282,277,'入驻审核','F',NULL,NULL,'gd:org:audit',NULL,5,0,0,'system',NOW()),
(283,277,'导出','F',NULL,NULL,'gd:org:export',NULL,6,0,0,'system',NOW()),
(284,40,'组织成员','C','orgMember','gd/orgMember/index','gd:orgMember:list','Avatar',6,0,0,'system',NOW()),
(285,284,'查询','F',NULL,NULL,'gd:orgMember:query',NULL,1,0,0,'system',NOW()),
(286,284,'新增','F',NULL,NULL,'gd:orgMember:add',NULL,2,0,0,'system',NOW()),
(287,284,'修改','F',NULL,NULL,'gd:orgMember:edit',NULL,3,0,0,'system',NOW()),
(288,284,'删除','F',NULL,NULL,'gd:orgMember:remove',NULL,4,0,0,'system',NOW()),
(289,284,'导出','F',NULL,NULL,'gd:orgMember:export',NULL,5,0,0,'system',NOW()),
(290,40,'商家商品套餐','C','merchantItem','gd/merchantItem/index','gd:merchantItem:list','Goods',7,0,0,'system',NOW()),
(291,290,'查询','F',NULL,NULL,'gd:merchantItem:query',NULL,1,0,0,'system',NOW()),
(292,290,'新增','F',NULL,NULL,'gd:merchantItem:add',NULL,2,0,0,'system',NOW()),
(293,290,'修改','F',NULL,NULL,'gd:merchantItem:edit',NULL,3,0,0,'system',NOW()),
(294,290,'删除','F',NULL,NULL,'gd:merchantItem:remove',NULL,4,0,0,'system',NOW()),
(295,290,'导出','F',NULL,NULL,'gd:merchantItem:export',NULL,5,0,0,'system',NOW()),
(296,40,'引流核销订单','C','merchantOrder','gd/merchantOrder/index','gd:merchantOrder:list','ShoppingBag',8,0,0,'system',NOW()),
(297,296,'查询','F',NULL,NULL,'gd:merchantOrder:query',NULL,1,0,0,'system',NOW()),
(298,296,'核销','F',NULL,NULL,'gd:merchantOrder:verify',NULL,2,0,0,'system',NOW()),
(299,296,'退款','F',NULL,NULL,'gd:merchantOrder:refund',NULL,3,0,0,'system',NOW()),
(300,296,'删除','F',NULL,NULL,'gd:merchantOrder:remove',NULL,4,0,0,'system',NOW()),
(301,296,'导出','F',NULL,NULL,'gd:merchantOrder:export',NULL,5,0,0,'system',NOW()),
-- 挂载于 赛事课程 (parent=99)
(302,99,'赛事颁奖证书','C','award','gd/award/index','gd:award:list','Medal',9,0,0,'system',NOW()),
(303,302,'查询','F',NULL,NULL,'gd:award:query',NULL,1,0,0,'system',NOW()),
(304,302,'新增/发奖','F',NULL,NULL,'gd:award:add',NULL,2,0,0,'system',NOW()),
(305,302,'修改','F',NULL,NULL,'gd:award:edit',NULL,3,0,0,'system',NOW()),
(306,302,'删除','F',NULL,NULL,'gd:award:remove',NULL,4,0,0,'system',NOW()),
(307,302,'导出','F',NULL,NULL,'gd:award:export',NULL,5,0,0,'system',NOW()),
(308,99,'讲师与裁判IP','C','instructor','gd/instructor/index','gd:instructor:list','Star',10,0,0,'system',NOW()),
(309,308,'查询','F',NULL,NULL,'gd:instructor:query',NULL,1,0,0,'system',NOW()),
(310,308,'新增','F',NULL,NULL,'gd:instructor:add',NULL,2,0,0,'system',NOW()),
(311,308,'修改','F',NULL,NULL,'gd:instructor:edit',NULL,3,0,0,'system',NOW()),
(312,308,'删除','F',NULL,NULL,'gd:instructor:remove',NULL,4,0,0,'system',NOW()),
(313,308,'导出','F',NULL,NULL,'gd:instructor:export',NULL,5,0,0,'system',NOW());

-- 运营人员(role=2)授予全部新增业务菜单；基地馆长(role=4)授予商家商品与核销订单权限
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
(2,271),(2,272),(2,273),(2,274),(2,275),(2,276),
(2,277),(2,278),(2,279),(2,280),(2,281),(2,282),(2,283),
(2,284),(2,285),(2,286),(2,287),(2,288),(2,289),
(2,290),(2,291),(2,292),(2,293),(2,294),(2,295),
(2,296),(2,297),(2,298),(2,299),(2,300),(2,301),
(2,302),(2,303),(2,304),(2,305),(2,306),(2,307),
(2,308),(2,309),(2,310),(2,311),(2,312),(2,313),
(4,290),(4,291),(4,292),(4,293),(4,295),
(4,296),(4,297),(4,298),(4,301);

-- 6. 预置丰富演示数据
INSERT INTO `gd_org` (`id`,`name`,`org_type`,`cover`,`city`,`address`,`contact`,`phone`,`owner_member_id`,`intro`,`member_count`,`audit_status`,`audit_remark`,`audit_time`,`status`,`create_by`,`create_time`) VALUES
(1,'金陵智弈掼蛋俱乐部',1,'/api/files/seed/base1.png','南京','南京市秦淮区新街口中山南路88号','张馆长','13800000001',1,'华东标杆智力竞技俱乐部，承办江苏公开赛及月度段位考评赛，下辖新街口与奥体两大认证基地。',18,1,'资质齐全，绿色竞技示范组织',NOW(),0,'admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(2,'姑苏雅弈连锁茶社',2,'/api/files/seed/base3.png','苏州','苏州市姑苏区观前街太监弄18号','林主理','13800000005',5,'江南园林茶弈连锁品牌，提供标准电子记分赛桌与精品苏式茶点套餐。',12,1,'审核通过',NOW(),0,'admin',DATE_ADD(NOW(), INTERVAL -1728000 SECOND)),
(3,'太湖高校校友掼蛋联盟',1,'/api/files/seed/base4.png','无锡','无锡市滨湖区太湖新城金融一街','周会长','13800000007',7,'长三角高校校友公益竞技社群，专注双人搭档赛与新人规范教学。',9,1,'审核通过',NOW(),0,'admin',DATE_ADD(NOW(), INTERVAL -864000 SECOND)),
(4,'扬州瘦西湖非遗掼蛋社',1,'/api/files/seed/base5.png','扬州','扬州市邗江区平山堂东路28号','吴社长','13800000012',12,'弘扬淮扬掼蛋文化，申请加入官方合作俱乐部联盟。',1,0,NULL,NULL,0,'13800000012',DATE_ADD(NOW(), INTERVAL -14400 SECOND));

UPDATE `gd_base` SET `org_id` = 1 WHERE `id` IN (1, 2);
UPDATE `gd_base` SET `org_id` = 2 WHERE `id` = 3;
UPDATE `gd_base` SET `org_id` = 3 WHERE `id` = 4;
UPDATE `gd_event` SET `org_id` = 1, `fee_amount` = 38.00, `scoring_rule_version` = 'V2026.1' WHERE `id` = 1;
UPDATE `gd_event` SET `org_id` = 1, `fee_amount` = 0.00, `format` = 3, `scoring_rule_version` = 'V2026.1' WHERE `id` = 2;
UPDATE `gd_event` SET `org_id` = 2, `fee_amount` = 28.00, `format` = 5, `scoring_rule_version` = 'V2026.1' WHERE `id` = 3;
UPDATE `gd_event` SET `org_id` = 1, `fee_amount` = 0.00, `scoring_rule_version` = 'V2026.1' WHERE `id` = 4;
UPDATE `gd_event` SET `org_id` = 3, `fee_amount` = 0.00, `scoring_rule_version` = 'V2026.1' WHERE `id` = 5;

INSERT INTO `gd_org_member` (`org_id`,`member_id`,`org_role`,`join_status`,`remark`,`create_by`,`create_time`) VALUES
(1,1,1,1,'俱乐部创始人','admin',NOW()),(1,2,2,1,'赛事编排专员','admin',NOW()),(1,3,3,1,'核心队员','admin',NOW()),(1,4,3,1,'正式成员','admin',NOW()),
(2,5,1,1,'门店主理人','admin',NOW()),(2,6,3,1,'正式成员','admin',NOW()),(2,1,3,1,'特邀交流会员','admin',NOW()),
(3,7,1,1,'联盟会长','admin',NOW()),(3,8,2,1,'副会长','admin',NOW());

INSERT INTO `gd_instructor` (`id`,`name`,`role_type`,`title`,`avatar`,`cert_no`,`cert_level`,`verified`,`org_id`,`specialty`,`bio`,`course_count`,`event_count`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,'王建华',1,'国家一级掼蛋金牌讲师','/api/files/seed/course1.png','CERT-JS-INST-2024001',1,1,1,'零基础筑基、逢人配组合、竞技礼仪','深耕智力运动教学 12 年，编写《竞技掼蛋规范入门手册》，累计培养学员超 3000 名。',68,24,1,0,'admin',DATE_ADD(NOW(), INTERVAL -2592000 SECOND)),
(2,'李明轩',3,'特级大师 · 国家级双证导师','/api/files/seed/course2.png','CERT-JS-DUAL-2024008',1,1,1,'高级算牌记牌、双人攻防信号、瑞士制编排','全国公开赛两届冠军得主，兼任江苏省掼蛋竞赛裁判委员会特聘讲师。',45,56,2,0,'admin',DATE_ADD(NOW(), INTERVAL -2000000 SECOND)),
(3,'周正阳',2,'江苏省掼蛋协会首席裁判长','/api/files/seed/course3.png','CERT-JS-REF-2024015',1,1,3,'大赛执裁、争议判罚、贝格尔/淘汰赛编排','多次执裁长三角及全国大型智力运动会掼蛋项目，坚持公开公平绿色办赛。',19,112,3,0,'admin',DATE_ADD(NOW(), INTERVAL -1500000 SECOND)),
(4,'陈清韵',3,'资深教练员认证主考官','/api/files/seed/course4.png','CERT-SZ-DUAL-2025003',2,1,2,'残局控牌、俱乐部运营、女子竞技训练','姑苏雅弈学院首席导师，专注基地馆长赋能与高阶实战复盘。',32,38,4,0,'admin',DATE_ADD(NOW(), INTERVAL -900000 SECOND));

UPDATE `gd_course` SET `instructor_id` = 1 WHERE `id` = 1;
UPDATE `gd_course` SET `instructor_id` = 2 WHERE `id` = 2;
UPDATE `gd_course` SET `instructor_id` = 3 WHERE `id` = 3;
UPDATE `gd_course` SET `instructor_id` = 4 WHERE `id` = 4;

INSERT INTO `gd_merchant_item` (`id`,`base_id`,`org_id`,`name`,`category`,`cover`,`origin_price`,`sale_price`,`stock`,`sold_count`,`valid_days`,`intro`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,1,1,'雨花茶双人竞技畅饮套餐',1,'/api/files/seed/base1.png',68.00,39.90,120,46,30,'精选南京雨花茶一壶 + 茶点两份 + 免费续水，约局切磋必备。',1,0,'admin',NOW()),
(2,1,1,'晚间四人标准包间4小时体验券',3,'/api/files/seed/base2.png',180.00,99.00,50,28,30,'含独立安静包间4小时 + 专业掼蛋牌两副 + 电子计分器使用（18:00-22:00）。',2,0,'admin',NOW()),
(3,1,1,'官方大赛级防折掼蛋专用牌(2副礼盒)',4,'/api/files/seed/event1.png',58.00,29.90,200,83,60,'黑芯耐磨大赛认证材质，含便携收纳盒。',3,0,'admin',NOW()),
(4,2,1,'奥体能量简餐双人份',2,'/api/files/seed/base2.png',88.00,56.00,80,19,30,'赛间营养简餐两份 + 鲜榨果汁两杯，适合全天积分赛选手。',4,0,'admin',NOW()),
(5,3,2,'碧螺春苏式茶点四人雅席',1,'/api/files/seed/base3.png',128.00,78.00,60,31,30,'明前碧螺春 + 苏式四色糕点 + 园林景观牌桌优先选位。',5,0,'admin',NOW()),
(6,4,3,'太湖杯纪念积分记分板套装',4,'/api/files/seed/base4.png',45.00,25.00,90,14,60,'磁吸翻页升级记分牌 + 选手荣誉徽章。',6,0,'admin',NOW());

INSERT INTO `gd_merchant_order` (`order_no`,`item_id`,`item_name`,`base_id`,`member_id`,`quantity`,`pay_amount`,`verify_code`,`status`,`verify_time`,`verify_by`,`expire_time`,`remark`,`create_by`,`create_time`) VALUES
('MO202612050001',1,'雨花茶双人竞技畅饮套餐',1,1,1,39.90,'MC884210',1,NULL,NULL,DATE_ADD(NOW(), INTERVAL 29 DAY),'周末约局使用','13800000001',DATE_ADD(NOW(), INTERVAL -18000 SECOND)),
('MO202612040002',2,'晚间四人标准包间4小时体验券',1,2,1,99.00,'MC884211',2,DATE_ADD(NOW(), INTERVAL -43200 SECOND),'baseowner',DATE_ADD(NOW(), INTERVAL 25 DAY),'已到店核销','13800000002',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
('MO202612030003',5,'碧螺春苏式茶点四人雅席',3,5,1,78.00,'MC884212',1,NULL,NULL,DATE_ADD(NOW(), INTERVAL 27 DAY),'观前馆预约使用','13800000005',DATE_ADD(NOW(), INTERVAL -129600 SECOND));

INSERT INTO `gd_award` (`id`,`event_id`,`member_id`,`team_name`,`award_title`,`ranking`,`points_awarded`,`cert_no`,`issue_time`,`remark`,`create_by`,`create_time`) VALUES
(1,4,1,'个人组','冠军 🏆',1,100,'CERT-20261124-0001',DATE_ADD(NOW(), INTERVAL -950000 SECOND),'全胜夺冠，牌品与配合俱佳','admin',DATE_ADD(NOW(), INTERVAL -950000 SECOND)),
(2,4,2,'个人组','亚军 🥈',2,70,'CERT-20261124-0002',DATE_ADD(NOW(), INTERVAL -950000 SECOND),'发挥稳健，荣获亚军','admin',DATE_ADD(NOW(), INTERVAL -950000 SECOND)),
(3,4,3,'个人组','季军 🥉',3,50,'CERT-20261124-0003',DATE_ADD(NOW(), INTERVAL -950000 SECOND),'攻防出色，荣获季军','admin',DATE_ADD(NOW(), INTERVAL -950000 SECOND)),
(4,4,4,'个人组','最佳竞技风尚奖',4,20,'CERT-20261124-0004',DATE_ADD(NOW(), INTERVAL -950000 SECOND),'文明礼貌，绿色竞技典范','admin',DATE_ADD(NOW(), INTERVAL -950000 SECOND));

INSERT INTO `gd_payment_order` (`order_no`,`biz_type`,`biz_id`,`biz_title`,`member_id`,`fee_amount`,`discount_amount`,`pay_amount`,`coupon_ids`,`pay_status`,`pay_channel`,`transaction_id`,`pay_time`,`refund_reason`,`expire_time`,`remark`,`create_by`,`create_time`) VALUES
('PAY202612050001',1,1,'2026 江苏掼蛋公开赛（南京站）报名费',1,38.00,10.00,28.00,NULL,1,1,'SIM_WX_202612050001',DATE_ADD(NOW(), INTERVAL -86400 SECOND),NULL,DATE_ADD(NOW(), INTERVAL -85500 SECOND),'使用立减券抵扣10元','13800000001',DATE_ADD(NOW(), INTERVAL -86400 SECOND)),
('PAY202612050002',1,3,'苏州观前双人搭档赛报名费',6,28.00,0.00,28.00,NULL,2,1,'SIM_WX_202612050002',DATE_ADD(NOW(), INTERVAL -43200 SECOND),'临时出差申请赛前全额退款',DATE_ADD(NOW(), INTERVAL -42300 SECOND),'待管理员审核退款','13800000006',DATE_ADD(NOW(), INTERVAL -43200 SECOND)),
('PAY202612050003',2,1,'雨花茶双人竞技畅饮套餐',1,39.90,0.00,39.90,NULL,1,1,'SIM_WX_202612050003',DATE_ADD(NOW(), INTERVAL -18000 SECOND),NULL,DATE_ADD(NOW(), INTERVAL -17100 SECOND),'商家引流套餐','13800000001',DATE_ADD(NOW(), INTERVAL -18000 SECOND));

INSERT INTO `gd_growth_event` (`member_id`,`event_type`,`title`,`subtitle`,`rank_level`,`points_snapshot`,`biz_id`,`happen_time`,`create_by`,`create_time`) VALUES
(1,4,'加入智弈掼蛋竞技平台','完成实名认证，开启绿色智力竞技之旅',1,0,NULL,DATE_ADD(NOW(), INTERVAL -15552000 SECOND),'system',NOW()),
(1,1,'晋升为「青铜」段位','累计竞技积分突破 100 分',2,120,NULL,DATE_ADD(NOW(), INTERVAL -12096000 SECOND),'system',NOW()),
(1,3,'完成《掼蛋入门与规范》认证学习','考核通过，掌握标准竞赛规则与逢人配运用',3,340,1,DATE_ADD(NOW(), INTERVAL -9504000 SECOND),'system',NOW()),
(1,1,'晋升为「黄金」段位','累计竞技积分突破 600 分',4,650,NULL,DATE_ADD(NOW(), INTERVAL -6048000 SECOND),'system',NOW()),
(1,1,'晋升为「铂金」段位','多次在月度赛进入前四强，积分突破 1000',5,1080,NULL,DATE_ADD(NOW(), INTERVAL -3024000 SECOND),'system',NOW()),
(1,2,'荣获「奥体基地十一月冠军赛」冠军 🏆','颁发电子证书 CERT-20261124-0001，积分 +100',6,1680,4,DATE_ADD(NOW(), INTERVAL -950000 SECOND),'system',NOW());

-- 新增集赞解锁券模板（与老带新券分属不同叠加组，可叠加抵扣赛事报名费！）
INSERT INTO `gd_coupon_template` (`id`,`name`,`coupon_type`,`free_times`,`valid_days`,`issue_scene`,`play_type`,`stack_group`,`like_target`,`discount_amount`,`total_count`,`issued_count`,`base_id`,`bean_price`,`description`,`status`,`create_by`,`create_time`) VALUES
(7,'朋友圈集3赞·报名立减20元券',1,1,30,4,1,'LIKE_GROUP',3,20.00,500,1,NULL,0,'发起集赞任务获 3 位牌友助力即可解锁，可与老带新券叠加用于赛事报名抵扣',0,'admin',NOW()),
(8,'老带新双向·报名立减10元券',1,1,30,1,2,'INVITE_GROUP',0,10.00,-1,5,NULL,0,'老带新专属立减券，可与集赞解锁券叠加使用（同组互斥）',0,'admin',NOW());

UPDATE `gd_coupon_template` SET `play_type` = 2, `stack_group` = 'INVITE_GROUP', `discount_amount` = 10.00 WHERE `id` IN (1, 2);

INSERT INTO `gd_coupon_like` (`template_id`,`owner_member_id`,`share_code`,`liked_count`,`target_count`,`unlocked`,`helper_ids`,`helper_names`,`expire_time`,`create_by`,`create_time`) VALUES
(7,1,'LIKE2026A1',2,3,0,'2,3','苏城小李,秦淮老王',DATE_ADD(NOW(), INTERVAL 7 DAY),'13800000001',DATE_ADD(NOW(), INTERVAL -3600 SECOND));

-- ============================================================================
-- v2.6 合并脚本：把 v2.5 的“商家引流套餐 / 引流核销订单”并入统一的“商家管理”，
-- 把 v2.5 的“集赞领券（助力码）”并入统一的“集赞解锁”活动。
-- 适用：已执行过 P3（储值/集赞/商家/记分/台费）与 migration_v2_5.sql 的库；全量脚本 guandan.sql 末尾已包含本脚本。
-- 原有数据全部迁移，迁移后删除 gd_merchant_item / gd_merchant_order / gd_coupon_like 三张表及其菜单。
-- ============================================================================

-- 1. 商家：表结构扩展
ALTER TABLE `gd_merchant`
  ADD COLUMN `merchant_type` tinyint DEFAULT 1 COMMENT '商家类型：1周边商家 2基地自营' AFTER `category`;
ALTER TABLE `gd_merchant_goods`
  ADD COLUMN `category` tinyint DEFAULT NULL COMMENT '商品分类：1茗茶饮品 2简餐小食 3场地套餐 4竞技周边' AFTER `name`,
  ADD COLUMN `source_item_id` bigint DEFAULT NULL COMMENT '迁移来源(v2.5 商家套餐ID)';
ALTER TABLE `gd_goods_order`
  MODIFY COLUMN `verify_code` varchar(16) DEFAULT NULL COMMENT '核销码',
  ADD COLUMN `discount_amount` decimal(10,2) DEFAULT 0.00 COMMENT '优惠券抵扣' AFTER `amount`,
  ADD COLUMN `pay_amount` decimal(10,2) DEFAULT NULL COMMENT '实付金额' AFTER `discount_amount`,
  ADD COLUMN `coupon_ids` varchar(100) DEFAULT NULL COMMENT '使用的优惠券ID' AFTER `pay_amount`,
  ADD COLUMN `base_id` bigint DEFAULT NULL COMMENT '核销基地(商家所在基地)' AFTER `merchant_id`,
  ADD COLUMN `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  ADD KEY `idx_base` (`base_id`);

UPDATE `gd_goods_order` SET `pay_amount` = `amount` WHERE `pay_amount` IS NULL;
UPDATE `gd_goods_order` o JOIN `gd_merchant` m ON m.`id` = o.`merchant_id` SET o.`base_id` = m.`base_id` WHERE o.`base_id` IS NULL;
UPDATE `gd_merchant_goods` g JOIN `gd_merchant` m ON m.`id` = g.`merchant_id`
   SET g.`category` = CASE m.`category` WHEN 1 THEN 1 WHEN 2 THEN 4 ELSE 4 END WHERE g.`category` IS NULL;

-- 2. 每个上架过 v2.5 套餐的基地生成一个“基地自营”商家（负责人 = 基地负责人，抽成 0）
INSERT INTO `gd_merchant` (`name`,`category`,`merchant_type`,`contact`,`phone`,`city`,`address`,`base_id`,`owner_id`,`commission_rate`,`intro`,`status`,`audit_remark`,`audit_time`,`create_by`,`create_time`)
SELECT CONCAT(b.`name`, '·自营'), 1, 2, b.`contact`, b.`phone`, b.`city`, b.`address`, b.`id`, b.`owner_id`, 0.0,
       '合作基地自营的到店套餐、茶饮与竞技周边，到店出示核销码由基地核销。', 1, 'v2.5 基地引流套餐并入', NOW(), 'system', NOW()
  FROM `gd_base` b
 WHERE EXISTS (SELECT 1 FROM `gd_merchant_item` i WHERE i.`base_id` = b.`id`)
   AND NOT EXISTS (SELECT 1 FROM `gd_merchant` m WHERE m.`base_id` = b.`id` AND m.`merchant_type` = 2);

-- 3. 套餐 → 商家商品（平台已审核）
INSERT INTO `gd_merchant_goods` (`merchant_id`,`name`,`category`,`cover`,`price`,`origin_price`,`stock`,`sold_count`,`valid_days`,`description`,`audit_status`,`audit_remark`,`sort`,`status`,`source_item_id`,`create_by`,`create_time`)
SELECT m.`id`, i.`name`, i.`category`, i.`cover`, i.`sale_price`, i.`origin_price`, i.`stock`, i.`sold_count`, i.`valid_days`, i.`intro`, 1, 'v2.5 套餐迁移', i.`sort`, i.`status`, i.`id`, i.`create_by`, i.`create_time`
  FROM `gd_merchant_item` i JOIN `gd_merchant` m ON m.`base_id` = i.`base_id` AND m.`merchant_type` = 2;

-- 4. 引流核销订单 → 商品订单（状态映射：0待支付 1待核销 2已核销 3已取消 4已退款）
INSERT INTO `gd_goods_order` (`order_no`,`member_id`,`merchant_id`,`base_id`,`goods_id`,`goods_name`,`quantity`,`amount`,`discount_amount`,`pay_amount`,`pay_status`,`pay_channel`,`pay_time`,`transaction_no`,`verify_code`,`verify_status`,`verify_time`,`verify_by`,`expire_time`,`commission_amount`,`refund_reason`,`remark`,`create_by`,`create_time`)
SELECT o.`order_no`, o.`member_id`, g.`merchant_id`, o.`base_id`, g.`id`, o.`item_name`, o.`quantity`, o.`pay_amount`, 0.00, o.`pay_amount`,
       CASE o.`status` WHEN 0 THEN 0 WHEN 3 THEN 2 WHEN 4 THEN 3 ELSE 1 END,
       CASE WHEN o.`status` IN (1,2,4) THEN 1 ELSE NULL END,
       CASE WHEN o.`status` IN (1,2,4) THEN o.`create_time` ELSE NULL END,
       CASE WHEN o.`status` IN (1,2,4) THEN CONCAT('SIM_WX_', o.`order_no`) ELSE NULL END,
       o.`verify_code`,
       CASE o.`status` WHEN 2 THEN 1 WHEN 4 THEN 2 ELSE 0 END,
       o.`verify_time`, o.`verify_by`, o.`expire_time`,
       CASE o.`status` WHEN 2 THEN 0.00 ELSE NULL END,
       CASE o.`status` WHEN 4 THEN o.`remark` ELSE NULL END,
       o.`remark`, o.`create_by`, o.`create_time`
  FROM `gd_merchant_order` o JOIN `gd_merchant_goods` g ON g.`source_item_id` = o.`item_id`;

-- 统一支付流水里的商家订单改为指向新的商品订单
UPDATE `gd_payment_order` p JOIN `gd_goods_order` o ON p.`order_no` = CONCAT('P', o.`order_no`)
   SET p.`biz_id` = o.`id` WHERE p.`biz_type` = 2;
UPDATE `sys_dict_data` SET `dict_label` = '商家商品' WHERE `dict_type` = 'gd_pay_biz_type' AND `dict_value` = '2';

ALTER TABLE `gd_merchant_goods` DROP COLUMN `source_item_id`;
DROP TABLE IF EXISTS `gd_merchant_order`;
DROP TABLE IF EXISTS `gd_merchant_item`;

-- 5. 字典与菜单
INSERT INTO `sys_dict_type` (`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
('商家类型','gd_merchant_type',0,'周边商家 / 基地自营','system',NOW());
INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`) VALUES
('gd_merchant_type','周边商家','1','primary',1,0,'system',NOW()),
('gd_merchant_type','基地自营','2','success',2,0,'system',NOW());
DELETE FROM `sys_dict_data` WHERE `dict_type` = 'gd_merchant_order_status';
DELETE FROM `sys_dict_type` WHERE `dict_type` = 'gd_merchant_order_status';
DELETE rm FROM `sys_role_menu` rm JOIN `sys_menu` m ON m.`id` = rm.`menu_id` WHERE m.`perms` LIKE 'gd:merchantItem:%' OR m.`perms` LIKE 'gd:merchantOrder:%';
DELETE FROM `sys_menu` WHERE `perms` LIKE 'gd:merchantItem:%' OR `perms` LIKE 'gd:merchantOrder:%';

-- 6. 集赞：助力码并入集赞任务
ALTER TABLE `gd_like_task`
  ADD COLUMN `share_code` varchar(16) DEFAULT NULL COMMENT '助力码' AFTER `member_id`,
  ADD UNIQUE KEY `uk_share_code` (`share_code`);
UPDATE `gd_like_task` SET `share_code` = CONCAT('LK', LPAD(`id`, 6, '0')) WHERE `share_code` IS NULL;

-- v2.5“集赞玩法”的券模板 → 集赞解锁活动（目标赞数取模板 like_target）
INSERT INTO `gd_activity` (`name`,`activity_type`,`coupon_template_id`,`per_limit`,`like_target`,`start_time`,`end_time`,`joined_count`,`description`,`sort`,`status`,`create_by`,`create_time`)
SELECT t.`name`, 3, t.`id`, 1, IF(IFNULL(t.`like_target`, 0) > 0, t.`like_target`, 3), NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY),
       (SELECT COUNT(*) FROM `gd_coupon_like` l WHERE l.`template_id` = t.`id`), t.`description`, 20, t.`status`, 'system', NOW()
  FROM `gd_coupon_template` t
 WHERE t.`play_type` = 1
   AND NOT EXISTS (SELECT 1 FROM `gd_activity` a WHERE a.`activity_type` = 3 AND a.`coupon_template_id` = t.`id`);

INSERT INTO `gd_like_task` (`activity_id`,`member_id`,`share_code`,`target`,`liked_count`,`status`,`expire_time`,`unlock_time`,`create_by`,`create_time`)
SELECT (SELECT MIN(a.`id`) FROM `gd_activity` a WHERE a.`activity_type` = 3 AND a.`coupon_template_id` = l.`template_id`),
       l.`owner_member_id`, l.`share_code`, l.`target_count`, l.`liked_count`,
       IF(l.`unlocked` = 1, 1, IF(l.`expire_time` < NOW(), 2, 0)), l.`expire_time`, IF(l.`unlocked` = 1, l.`update_time`, NULL), l.`create_by`, l.`create_time`
  FROM `gd_coupon_like` l;

-- 助力人（helper_ids 逗号分隔，模拟助力的 SIM_ 记录不迁移明细，只保留赞数）
INSERT IGNORE INTO `gd_like_record` (`task_id`,`member_id`,`create_by`,`create_time`)
SELECT t.`id`, CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(l.`helper_ids`, ',', n.`n`), ',', -1) AS UNSIGNED), 'system', l.`create_time`
  FROM `gd_coupon_like` l
  JOIN `gd_like_task` t ON t.`share_code` = l.`share_code`
  JOIN (SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
        UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15 UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20) n
    ON n.`n` <= 1 + LENGTH(l.`helper_ids`) - LENGTH(REPLACE(l.`helper_ids`, ',', ''))
 WHERE IFNULL(l.`helper_ids`, '') <> ''
   AND SUBSTRING_INDEX(SUBSTRING_INDEX(l.`helper_ids`, ',', n.`n`), ',', -1) REGEXP '^[0-9]+$';

DROP TABLE IF EXISTS `gd_coupon_like`;

INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`config_group`,`remark`,`create_by`,`create_time`) VALUES
('集赞模拟助力','gd.like.simulate','true',1,'集赞','true 时发起人可点“模拟牌友助力”由演示会员代为点赞，正式环境请设为 false','system',NOW());

-- ============================================================================
-- v2.7 增量脚本：掼蛋陪打、掼蛋供应商城、个人注册与隐私设置
-- 适用：已执行过 migration_v2_6.sql 的库；全量脚本 guandan.sql 末尾已包含本脚本。
-- 固定编号：菜单 362 起、字典类型 75 起。
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 一、掼蛋陪打
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS `gd_coach_level`;
CREATE TABLE `gd_coach_level` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `level` tinyint NOT NULL COMMENT '等级：1初级 2中级 3高级 4专业级',
  `name` varchar(20) NOT NULL COMMENT '等级名称',
  `price_hour` decimal(10,2) NOT NULL COMMENT '每小时价格(元)',
  `min_hours` int DEFAULT 2 COMMENT '起订小时',
  `max_hours` int DEFAULT 6 COMMENT '单次最多小时',
  `commission_rate` decimal(5,2) DEFAULT 10.00 COMMENT '平台服务费(%)',
  `requirement` varchar(255) DEFAULT NULL COMMENT '等级要求',
  `description` varchar(500) DEFAULT NULL COMMENT '服务说明',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '0启用 1停用',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_level` (`level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='陪打收费标准';

DROP TABLE IF EXISTS `gd_coach`;
CREATE TABLE `gd_coach` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `name` varchar(30) NOT NULL COMMENT '展示名',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `photos` varchar(1000) DEFAULT NULL COMMENT '照片,逗号分隔',
  `gender` tinyint DEFAULT NULL COMMENT '性别',
  `play_years` int DEFAULT NULL COMMENT '掼蛋年限',
  `city` varchar(30) DEFAULT NULL COMMENT '城市',
  `areas` varchar(200) DEFAULT NULL COMMENT '陪打区域,逗号分隔',
  `intro` varchar(500) DEFAULT NULL COMMENT '个人简介',
  `skills` varchar(200) DEFAULT NULL COMMENT '擅长标签,逗号分隔',
  `ability_skill` int DEFAULT NULL COMMENT '能力-牌技(0-100)',
  `ability_coop` int DEFAULT NULL COMMENT '能力-配合(0-100)',
  `ability_teach` int DEFAULT NULL COMMENT '能力-讲解(0-100)',
  `ability_mind` int DEFAULT NULL COMMENT '能力-心态(0-100)',
  `talents` varchar(300) DEFAULT NULL COMMENT '才艺',
  `honors` varchar(1000) DEFAULT NULL COMMENT '战绩荣誉,每行一条',
  `weekdays` varchar(20) DEFAULT '1,2,3,4,5,6,7' COMMENT '可约星期,1-7',
  `time_start` varchar(5) DEFAULT '10:00' COMMENT '每日可约开始',
  `time_end` varchar(5) DEFAULT '22:00' COMMENT '每日可约结束',
  `level` tinyint DEFAULT NULL COMMENT '当前等级(审核确定)',
  `apply_level` tinyint DEFAULT NULL COMMENT '申请等级',
  `status` tinyint DEFAULT 0 COMMENT '0待审核 1接单中 2已驳回 3暂停接单',
  `audit_remark` varchar(255) DEFAULT NULL COMMENT '审核意见',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `rating` decimal(3,1) DEFAULT 5.0 COMMENT '评分',
  `rating_count` int DEFAULT 0 COMMENT '评价数',
  `order_count` int DEFAULT 0 COMMENT '完成单数',
  `recommend` tinyint DEFAULT 0 COMMENT '推荐 1是',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member` (`member_id`),
  KEY `idx_status_level` (`status`,`level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='陪打师';

DROP TABLE IF EXISTS `gd_coach_booking`;
CREATE TABLE `gd_coach_booking` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `booking_no` varchar(40) NOT NULL COMMENT '预约单号',
  `member_id` bigint NOT NULL COMMENT '预约会员',
  `coach_id` bigint NOT NULL COMMENT '陪打师',
  `level` tinyint DEFAULT NULL COMMENT '下单时等级',
  `unit_price` decimal(10,2) NOT NULL COMMENT '单价(元/小时)',
  `book_date` date NOT NULL COMMENT '预约日期',
  `start_time` varchar(5) NOT NULL COMMENT '开始时间 HH:mm',
  `hours` int NOT NULL COMMENT '时长(小时)',
  `area` varchar(50) DEFAULT NULL COMMENT '陪打区域',
  `address` varchar(200) DEFAULT NULL COMMENT '地点',
  `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `amount` decimal(10,2) NOT NULL COMMENT '金额',
  `commission_amount` decimal(10,2) DEFAULT 0.00 COMMENT '平台服务费',
  `pay_channel` tinyint DEFAULT NULL COMMENT '支付方式',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `transaction_no` varchar(64) DEFAULT NULL COMMENT '交易流水',
  `status` tinyint DEFAULT 0 COMMENT '0待支付 1待确认 2已确认 3已完成 4已取消 5已拒绝',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `cancel_reason` varchar(255) DEFAULT NULL COMMENT '取消/拒绝原因',
  `finish_time` datetime DEFAULT NULL COMMENT '完成时间',
  `rating` tinyint DEFAULT NULL COMMENT '评分1-5',
  `review` varchar(300) DEFAULT NULL COMMENT '评价',
  `review_time` datetime DEFAULT NULL COMMENT '评价时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_no` (`booking_no`),
  KEY `idx_coach_date` (`coach_id`,`book_date`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='陪打预约';

INSERT INTO `sys_dict_type` (`id`,`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
(75,'陪打等级','gd_coach_level',0,'初级/中级/高级/专业级','system',NOW()),
(76,'陪打师状态','gd_coach_status',0,'陪打师入驻与接单状态','system',NOW()),
(77,'陪打预约状态','gd_coach_booking_status',0,'陪打预约状态','system',NOW());
INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`) VALUES
('gd_coach_level','初级','1','info',1,0,'system',NOW()),
('gd_coach_level','中级','2','success',2,0,'system',NOW()),
('gd_coach_level','高级','3','warning',3,0,'system',NOW()),
('gd_coach_level','专业级','4','danger',4,0,'system',NOW()),
('gd_coach_status','待审核','0','warning',1,0,'system',NOW()),
('gd_coach_status','接单中','1','success',2,0,'system',NOW()),
('gd_coach_status','已驳回','2','danger',3,0,'system',NOW()),
('gd_coach_status','暂停接单','3','info',4,0,'system',NOW()),
('gd_coach_booking_status','待支付','0','warning',1,0,'system',NOW()),
('gd_coach_booking_status','待确认','1','primary',2,0,'system',NOW()),
('gd_coach_booking_status','已确认','2','success',3,0,'system',NOW()),
('gd_coach_booking_status','已完成','3','info',4,0,'system',NOW()),
('gd_coach_booking_status','已取消','4','info',5,0,'system',NOW()),
('gd_coach_booking_status','已拒绝','5','danger',6,0,'system',NOW()),
('gd_balance_type','陪打消费','9','primary',9,0,'system',NOW()),
('gd_pay_biz_type','陪打预约','4','warning',4,0,'system',NOW());

INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`config_group`,`remark`,`create_by`,`create_time`) VALUES
('陪打取消限制(小时)','gd.coach.cancelHours','2',1,'陪打','陪打师确认后，开始前多少小时内会员不能自行取消','system',NOW()),
('陪打支付超时(分钟)','gd.coach.payMinutes','15',1,'陪打','提交预约后多少分钟内未支付自动取消并释放时段','system',NOW()),
('陪打最少提前(分钟)','gd.coach.advanceMinutes','60',1,'陪打','至少提前多少分钟预约','system',NOW()),
('陪打可预约天数','gd.coach.bookDays','14',1,'陪打','最多可预约未来多少天','system',NOW());

INSERT INTO `sys_menu` (`id`,`parent_id`,`menu_name`,`menu_type`,`path`,`component`,`perms`,`icon`,`sort`,`visible`,`status`,`create_by`,`create_time`) VALUES
(362,67,'陪打师','C','coach','gd/coach/index','gd:coach:list','Avatar',7,0,0,'system',NOW()),
(363,362,'查询','F',NULL,NULL,'gd:coach:query',NULL,1,0,0,'system',NOW()),
(364,362,'新增','F',NULL,NULL,'gd:coach:add',NULL,2,0,0,'system',NOW()),
(365,362,'修改','F',NULL,NULL,'gd:coach:edit',NULL,3,0,0,'system',NOW()),
(366,362,'删除','F',NULL,NULL,'gd:coach:remove',NULL,4,0,0,'system',NOW()),
(367,362,'导出','F',NULL,NULL,'gd:coach:export',NULL,5,0,0,'system',NOW()),
(368,362,'审核','F',NULL,NULL,'gd:coach:audit',NULL,6,0,0,'system',NOW()),
(369,67,'陪打收费标准','C','coachLevel','gd/coachLevel/index','gd:coachLevel:list','PriceTag',8,0,0,'system',NOW()),
(370,369,'查询','F',NULL,NULL,'gd:coachLevel:query',NULL,1,0,0,'system',NOW()),
(371,369,'新增','F',NULL,NULL,'gd:coachLevel:add',NULL,2,0,0,'system',NOW()),
(372,369,'修改','F',NULL,NULL,'gd:coachLevel:edit',NULL,3,0,0,'system',NOW()),
(373,369,'删除','F',NULL,NULL,'gd:coachLevel:remove',NULL,4,0,0,'system',NOW()),
(374,369,'导出','F',NULL,NULL,'gd:coachLevel:export',NULL,5,0,0,'system',NOW()),
(375,67,'陪打预约','C','coachBooking','gd/coachBooking/index','gd:coachBooking:list','Calendar',9,0,0,'system',NOW()),
(376,375,'查询','F',NULL,NULL,'gd:coachBooking:query',NULL,1,0,0,'system',NOW()),
(377,375,'导出','F',NULL,NULL,'gd:coachBooking:export',NULL,2,0,0,'system',NOW()),
(378,375,'取消并退款','F',NULL,NULL,'gd:coachBooking:cancel',NULL,3,0,0,'system',NOW());

-- 运营人员(role=2)全部；客服(role=3)查看、导出与陪打师审核
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
(2,362),(2,363),(2,364),(2,365),(2,366),(2,367),(2,368),(2,369),(2,370),(2,371),(2,372),(2,373),(2,374),(2,375),(2,376),(2,377),(2,378),
(3,362),(3,363),(3,367),(3,368),(3,369),(3,370),(3,374),(3,375),(3,376),(3,377);

INSERT INTO `gd_coach_level` (`level`,`name`,`price_hour`,`min_hours`,`max_hours`,`commission_rate`,`requirement`,`description`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,'初级',68.00,2,6,10.00,'熟悉规则，掼蛋 1 年以上','陪新手熟悉规则、凑局补位，节奏轻松',1,0,'system',NOW()),
(2,'中级',98.00,2,6,10.00,'段位“进阶”以上，参加过积分赛','实战陪练，边打边讲常见牌型与配合',2,0,'system',NOW()),
(3,'高级',158.00,2,6,15.00,'段位“高手”以上，市级赛事前 16','针对性复盘：记牌、算牌、搭档默契训练',3,0,'system',NOW()),
(4,'专业级',288.00,2,4,15.00,'省级赛事前 8 或持证教练/裁判','赛前集训、战术定制，可上门或线上复盘',4,0,'system',NOW());

INSERT INTO `gd_coach` (`id`,`member_id`,`name`,`avatar`,`photos`,`gender`,`play_years`,`city`,`areas`,`intro`,`skills`,`ability_skill`,`ability_coop`,`ability_teach`,`ability_mind`,`talents`,`honors`,`weekdays`,`time_start`,`time_end`,`level`,`apply_level`,`status`,`audit_remark`,`audit_time`,`rating`,`rating_count`,`order_count`,`recommend`,`sort`,`create_by`,`create_time`) VALUES
(1,13,'仙林学霸·林老师','/api/files/seed/coach1.png','/api/files/seed/coachp1.png,/api/files/seed/coachp2.png,/api/files/seed/coachp3.png',2,12,'南京市','仙林,新街口,线上复盘','前江苏省掼蛋队队员，擅长把复杂牌局讲简单。陪打以复盘为主，打完给你一份记牌要点。','记牌,算牌,赛前集训,复盘',96,90,95,92,'古筝十级，牌局间隙可以弹一曲','2025 江苏掼蛋公开赛 亚军\n2024 南京市积分赛 年度总冠军\n省级裁判员证书','1,2,3,4,5,6,7','13:00','22:00',4,4,1,'审核通过',DATE_SUB(NOW(),INTERVAL 60 DAY),4.9,36,58,1,1,'system',DATE_SUB(NOW(),INTERVAL 62 DAY)),
(2,23,'炸弹达人阿炸','/api/files/seed/coach2.png','/api/files/seed/coachp4.png,/api/files/seed/coachp5.png',1,9,'南京市','新街口,秦淮,建邺','出牌果断、敢打敢炸，带你感受进攻型打法。周末档常满，建议提前约。','进攻打法,控牌,残局处理',94,85,82,88,'会说相声，局间活跃气氛','2025 太湖杯 季军\n2024 南京市月度积分赛 冠军 3 次','5,6,7','10:00','23:00',3,3,1,'审核通过',DATE_SUB(NOW(),INTERVAL 50 DAY),4.8,22,31,1,2,'system',DATE_SUB(NOW(),INTERVAL 52 DAY)),
(3,9,'新街口陈哥','/api/files/seed/coach3.png','/api/files/seed/coachp6.png',1,15,'南京市','新街口,鼓楼','老牌友，脾气好，最会带搭档。适合想练配合、准备双人赛的牌友。','搭档配合,双人赛,读牌',88,96,86,95,'业余摄影，可帮拍牌局照片','2024 江苏掼蛋公开赛 双人组 第 5 名\n掼蛋龄 15 年','1,2,3,4,5','18:00','23:00',3,3,1,'审核通过',DATE_SUB(NOW(),INTERVAL 40 DAY),4.9,18,25,0,3,'system',DATE_SUB(NOW(),INTERVAL 42 DAY)),
(4,5,'姑苏雅雅','/api/files/seed/coach4.png','/api/files/seed/coachp7.png,/api/files/seed/coachp8.png',2,6,'苏州市','观前街,园区,线上复盘','耐心细致，专带新手和女生局，从理牌、报牌到基本配合一步步来。','新手教学,理牌,女生局',80,88,94,90,'评弹爱好者','2025 苏州市女子掼蛋邀请赛 冠军','2,4,6,7','14:00','21:00',2,2,1,'审核通过',DATE_SUB(NOW(),INTERVAL 30 DAY),5.0,12,15,1,4,'system',DATE_SUB(NOW(),INTERVAL 31 DAY)),
(5,11,'鼓楼阿杰','/api/files/seed/coach5.png',NULL,1,4,'南京市','鼓楼,玄武','大学生陪打，价格实惠，凑局补位随叫随到。','凑局补位,新手教学',72,80,78,85,'吉他弹唱','2025 南京高校掼蛋联赛 八强','1,2,3,4,5,6,7','10:00','22:00',1,1,1,'审核通过',DATE_SUB(NOW(),INTERVAL 20 DAY),4.7,9,12,0,5,'system',DATE_SUB(NOW(),INTERVAL 21 DAY)),
(6,26,'连对小能手','/api/files/seed/coach6.png',NULL,1,7,'南京市','河西奥体,建邺','连对、钢板组合拆得准，适合想提高组牌能力的牌友。','组牌,连对钢板,中盘计算',86,84,80,83,'魔方速拧','2025 河西奥体基地月赛 冠军 2 次','6,7','09:00','21:00',2,2,1,'审核通过',DATE_SUB(NOW(),INTERVAL 15 DAY),4.8,6,8,0,6,'system',DATE_SUB(NOW(),INTERVAL 16 DAY)),
(7,2,'江南牌王','/api/files/seed/coach7.png','/api/files/seed/coachp9.png',2,8,'南京市','新街口,秦淮','演示账号 13800000002 的陪打主页，可登录体验“陪打工作台”确认和完成预约。','实战陪练,读牌',84,86,85,88,'书法','2025 新街口基地季度赛 亚军','1,2,3,4,5,6,7','10:00','22:00',2,2,1,'审核通过',DATE_SUB(NOW(),INTERVAL 10 DAY),4.6,5,6,0,7,'system',DATE_SUB(NOW(),INTERVAL 11 DAY)),
(8,22,'同花顺子','/api/files/seed/coach8.png',NULL,2,3,'南京市','江宁','刚申请入驻，等待平台审核。','新手教学',70,78,82,80,'烘焙',NULL,'6,7','13:00','20:00',NULL,1,0,NULL,NULL,5.0,0,0,0,8,'system',DATE_SUB(NOW(),INTERVAL 1 DAY));

INSERT INTO `gd_coach_booking` (`booking_no`,`member_id`,`coach_id`,`level`,`unit_price`,`book_date`,`start_time`,`hours`,`area`,`address`,`contact_phone`,`amount`,`commission_amount`,`pay_channel`,`pay_time`,`transaction_no`,`status`,`remark`,`cancel_reason`,`finish_time`,`rating`,`review`,`review_time`,`create_by`,`create_time`) VALUES
('C202611201900000001',1,1,4,288.00,DATE_SUB(CURDATE(),INTERVAL 14 DAY),'19:00',2,'新街口','南京新街口掼蛋竞技馆 A3 桌','13800000001',576.00,86.40,1,DATE_SUB(NOW(),INTERVAL 16 DAY),'MOCKC00001',3,'准备月底公开赛，想练记牌',NULL,DATE_SUB(NOW(),INTERVAL 14 DAY),5,'林老师讲得非常透，打完还给了复盘笔记，记牌思路一下子清楚了。',DATE_SUB(NOW(),INTERVAL 13 DAY),'13800000001',DATE_SUB(NOW(),INTERVAL 16 DAY)),
('C202611281400000002',1,4,2,98.00,DATE_SUB(CURDATE(),INTERVAL 6 DAY),'14:00',2,'线上复盘','线上语音','13800000001',196.00,19.60,4,DATE_SUB(NOW(),INTERVAL 7 DAY),'BALC00002',3,NULL,NULL,DATE_SUB(NOW(),INTERVAL 6 DAY),5,'雅雅老师超有耐心！',DATE_SUB(NOW(),INTERVAL 6 DAY),'13800000001',DATE_SUB(NOW(),INTERVAL 7 DAY)),
('C202612051900000003',1,2,3,158.00,DATE_ADD(CURDATE(),INTERVAL 2 DAY),'19:00',3,'新街口','南京新街口掼蛋竞技馆','13800000001',474.00,71.10,1,DATE_SUB(NOW(),INTERVAL 1 DAY),'MOCKC00003',2,'带两位朋友一起，想体验进攻打法',NULL,NULL,NULL,NULL,NULL,'13800000001',DATE_SUB(NOW(),INTERVAL 1 DAY)),
('C202612051400000004',1,3,3,158.00,DATE_ADD(CURDATE(),INTERVAL 4 DAY),'19:00',2,'鼓楼','鼓楼区湖南路 茶語棋牌','13800000001',316.00,47.40,1,DATE_SUB(NOW(),INTERVAL 3 HOUR),'MOCKC00004',1,'练双人赛配合',NULL,NULL,NULL,NULL,NULL,'13800000001',DATE_SUB(NOW(),INTERVAL 3 HOUR)),
('C202611251000000005',1,5,1,68.00,DATE_SUB(CURDATE(),INTERVAL 9 DAY),'10:00',2,'玄武','玄武湖边茶社',NULL,136.00,13.60,1,DATE_SUB(NOW(),INTERVAL 10 DAY),'MOCKC00005',4,NULL,'临时有事',NULL,NULL,NULL,NULL,'13800000001',DATE_SUB(NOW(),INTERVAL 10 DAY)),
('C202612051500000006',3,7,2,98.00,DATE_ADD(CURDATE(),INTERVAL 1 DAY),'15:00',2,'秦淮','夫子庙 牌友会所',NULL,196.00,19.60,1,DATE_SUB(NOW(),INTERVAL 2 HOUR),'MOCKC00006',1,'新手，想先熟悉规则',NULL,NULL,NULL,NULL,NULL,'13800000003',DATE_SUB(NOW(),INTERVAL 2 HOUR)),
('C202612031900000007',8,7,2,98.00,DATE_SUB(CURDATE(),INTERVAL 1 DAY),'19:00',3,'新街口','南京新街口掼蛋竞技馆 B1 桌',NULL,294.00,29.40,1,DATE_SUB(NOW(),INTERVAL 3 DAY),'MOCKC00007',2,NULL,NULL,NULL,NULL,NULL,NULL,'system',DATE_SUB(NOW(),INTERVAL 3 DAY)),
('C202611221900000008',10,7,2,98.00,DATE_SUB(CURDATE(),INTERVAL 12 DAY),'19:00',2,'新街口','南京新街口掼蛋竞技馆',NULL,196.00,19.60,1,DATE_SUB(NOW(),INTERVAL 13 DAY),'MOCKC00008',3,NULL,NULL,DATE_SUB(NOW(),INTERVAL 12 DAY),4,'牌王读牌很准，就是话少了点。',DATE_SUB(NOW(),INTERVAL 11 DAY),'system',DATE_SUB(NOW(),INTERVAL 13 DAY));

INSERT INTO `gd_payment_order` (`order_no`,`biz_type`,`biz_id`,`biz_title`,`member_id`,`fee_amount`,`discount_amount`,`pay_amount`,`pay_status`,`pay_channel`,`transaction_id`,`pay_time`,`refund_reason`,`refund_time`,`create_by`,`create_time`)
SELECT CONCAT('P',b.booking_no),4,b.id,CONCAT('陪打预约：',c.name,' ',b.book_date,' ',b.start_time,'（',b.hours,'小时）'),b.member_id,b.amount,0,b.amount,
       IF(b.status=4,3,1),b.pay_channel,b.transaction_no,b.pay_time,IF(b.status=4,b.cancel_reason,NULL),IF(b.status=4,b.pay_time,NULL),'system',b.pay_time
FROM gd_coach_booking b JOIN gd_coach c ON c.id=b.coach_id WHERE b.pay_time IS NOT NULL;

-- ---------------------------------------------------------------------------
-- 二、掼蛋供应商城（平台自营）
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS `gd_shop_category`;
CREATE TABLE `gd_shop_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(30) NOT NULL COMMENT '分类名称',
  `icon` varchar(255) DEFAULT NULL COMMENT '图标',
  `description` varchar(100) DEFAULT NULL COMMENT '说明',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '0启用 1停用',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城商品分类';

DROP TABLE IF EXISTS `gd_shop_goods`;
CREATE TABLE `gd_shop_goods` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `category_id` bigint NOT NULL COMMENT '分类',
  `name` varchar(100) NOT NULL COMMENT '商品名称',
  `subtitle` varchar(200) DEFAULT NULL COMMENT '卖点',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面',
  `images` varchar(1000) DEFAULT NULL COMMENT '轮播图,逗号分隔',
  `price` decimal(10,2) DEFAULT 0.00 COMMENT '起售价(规格最低价)',
  `origin_price` decimal(10,2) DEFAULT NULL COMMENT '划线价',
  `stock` int DEFAULT 0 COMMENT '总库存(规格合计)',
  `sold_count` int DEFAULT 0 COMMENT '已售',
  `unit` varchar(10) DEFAULT '件' COMMENT '单位',
  `tag` tinyint DEFAULT 0 COMMENT '标签：0无 1山城掼蛋IP 2新品 3热卖',
  `recommend` tinyint DEFAULT 0 COMMENT '首页推荐 1是',
  `detail` text COMMENT '商品详情',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '0上架 1下架',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_cat` (`category_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城商品';

DROP TABLE IF EXISTS `gd_shop_sku`;
CREATE TABLE `gd_shop_sku` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `goods_id` bigint NOT NULL COMMENT '商品',
  `spec_name` varchar(50) NOT NULL COMMENT '规格名称',
  `price` decimal(10,2) NOT NULL COMMENT '价格',
  `stock` int DEFAULT 0 COMMENT '库存',
  `sold_count` int DEFAULT 0 COMMENT '已售',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城商品规格';

DROP TABLE IF EXISTS `gd_shop_cart`;
CREATE TABLE `gd_shop_cart` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `goods_id` bigint NOT NULL COMMENT '商品',
  `sku_id` bigint NOT NULL COMMENT '规格',
  `quantity` int NOT NULL DEFAULT 1 COMMENT '数量',
  `checked` tinyint DEFAULT 1 COMMENT '是否勾选',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_sku` (`member_id`,`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城购物车';

DROP TABLE IF EXISTS `gd_shop_address`;
CREATE TABLE `gd_shop_address` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员',
  `receiver` varchar(30) NOT NULL COMMENT '收货人',
  `phone` varchar(20) NOT NULL COMMENT '电话',
  `province` varchar(20) DEFAULT NULL COMMENT '省',
  `city` varchar(20) DEFAULT NULL COMMENT '市',
  `district` varchar(20) DEFAULT NULL COMMENT '区',
  `detail` varchar(200) NOT NULL COMMENT '详细地址',
  `is_default` tinyint DEFAULT 0 COMMENT '默认地址',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城收货地址';

DROP TABLE IF EXISTS `gd_shop_order`;
CREATE TABLE `gd_shop_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(40) NOT NULL COMMENT '订单号',
  `member_id` bigint NOT NULL COMMENT '会员',
  `goods_amount` decimal(10,2) NOT NULL COMMENT '商品金额',
  `freight` decimal(10,2) DEFAULT 0.00 COMMENT '运费',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '实付金额',
  `item_count` int DEFAULT 0 COMMENT '件数',
  `goods_summary` varchar(120) DEFAULT NULL COMMENT '商品摘要',
  `receiver` varchar(30) DEFAULT NULL COMMENT '收货人',
  `receiver_phone` varchar(20) DEFAULT NULL COMMENT '收货电话',
  `receiver_address` varchar(255) DEFAULT NULL COMMENT '收货地址',
  `remark` varchar(255) DEFAULT NULL COMMENT '买家留言',
  `status` tinyint DEFAULT 0 COMMENT '0待支付 1待发货 2已发货 3已完成 4已取消 5已退款',
  `pay_channel` tinyint DEFAULT NULL COMMENT '支付方式',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `transaction_no` varchar(64) DEFAULT NULL COMMENT '交易流水',
  `express_company` varchar(30) DEFAULT NULL COMMENT '快递公司',
  `express_no` varchar(40) DEFAULT NULL COMMENT '快递单号',
  `ship_time` datetime DEFAULT NULL COMMENT '发货时间',
  `receive_time` datetime DEFAULT NULL COMMENT '收货时间',
  `cancel_reason` varchar(255) DEFAULT NULL COMMENT '取消/退款原因',
  `refund_time` datetime DEFAULT NULL COMMENT '退款时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_no` (`order_no`),
  KEY `idx_member_status` (`member_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城订单';

DROP TABLE IF EXISTS `gd_shop_order_item`;
CREATE TABLE `gd_shop_order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单',
  `goods_id` bigint NOT NULL COMMENT '商品',
  `sku_id` bigint NOT NULL COMMENT '规格',
  `goods_name` varchar(100) DEFAULT NULL COMMENT '商品名称快照',
  `spec_name` varchar(50) DEFAULT NULL COMMENT '规格快照',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面快照',
  `price` decimal(10,2) NOT NULL COMMENT '单价',
  `quantity` int NOT NULL COMMENT '数量',
  `amount` decimal(10,2) NOT NULL COMMENT '小计',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城订单明细';

DROP TABLE IF EXISTS `gd_shop_logistics`;
CREATE TABLE `gd_shop_logistics` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单',
  `content` varchar(255) NOT NULL COMMENT '物流动态',
  `location` varchar(50) DEFAULT NULL COMMENT '所在地',
  `trace_time` datetime DEFAULT NULL COMMENT '时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商城物流轨迹';

INSERT INTO `sys_dict_type` (`id`,`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
(79,'商城商品标签','gd_shop_tag',0,'山城掼蛋IP/新品/热卖','system',NOW()),
(80,'商城商品状态','gd_shop_goods_status',0,'上架/下架','system',NOW()),
(81,'商城订单状态','gd_shop_order_status',0,'商城订单状态','system',NOW());
INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`) VALUES
('gd_shop_tag','无','0','info',1,0,'system',NOW()),
('gd_shop_tag','山城掼蛋IP','1','danger',2,0,'system',NOW()),
('gd_shop_tag','新品','2','success',3,0,'system',NOW()),
('gd_shop_tag','热卖','3','warning',4,0,'system',NOW()),
('gd_shop_goods_status','上架','0','success',1,0,'system',NOW()),
('gd_shop_goods_status','下架','1','info',2,0,'system',NOW()),
('gd_shop_order_status','待支付','0','warning',1,0,'system',NOW()),
('gd_shop_order_status','待发货','1','primary',2,0,'system',NOW()),
('gd_shop_order_status','已发货','2','success',3,0,'system',NOW()),
('gd_shop_order_status','已完成','3','info',4,0,'system',NOW()),
('gd_shop_order_status','已取消','4','info',5,0,'system',NOW()),
('gd_shop_order_status','已退款','5','danger',6,0,'system',NOW()),
('gd_balance_type','商城消费','10','primary',10,0,'system',NOW()),
('gd_pay_biz_type','供应商城','5','success',5,0,'system',NOW());

INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`config_group`,`remark`,`create_by`,`create_time`) VALUES
('商城运费(元)','gd.shop.freight','10',1,'商城','订单商品金额未达包邮门槛时收取','system',NOW()),
('商城包邮门槛(元)','gd.shop.freeFreight','199',1,'商城','商品金额达到该值免运费','system',NOW()),
('商城支付超时(分钟)','gd.shop.payMinutes','30',1,'商城','下单后多少分钟未支付自动取消并释放库存','system',NOW()),
('商城自动收货(天)','gd.shop.autoReceiveDays','10',1,'商城','发货后多少天未确认收货自动完成','system',NOW());

-- 新增一级目录“供应商城”(sort 8)，系统管理/日志/监控顺延
UPDATE `sys_menu` SET `sort` = `sort` + 1 WHERE `parent_id` = 0 AND `sort` >= 8;
INSERT INTO `sys_menu` (`id`,`parent_id`,`menu_name`,`menu_type`,`path`,`component`,`perms`,`icon`,`sort`,`visible`,`status`,`create_by`,`create_time`) VALUES
(379,0,'供应商城','M','/shop',NULL,NULL,'ShoppingCart',8,0,0,'system',NOW()),
(380,379,'商城商品','C','shopGoods','gd/shopGoods/index','gd:shopGoods:list','Goods',1,0,0,'system',NOW()),
(381,380,'查询','F',NULL,NULL,'gd:shopGoods:query',NULL,1,0,0,'system',NOW()),
(382,380,'新增','F',NULL,NULL,'gd:shopGoods:add',NULL,2,0,0,'system',NOW()),
(383,380,'修改','F',NULL,NULL,'gd:shopGoods:edit',NULL,3,0,0,'system',NOW()),
(384,380,'删除','F',NULL,NULL,'gd:shopGoods:remove',NULL,4,0,0,'system',NOW()),
(385,380,'导出','F',NULL,NULL,'gd:shopGoods:export',NULL,5,0,0,'system',NOW()),
(386,379,'商品分类','C','shopCategory','gd/shopCategory/index','gd:shopCategory:list','Menu',2,0,0,'system',NOW()),
(387,386,'查询','F',NULL,NULL,'gd:shopCategory:query',NULL,1,0,0,'system',NOW()),
(388,386,'新增','F',NULL,NULL,'gd:shopCategory:add',NULL,2,0,0,'system',NOW()),
(389,386,'修改','F',NULL,NULL,'gd:shopCategory:edit',NULL,3,0,0,'system',NOW()),
(390,386,'删除','F',NULL,NULL,'gd:shopCategory:remove',NULL,4,0,0,'system',NOW()),
(391,386,'导出','F',NULL,NULL,'gd:shopCategory:export',NULL,5,0,0,'system',NOW()),
(392,379,'商城订单','C','shopOrder','gd/shopOrder/index','gd:shopOrder:list','List',3,0,0,'system',NOW()),
(393,392,'查询','F',NULL,NULL,'gd:shopOrder:query',NULL,1,0,0,'system',NOW()),
(394,392,'导出','F',NULL,NULL,'gd:shopOrder:export',NULL,2,0,0,'system',NOW()),
(395,392,'发货与物流','F',NULL,NULL,'gd:shopOrder:ship',NULL,3,0,0,'system',NOW()),
(396,392,'退款','F',NULL,NULL,'gd:shopOrder:refund',NULL,4,0,0,'system',NOW());
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
(2,379),(2,380),(2,381),(2,382),(2,383),(2,384),(2,385),(2,386),(2,387),(2,388),(2,389),(2,390),(2,391),(2,392),(2,393),(2,394),(2,395),(2,396),
(3,379),(3,380),(3,381),(3,385),(3,386),(3,387),(3,391),(3,392),(3,393),(3,394);

INSERT INTO `gd_shop_category` (`id`,`name`,`icon`,`description`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,'桌布台面','/api/files/seed/shopc1.png','桌布、台面垫',1,0,'system',NOW()),
(2,'扑克牌','/api/files/seed/shopc2.png','比赛用牌、防水扑克',2,0,'system',NOW()),
(3,'报牌器','/api/files/seed/shopc3.png','语音/翻页报牌器',3,0,'system',NOW()),
(4,'计分器','/api/files/seed/shopc4.png','电子计分、级数翻牌',4,0,'system',NOW()),
(5,'山城掼蛋IP','/api/files/seed/shopc5.png','公仔、帆布包、周边',5,0,'system',NOW()),
(6,'工作服','/api/files/seed/shopc6.png','POLO 衫、裁判马甲',6,0,'system',NOW()),
(7,'海报物料','/api/files/seed/shopc7.png','海报、LOGO、广告贴',7,0,'system',NOW());
INSERT INTO `gd_shop_goods` (`id`,`category_id`,`name`,`subtitle`,`cover`,`images`,`price`,`origin_price`,`stock`,`sold_count`,`unit`,`tag`,`recommend`,`detail`,`sort`,`status`,`create_by`,`create_time`) VALUES
(1,1,'掼蛋专用加厚绒面桌布','比赛同款墨绿绒面，防滑不起球，洗后不变形','/api/files/seed/shop1.png','/api/files/seed/shop1.png',0,99,0,320,'张',0,1,'比赛同款墨绿绒面，防滑不起球，洗后不变形。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',1,0,'system',DATE_SUB(NOW(),INTERVAL 39 DAY)),
(2,1,'硅胶静音防滑台面垫','洗牌出牌静音，桌面不打滑，可折叠收纳','/api/files/seed/shop2.png','/api/files/seed/shop2.png',0,129,0,86,'张',0,0,'洗牌出牌静音，桌面不打滑，可折叠收纳。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',2,0,'system',DATE_SUB(NOW(),INTERVAL 38 DAY)),
(3,2,'掼蛋比赛专用扑克（大字版）','大字号牌面，老人看得清，赛事指定用牌','/api/files/seed/shop3.png','/api/files/seed/shop3.png',0,8,0,1250,'副',3,1,'大字号牌面，老人看得清，赛事指定用牌。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',3,0,'system',DATE_SUB(NOW(),INTERVAL 37 DAY)),
(4,2,'塑料防水扑克','PVC 材质可水洗，手感顺滑耐折','/api/files/seed/shop4.png','/api/files/seed/shop4.png',0,39,0,210,'盒',0,0,'PVC 材质可水洗，手感顺滑耐折。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',4,0,'system',DATE_SUB(NOW(),INTERVAL 36 DAY)),
(5,3,'掼蛋智能报牌器（语音版）','语音播报级数与剩余张数，四人局不再记错','/api/files/seed/shop5.png','/api/files/seed/shop5.png',0,299,0,96,'台',2,1,'语音播报级数与剩余张数，四人局不再记错。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',5,0,'system',DATE_SUB(NOW(),INTERVAL 35 DAY)),
(6,3,'桌面翻页报牌器','手动翻页显示剩牌，无需充电','/api/files/seed/shop6.png','/api/files/seed/shop6.png',0,49,0,40,'只',0,0,'手动翻页显示剩牌，无需充电。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',6,0,'system',DATE_SUB(NOW(),INTERVAL 34 DAY)),
(7,4,'掼蛋电子计分器','双方级数、局数一键记录，比赛结束自动出成绩','/api/files/seed/shop7.png','/api/files/seed/shop7.png',0,169,0,75,'台',0,1,'双方级数、局数一键记录，比赛结束自动出成绩。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',7,0,'system',DATE_SUB(NOW(),INTERVAL 33 DAY)),
(8,4,'级数翻牌计分架','2 到 A 级数翻牌，木质底座','/api/files/seed/shop8.png','/api/files/seed/shop8.png',0,39,0,58,'个',0,0,'2 到 A 级数翻牌，木质底座。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',8,0,'system',DATE_SUB(NOW(),INTERVAL 32 DAY)),
(9,5,'山城掼蛋 IP 公仔','山城掼蛋吉祥物“蛋蛋”，牌桌摆件','/api/files/seed/shop9.png','/api/files/seed/shop9.png',0,99,0,188,'个',1,1,'山城掼蛋吉祥物“蛋蛋”，牌桌摆件。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',9,0,'system',DATE_SUB(NOW(),INTERVAL 31 DAY)),
(10,5,'山城掼蛋 IP 帆布包','装得下牌具和计分器的通勤包','/api/files/seed/shop10.png','/api/files/seed/shop10.png',0,69,0,64,'个',1,0,'装得下牌具和计分器的通勤包。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',10,0,'system',DATE_SUB(NOW(),INTERVAL 30 DAY)),
(11,5,'山城掼蛋 IP 马克杯','“打出精彩 赢在配合”字样，陶瓷大容量','/api/files/seed/shop11.png','/api/files/seed/shop11.png',0,59,0,92,'只',1,0,'“打出精彩 赢在配合”字样，陶瓷大容量。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',11,0,'system',DATE_SUB(NOW(),INTERVAL 29 DAY)),
(12,6,'山城掼蛋工作服（POLO 衫）','门店、赛事工作人员统一着装，可加印门店名','/api/files/seed/shop12.png','/api/files/seed/shop12.png',0,129,0,140,'件',1,1,'门店、赛事工作人员统一着装，可加印门店名。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',12,0,'system',DATE_SUB(NOW(),INTERVAL 28 DAY)),
(13,6,'山城掼蛋裁判马甲','赛事裁判、工作人员专用，反光条设计','/api/files/seed/shop13.png','/api/files/seed/shop13.png',0,99,0,35,'件',1,0,'赛事裁判、工作人员专用，反光条设计。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',13,0,'system',DATE_SUB(NOW(),INTERVAL 27 DAY)),
(14,7,'山城掼蛋赛事海报','门店宣传、赛事预热，高清铜版纸印刷','/api/files/seed/shop14.png','/api/files/seed/shop14.png',0,NULL,0,260,'张',1,0,'门店宣传、赛事预热，高清铜版纸印刷。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',14,0,'system',DATE_SUB(NOW(),INTERVAL 26 DAY)),
(15,7,'山城掼蛋 LOGO 亚克力门牌','合作门店授权标识，含安装配件','/api/files/seed/shop15.png','/api/files/seed/shop15.png',0,NULL,0,22,'块',1,1,'合作门店授权标识，含安装配件。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',15,0,'system',DATE_SUB(NOW(),INTERVAL 25 DAY)),
(16,7,'山城掼蛋广告贴纸','桌角贴、门贴、窗贴，防水耐晒','/api/files/seed/shop16.png','/api/files/seed/shop16.png',0,NULL,0,310,'套',1,0,'桌角贴、门贴、窗贴，防水耐晒。\n\n· 平台自营，正品保障\n· 满 199 元包邮，不满收 10 元运费\n· 未发货可随时取消，全额退款',16,0,'system',DATE_SUB(NOW(),INTERVAL 24 DAY));
INSERT INTO `gd_shop_sku` (`goods_id`,`spec_name`,`price`,`stock`,`sold_count`,`sort`,`create_by`,`create_time`) VALUES
(1,'80×80cm 墨绿',59,120,0,1,'system',NOW()),
(1,'100×100cm 墨绿',79,200,0,2,'system',NOW()),
(1,'100×100cm 酒红',79,80,0,3,'system',NOW()),
(2,'方桌款 90×90cm',89,60,0,1,'system',NOW()),
(2,'圆桌款 直径100cm',99,40,0,2,'system',NOW()),
(3,'单副',6.9,2000,0,1,'system',NOW()),
(3,'10副装',59,500,0,2,'system',NOW()),
(3,'100副整箱',499,40,0,3,'system',NOW()),
(4,'2副装',29,300,0,1,'system',NOW()),
(4,'12副装',158,60,0,2,'system',NOW()),
(5,'标准版',199,80,0,1,'system',NOW()),
(5,'蓝牙计分版',269,50,0,2,'system',NOW()),
(6,'单只',39,200,0,1,'system',NOW()),
(6,'4只装',139,60,0,2,'system',NOW()),
(7,'单台',129,100,0,1,'system',NOW()),
(8,'标准款',29,300,0,1,'system',NOW()),
(9,'小号 15cm',69,150,0,1,'system',NOW()),
(9,'大号 30cm',129,60,0,2,'system',NOW()),
(10,'米白',49,200,0,1,'system',NOW()),
(10,'黑色',49,200,0,2,'system',NOW()),
(11,'单只',39,300,0,1,'system',NOW()),
(11,'对杯',69,100,0,2,'system',NOW()),
(12,'S',89,50,0,1,'system',NOW()),
(12,'M',89,80,0,2,'system',NOW()),
(12,'L',89,80,0,3,'system',NOW()),
(12,'XL',89,60,0,4,'system',NOW()),
(12,'XXL',89,30,0,5,'system',NOW()),
(13,'M',69,40,0,1,'system',NOW()),
(13,'L',69,60,0,2,'system',NOW()),
(13,'XL',69,40,0,3,'system',NOW()),
(14,'A2 单张',15,500,0,1,'system',NOW()),
(14,'A1 单张',25,300,0,2,'system',NOW()),
(14,'6张套装',79,100,0,3,'system',NOW()),
(15,'40×30cm',199,40,0,1,'system',NOW()),
(15,'60×45cm',299,20,0,2,'system',NOW()),
(16,'桌角贴 20张',19,300,0,1,'system',NOW()),
(16,'门贴 2张',29,200,0,2,'system',NOW()),
(16,'门店套装',49,150,0,3,'system',NOW());
UPDATE `gd_shop_goods` g SET g.`price` = (SELECT MIN(s.`price`) FROM `gd_shop_sku` s WHERE s.`goods_id` = g.`id`), g.`stock` = (SELECT SUM(s.`stock`) FROM `gd_shop_sku` s WHERE s.`goods_id` = g.`id`);
INSERT INTO `gd_shop_address` (`member_id`,`receiver`,`phone`,`province`,`city`,`district`,`detail`,`is_default`,`create_by`,`create_time`) VALUES
(1,'张先生','13800000001','江苏省','南京市','秦淮区','中山南路 88 号 新街口掼蛋竞技馆 5 楼前台',1,'13800000001',NOW()),
(1,'张先生','13800000001','江苏省','南京市','鼓楼区','湖南路 1 号 茶語棋牌',0,'13800000001',NOW()),
(2,'江女士','13800000002','江苏省','南京市','建邺区','江东中路 300 号',1,'13800000002',NOW());

INSERT INTO `gd_shop_order` (`id`,`order_no`,`member_id`,`goods_amount`,`freight`,`pay_amount`,`item_count`,`goods_summary`,`receiver`,`receiver_phone`,`receiver_address`,`remark`,`status`,`pay_channel`,`pay_time`,`transaction_no`,`express_company`,`express_no`,`ship_time`,`receive_time`,`create_by`,`create_time`) VALUES
(1,'S202611180930000001',1,216.00,0.00,216.00,4,'掼蛋专用加厚绒面桌布 等 2 种','张先生','13800000001','江苏省南京市秦淮区 中山南路 88 号 新街口掼蛋竞技馆 5 楼前台',NULL,3,1,DATE_SUB(NOW(),INTERVAL 17 DAY),'MOCKS00001','顺丰速运','SF1460238895512',DATE_SUB(NOW(),INTERVAL 16 DAY),DATE_SUB(NOW(),INTERVAL 14 DAY),'13800000001',DATE_SUB(NOW(),INTERVAL 17 DAY)),
(2,'S202612031015000002',1,199.00,0.00,199.00,1,'掼蛋智能报牌器（语音版）','张先生','13800000001','江苏省南京市秦淮区 中山南路 88 号 新街口掼蛋竞技馆 5 楼前台','工作日送达',2,4,DATE_SUB(NOW(),INTERVAL 2 DAY),'BALS00002','中通快递','ZT78812345690',DATE_SUB(NOW(),INTERVAL 1 DAY),NULL,'13800000001',DATE_SUB(NOW(),INTERVAL 2 DAY)),
(3,'S202612051120000003',1,118.00,10.00,128.00,2,'山城掼蛋 IP 公仔 等 2 种','张先生','13800000001','江苏省南京市鼓楼区 湖南路 1 号 茶語棋牌',NULL,1,1,DATE_SUB(NOW(),INTERVAL 5 HOUR),'MOCKS00003',NULL,NULL,NULL,NULL,'13800000001',DATE_SUB(NOW(),INTERVAL 5 HOUR)),
(4,'S202612041600000004',2,445.00,0.00,445.00,5,'山城掼蛋工作服（POLO 衫）','江女士','13800000002','江苏省南京市建邺区 江东中路 300 号','印门店名：江南牌社',1,1,DATE_SUB(NOW(),INTERVAL 20 HOUR),'MOCKS00004',NULL,NULL,NULL,NULL,'13800000002',DATE_SUB(NOW(),INTERVAL 20 HOUR));
INSERT INTO `gd_shop_order_item` (`order_id`,`goods_id`,`sku_id`,`goods_name`,`spec_name`,`cover`,`price`,`quantity`,`amount`,`create_by`,`create_time`)
SELECT 1,s.goods_id,s.id,g.name,s.spec_name,g.cover,s.price,2,s.price*2,'system',NOW() FROM gd_shop_sku s JOIN gd_shop_goods g ON g.id=s.goods_id WHERE s.goods_id=1 AND s.spec_name='100×100cm 墨绿'
UNION ALL SELECT 1,s.goods_id,s.id,g.name,s.spec_name,g.cover,s.price,2,s.price*2,'system',NOW() FROM gd_shop_sku s JOIN gd_shop_goods g ON g.id=s.goods_id WHERE s.goods_id=4 AND s.spec_name='2副装'
UNION ALL SELECT 2,s.goods_id,s.id,g.name,s.spec_name,g.cover,s.price,1,s.price,'system',NOW() FROM gd_shop_sku s JOIN gd_shop_goods g ON g.id=s.goods_id WHERE s.goods_id=5 AND s.spec_name='标准版'
UNION ALL SELECT 3,s.goods_id,s.id,g.name,s.spec_name,g.cover,s.price,1,s.price,'system',NOW() FROM gd_shop_sku s JOIN gd_shop_goods g ON g.id=s.goods_id WHERE s.goods_id=9 AND s.spec_name='小号 15cm'
UNION ALL SELECT 3,s.goods_id,s.id,g.name,s.spec_name,g.cover,s.price,1,s.price,'system',NOW() FROM gd_shop_sku s JOIN gd_shop_goods g ON g.id=s.goods_id WHERE s.goods_id=10 AND s.spec_name='米白'
UNION ALL SELECT 4,s.goods_id,s.id,g.name,s.spec_name,g.cover,s.price,CASE s.spec_name WHEN 'M' THEN 2 WHEN 'L' THEN 2 ELSE 1 END,s.price*CASE s.spec_name WHEN 'M' THEN 2 WHEN 'L' THEN 2 ELSE 1 END,'system',NOW() FROM gd_shop_sku s JOIN gd_shop_goods g ON g.id=s.goods_id WHERE s.goods_id=12 AND s.spec_name IN ('M','L','XL');
INSERT INTO `gd_shop_logistics` (`order_id`,`content`,`location`,`trace_time`,`create_by`,`create_time`) VALUES
(1,'订单已支付，等待仓库发货',NULL,DATE_SUB(NOW(),INTERVAL 17 DAY),'system',NOW()),
(1,'仓库已发货，顺丰速运 运单号 SF1460238895512','南京供应链仓',DATE_SUB(NOW(),INTERVAL 16 DAY),'system',NOW()),
(1,'快件已到达【南京秦淮营业部】','南京市',DATE_SUB(DATE_SUB(NOW(),INTERVAL 15 DAY),INTERVAL 4 HOUR),'system',NOW()),
(1,'快件派送中，派件员 李师傅 139****1234','南京市',DATE_SUB(NOW(),INTERVAL 15 DAY),'system',NOW()),
(1,'已签收，签收人：前台','南京市',DATE_SUB(DATE_SUB(NOW(),INTERVAL 15 DAY),INTERVAL -2 HOUR),'system',NOW()),
(1,'买家已确认收货',NULL,DATE_SUB(NOW(),INTERVAL 14 DAY),'system',NOW()),
(2,'订单已支付，等待仓库发货',NULL,DATE_SUB(NOW(),INTERVAL 2 DAY),'system',NOW()),
(2,'仓库已发货，中通快递 运单号 ZT78812345690','南京供应链仓',DATE_SUB(NOW(),INTERVAL 1 DAY),'system',NOW()),
(2,'快件已从【南京转运中心】发出','南京市',DATE_SUB(NOW(),INTERVAL 10 HOUR),'system',NOW()),
(3,'订单已支付，等待仓库发货',NULL,DATE_SUB(NOW(),INTERVAL 5 HOUR),'system',NOW()),
(4,'订单已支付，等待仓库发货',NULL,DATE_SUB(NOW(),INTERVAL 20 HOUR),'system',NOW());
UPDATE `gd_shop_sku` s JOIN (SELECT sku_id, SUM(quantity) q FROM gd_shop_order_item GROUP BY sku_id) t ON t.sku_id = s.id SET s.sold_count = s.sold_count + t.q;
INSERT INTO `gd_payment_order` (`order_no`,`biz_type`,`biz_id`,`biz_title`,`member_id`,`fee_amount`,`discount_amount`,`pay_amount`,`pay_status`,`pay_channel`,`transaction_id`,`pay_time`,`create_by`,`create_time`)
SELECT CONCAT('P',o.order_no),5,o.id,CONCAT('供应商城：',o.goods_summary),o.member_id,o.pay_amount,0,o.pay_amount,1,o.pay_channel,o.transaction_no,o.pay_time,'system',o.pay_time FROM gd_shop_order o WHERE o.pay_time IS NOT NULL;

-- ---------------------------------------------------------------------------
-- 三、个人注册与隐私设置
-- ---------------------------------------------------------------------------
ALTER TABLE `gd_member`
  ADD COLUMN `privacy_flags` int DEFAULT 1 COMMENT '隐私设置位：1手机号 2战绩 4照片 8基本资料，置位即对他人隐藏' AFTER `remark`,
  ADD COLUMN `register_type` tinyint DEFAULT 1 COMMENT '注册方式：1手机号密码 2短信验证码 3微信手机号 4后台创建' AFTER `privacy_flags`,
  ADD COLUMN `wx_openid` varchar(64) DEFAULT NULL COMMENT '微信 openid（小程序上线后写入）' AFTER `register_type`,
  ADD KEY `idx_openid` (`wx_openid`);
UPDATE `gd_member` SET `privacy_flags` = 1, `register_type` = 1;

INSERT INTO `sys_dict_type` (`id`,`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
(78,'注册方式','gd_register_type',0,'会员注册方式','system',NOW());
INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`) VALUES
('gd_register_type','手机号密码','1','info',1,0,'system',NOW()),
('gd_register_type','短信验证码','2','primary',2,0,'system',NOW()),
('gd_register_type','微信手机号','3','success',3,0,'system',NOW()),
('gd_register_type','后台创建','4','warning',4,0,'system',NOW());

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- 智弈掼蛋竞技平台 v2.8 增量迁移脚本
-- 1. 统一支付中心补齐业务类型字典（牌桌台费/储值充值）与历史流水回填（幂等）
-- 2. 两级代理与分享推广体系（8 张核心表，奖励统一发放掼豆 beans）
-- 3. 历史 gd_invite_record 迁移至 gd_promo_relation（原表只读保留）
-- 4. 菜单合并（隐藏重复的旧邀请记录/裂变数据，新增一级目录“推广管理”及 7 个二级菜单）
-- 5. 短信验证码/微信手机号授权/代理与推广系统参数 + 定时入账任务
-- ============================================================================

SET NAMES utf8mb4;

-- 1. 两级代理与分享推广核心表（8 张）
DROP TABLE IF EXISTS `gd_agent`;
CREATE TABLE `gd_agent` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '关联会员ID',
  `level` tinyint NOT NULL DEFAULT 2 COMMENT '代理层级：1一级城市代理 2二级区县/推广员',
  `parent_agent_id` bigint DEFAULT NULL COMMENT '上级一级代理ID（gd_agent.id）',
  `province` varchar(30) DEFAULT NULL COMMENT '省份',
  `city` varchar(30) NOT NULL COMMENT '城市',
  `district` varchar(30) DEFAULT NULL COMMENT '区县（二级选填，空为不分区推广员）',
  `region_code` varchar(30) DEFAULT NULL COMMENT '区域编码',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0正常 1停用 2已解约',
  `sign_time` datetime DEFAULT NULL COMMENT '开通/签约时间',
  `quit_time` datetime DEFAULT NULL COMMENT '解约时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_id` (`member_id`),
  KEY `idx_level_city` (`level`,`city`,`status`),
  KEY `idx_parent` (`parent_agent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='两级代理档案（封顶两级，无入门费）';

DROP TABLE IF EXISTS `gd_agent_apply`;
CREATE TABLE `gd_agent_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '申请会员ID',
  `real_name` varchar(30) NOT NULL COMMENT '联系人姓名',
  `phone` varchar(20) NOT NULL COMMENT '联系电话',
  `apply_level` tinyint NOT NULL DEFAULT 2 COMMENT '申请层级：1一级城市代理 2二级区县/推广员',
  `province` varchar(30) DEFAULT NULL COMMENT '省份',
  `city` varchar(30) NOT NULL COMMENT '申请城市',
  `district` varchar(30) DEFAULT NULL COMMENT '申请区县（选填）',
  `parent_agent_id` bigint DEFAULT NULL COMMENT '挂靠的一级代理ID（申请二级时）',
  `intro` varchar(500) DEFAULT NULL COMMENT '资源与推广意向说明',
  `l1_status` tinyint NOT NULL DEFAULT 0 COMMENT '一级代理审核：0无需/待审 1已同意 2已拒绝',
  `l1_remark` varchar(200) DEFAULT NULL COMMENT '一级代理意见',
  `audit_status` tinyint NOT NULL DEFAULT 0 COMMENT '平台审核：0待审核 1已通过 2已驳回',
  `audit_remark` varchar(255) DEFAULT NULL COMMENT '平台审核意见',
  `audit_by` varchar(64) DEFAULT NULL COMMENT '审核人',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_member_status` (`member_id`,`audit_status`),
  KEY `idx_parent_l1` (`parent_agent_id`,`l1_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='代理入驻申请';

DROP TABLE IF EXISTS `gd_promo_channel`;
CREATE TABLE `gd_promo_channel` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code` varchar(40) NOT NULL COMMENT '渠道短码（如 promoCode-1）',
  `owner_member_id` bigint NOT NULL COMMENT '归属会员/代理ID',
  `name` varchar(60) NOT NULL COMMENT '渠道名称（如：新街口地推）',
  `scene` varchar(30) DEFAULT 'home' COMMENT '落地场景：home/event/base/activity/shop',
  `target_id` bigint DEFAULT NULL COMMENT '落地业务ID（选填）',
  `visit_count` int DEFAULT 0 COMMENT '打开次数',
  `reg_count` int DEFAULT 0 COMMENT '注册人数',
  `order_count` int DEFAULT 0 COMMENT '首单人数',
  `status` tinyint DEFAULT 0 COMMENT '状态：0启用 1停用',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_owner` (`owner_member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='推广渠道码';

DROP TABLE IF EXISTS `gd_promo_relation`;
CREATE TABLE `gd_promo_relation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '被邀请会员ID（唯一归属）',
  `promoter_id` bigint NOT NULL COMMENT '直属推广人会员ID',
  `agent_l2_id` bigint DEFAULT NULL COMMENT '归属二级代理会员ID',
  `agent_l1_id` bigint DEFAULT NULL COMMENT '归属一级代理会员ID',
  `channel_code` varchar(40) DEFAULT NULL COMMENT '来源渠道码',
  `bind_time` datetime NOT NULL COMMENT '绑定时间',
  `lock_expire` datetime NOT NULL COMMENT '锁客到期时间（默认365天）',
  `bind_source` varchar(20) DEFAULT 'link' COMMENT '绑定来源：link/code/poster/wx/migrate/admin',
  `first_order_done` tinyint DEFAULT 0 COMMENT '是否已完成首单：0否 1是',
  `first_order_time` datetime DEFAULT NULL COMMENT '首单完成时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注/改绑记录',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member` (`member_id`),
  KEY `idx_promoter` (`promoter_id`),
  KEY `idx_l2` (`agent_l2_id`),
  KEY `idx_l1` (`agent_l1_id`),
  KEY `idx_channel` (`channel_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员推广归属关系（两级封顶）';

DROP TABLE IF EXISTS `gd_promo_visit`;
CREATE TABLE `gd_promo_visit` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `promo_code` varchar(30) DEFAULT NULL COMMENT '推广码',
  `channel_code` varchar(40) DEFAULT NULL COMMENT '渠道码',
  `visitor_key` varchar(80) DEFAULT NULL COMMENT '访客标识（匿名ID或会员ID）',
  `event_type` varchar(20) NOT NULL DEFAULT 'open' COMMENT '事件：share/open/register/first_order',
  `ip` varchar(64) DEFAULT NULL COMMENT '访问IP',
  `scene` varchar(30) DEFAULT 'home' COMMENT '落地场景',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_event_time` (`event_type`,`create_time`),
  KEY `idx_promo` (`promo_code`),
  KEY `idx_channel` (`channel_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='推广分享与访问漏斗日志';

DROP TABLE IF EXISTS `gd_promo_rule`;
CREATE TABLE `gd_promo_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `version` varchar(30) NOT NULL COMMENT '规则版本号（如 V2026.1）',
  `name` varchar(80) NOT NULL COMMENT '规则名称',
  `new_user_beans` int NOT NULL DEFAULT 20 COMMENT '新人注册奖励掼豆',
  `member_reg_beans` int NOT NULL DEFAULT 20 COMMENT '普通会员直推注册掼豆',
  `member_first_beans` int NOT NULL DEFAULT 50 COMMENT '普通会员直推首单固定掼豆',
  `member_order_rate` decimal(5,2) NOT NULL DEFAULT 5.00 COMMENT '普通会员直推消费比例(%)',
  `agent_reg_beans` int NOT NULL DEFAULT 30 COMMENT '代理直推注册掼豆',
  `agent_first_beans` int NOT NULL DEFAULT 80 COMMENT '代理直推首单固定掼豆',
  `agent_order_rate` decimal(5,2) NOT NULL DEFAULT 10.00 COMMENT '代理直推消费比例(%)',
  `region_reg_beans` int NOT NULL DEFAULT 5 COMMENT '代理区域注册奖励掼豆',
  `region_first_beans` int NOT NULL DEFAULT 20 COMMENT '代理区域首单固定掼豆',
  `region_order_rate` decimal(5,2) NOT NULL DEFAULT 3.00 COMMENT '代理区域消费比例(%)',
  `settle_days` int NOT NULL DEFAULT 7 COMMENT '消费奖励入账等待天数',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0生效中 1草稿 2已归档',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_version` (`version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='推广奖励规则版本（奖励币种：掼豆）';

DROP TABLE IF EXISTS `gd_promo_reward`;
CREATE TABLE `gd_promo_reward` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `biz_type` tinyint NOT NULL DEFAULT 1 COMMENT '奖励类型：1注册奖励 2首单奖励 3持续消费奖励',
  `order_no` varchar(64) NOT NULL COMMENT '幂等业务单号（注册用 REG_<memberId>）',
  `source_member_id` bigint NOT NULL COMMENT '来源会员ID（被邀请人）',
  `beneficiary_id` bigint NOT NULL COMMENT '受益人会员ID',
  `role_type` tinyint NOT NULL DEFAULT 2 COMMENT '受益角色：1新人本人 2直属会员 3直属代理 4区域代理',
  `rule_version` varchar(30) NOT NULL COMMENT '规则版本',
  `order_amount` decimal(10,2) DEFAULT 0.00 COMMENT '订单实付金额(元)',
  `beans` int NOT NULL DEFAULT 0 COMMENT '奖励掼豆数',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待入账 1已入账 2已冲回',
  `settle_time` datetime DEFAULT NULL COMMENT '预计入账时间',
  `settled_at` datetime DEFAULT NULL COMMENT '实际入账时间',
  `reverse_reason` varchar(255) DEFAULT NULL COMMENT '冲回/取消原因',
  `remark` varchar(255) DEFAULT NULL COMMENT '明细说明',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_ben_biz` (`order_no`,`beneficiary_id`,`biz_type`),
  KEY `idx_ben_status` (`beneficiary_id`,`status`),
  KEY `idx_settle` (`status`,`settle_time`),
  KEY `idx_source` (`source_member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='推广掼豆奖励明细（不可提现）';

DROP TABLE IF EXISTS `gd_promo_risk`;
CREATE TABLE `gd_promo_risk` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint DEFAULT NULL COMMENT '关联会员ID',
  `rule_code` varchar(30) NOT NULL COMMENT '命中规则：SELF_INVITE/CYCLE/IP_BURST/DAILY_CAP/MONTH_CAP/QUICK_REFUND',
  `detail` varchar(300) NOT NULL COMMENT '命中详情',
  `handled` tinyint NOT NULL DEFAULT 0 COMMENT '处理状态：0待处理 1已忽略 2已拦截处置',
  `remark` varchar(255) DEFAULT NULL COMMENT '处置备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_rule_handled` (`rule_code`,`handled`),
  KEY `idx_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='推广风控命中记录';

-- 2. 字典扩展（sys_dict_type 从 82 开始）
INSERT IGNORE INTO `sys_dict_type` (`id`,`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
(82,'代理层级','gd_agent_level',0,'封顶两级代理','system',NOW()),
(83,'代理状态','gd_agent_status',0,'代理账号状态','system',NOW()),
(84,'推广奖励类型','gd_promo_biz_type',0,'注册/首单/消费','system',NOW()),
(85,'推广受益角色','gd_promo_role',0,'新人/直属会员/直属代理/区域代理','system',NOW()),
(86,'推广奖励状态','gd_promo_reward_status',0,'待入账/已入账/已冲回','system',NOW()),
(87,'推广风控规则','gd_promo_risk_code',0,'风控命中编码','system',NOW()),
(88,'风控处理状态','gd_promo_risk_handled',0,'待处理/已忽略/已拦截处置','system',NOW());

INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`) VALUES
('gd_agent_level','一级城市代理','1','danger',1,0,'system',NOW()),
('gd_agent_level','二级区县/推广员','2','primary',2,0,'system',NOW()),
('gd_agent_status','正常','0','success',1,0,'system',NOW()),
('gd_agent_status','已停用','1','warning',2,0,'system',NOW()),
('gd_agent_status','已解约','2','info',3,0,'system',NOW()),
('gd_promo_biz_type','注册奖励','1','primary',1,0,'system',NOW()),
('gd_promo_biz_type','首单奖励','2','warning',2,0,'system',NOW()),
('gd_promo_biz_type','消费奖励','3','success',3,0,'system',NOW()),
('gd_promo_role','新人本人','1','info',1,0,'system',NOW()),
('gd_promo_role','直属会员','2','primary',2,0,'system',NOW()),
('gd_promo_role','直属代理','3','warning',3,0,'system',NOW()),
('gd_promo_role','区域代理','4','danger',4,0,'system',NOW()),
('gd_promo_reward_status','待入账','0','warning',1,0,'system',NOW()),
('gd_promo_reward_status','已入账','1','success',2,0,'system',NOW()),
('gd_promo_reward_status','已冲回','2','info',3,0,'system',NOW()),
('gd_promo_risk_code','自邀拦截','SELF_INVITE','danger',1,0,'system',NOW()),
('gd_promo_risk_code','成环拦截','CYCLE','danger',2,0,'system',NOW()),
('gd_promo_risk_code','同IP高频','IP_BURST','warning',3,0,'system',NOW()),
('gd_promo_risk_code','日注册上限','DAILY_CAP','info',4,0,'system',NOW()),
('gd_promo_risk_code','月奖励上限','MONTH_CAP','info',5,0,'system',NOW()),
('gd_promo_risk_code','快速退款','QUICK_REFUND','warning',6,0,'system',NOW()),
('gd_promo_risk_handled','待处理','0','warning',1,0,'system',NOW()),
('gd_promo_risk_handled','已忽略','1','info',2,0,'system',NOW()),
('gd_promo_risk_handled','已拦截处置','2','success',3,0,'system',NOW()),
('gd_bean_source','推广奖励','6','danger',6,0,'system',NOW()),
('gd_pay_biz_type','牌桌台费','6','info',6,0,'system',NOW()),
('gd_pay_biz_type','储值充值','7','danger',7,0,'system',NOW());

-- 3. 系统参数（短信/微信模拟 + 代理与推广配置）
INSERT IGNORE INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`config_group`,`remark`,`create_by`,`create_time`) VALUES
('短信验证码模拟模式','gd.sms.mock','true',1,'认证','true 时演示环境直接返回 6 位验证码，上线接入短信通道后改为 false','system',NOW()),
('微信手机号模拟授权','gd.wx.login.mock','true',1,'认证','true 时 H5 端支持模拟微信手机号一键授权，小程序上线后对接 wx.login','system',NOW()),
('一级代理城市独家','gd.agent.cityExclusive','1',1,'推广','1=同一城市仅允许 1 位在营一级代理 0=允许多个','system',NOW()),
('自然流量归区域代理','gd.agent.naturalAssign','0',1,'推广','0=不归属不发奖（仅统计） 1=归属同城一级代理','system',NOW()),
('代理退出会员转移方式','gd.agent.quitTransfer','parent',1,'推广','parent=转给上级一级代理 platform=转归平台','system',NOW()),
('推广归因有效天数','gd.promo.attrDays','7',1,'推广','点击分享链接后多少天内注册有效','system',NOW()),
('推广归因模型','gd.promo.attrModel','last',1,'推广','last=最后一次点击生效','system',NOW()),
('推广锁客天数','gd.promo.lockDays','365',1,'推广','绑定后消费奖励有效天数','system',NOW()),
('首单/消费最低门槛(元)','gd.promo.minOrder','10',1,'推广','低于该实付金额的订单不计推广奖励','system',NOW()),
('线下单计入推广','gd.promo.offlineCount','0',1,'推广','0=线下收款不计入 1=计入','system',NOW()),
('会员每日注册奖励上限(人)','gd.promo.member.dailyReg','10',1,'推广','普通会员每日最多获得注册奖励的人数','system',NOW()),
('会员每月推广掼豆上限','gd.promo.member.monthCap','2000',1,'推广','普通会员每月最多获得的推广掼豆','system',NOW()),
('一级代理每月推广掼豆上限','gd.promo.agent.monthCap.l1','30000',1,'推广','一级代理每月最多获得的推广掼豆','system',NOW()),
('二级代理每月推广掼豆上限','gd.promo.agent.monthCap.l2','10000',1,'推广','二级代理每月最多获得的推广掼豆','system',NOW()),
('单笔订单单人奖励上限(豆)','gd.promo.orderCap','200',1,'推广','单笔订单每个受益人最多获得的掼豆数','system',NOW()),
('消费奖励入账天数','gd.promo.settleDays','7',1,'推广','订单支付满 N 天且未退款自动转入掼豆账户','system',NOW());

-- 4. 定时任务：每日 02:15 结算到期推广掼豆奖励
INSERT INTO `sys_job` (`job_name`,`job_group`,`invoke_target`,`cron_expression`,`concurrent`,`status`,`remark`,`create_by`,`create_time`) VALUES
('推广奖励入账',2,'gdTask.settlePromo()','0 15 2 * * ?',0,0,'将满锁定期且未退款的待入账推广掼豆自动发放至会员账户','system',NOW());

-- 5. 菜单（M16 隐藏重复的旧邀请记录/裂变数据，新增一级目录“推广管理” sort 9）
UPDATE `sys_menu` SET `visible` = 1 WHERE `id` IN (174, 178);
UPDATE `sys_menu` SET `sort` = `sort` + 1 WHERE `parent_id` = 0 AND `sort` >= 9;

INSERT INTO `sys_menu` (`id`,`parent_id`,`menu_name`,`menu_type`,`path`,`component`,`perms`,`icon`,`sort`,`visible`,`status`,`create_by`,`create_time`) VALUES
(400,0,'推广管理','M','/promo',NULL,NULL,'Share',9,0,0,'system',NOW()),
(401,400,'代理管理','C','agent','gd/agent/index','gd:agent:list','UserFilled',1,0,0,'system',NOW()),
(402,401,'查询','F',NULL,NULL,'gd:agent:query',NULL,1,0,0,'system',NOW()),
(403,401,'新增','F',NULL,NULL,'gd:agent:add',NULL,2,0,0,'system',NOW()),
(404,401,'修改','F',NULL,NULL,'gd:agent:edit',NULL,3,0,0,'system',NOW()),
(405,401,'解约','F',NULL,NULL,'gd:agent:quit',NULL,4,0,0,'system',NOW()),
(406,401,'导出','F',NULL,NULL,'gd:agent:export',NULL,5,0,0,'system',NOW()),
(407,400,'代理申请','C','agentApply','gd/agentApply/index','gd:agentApply:list','Checked',2,0,0,'system',NOW()),
(408,407,'查询','F',NULL,NULL,'gd:agentApply:query',NULL,1,0,0,'system',NOW()),
(409,407,'审核','F',NULL,NULL,'gd:agentApply:audit',NULL,2,0,0,'system',NOW()),
(410,407,'导出','F',NULL,NULL,'gd:agentApply:export',NULL,3,0,0,'system',NOW()),
(411,400,'推广关系','C','promoRelation','gd/promoRelation/index','gd:promoRelation:list','Connection',3,0,0,'system',NOW()),
(412,411,'查询','F',NULL,NULL,'gd:promoRelation:query',NULL,1,0,0,'system',NOW()),
(413,411,'改绑','F',NULL,NULL,'gd:promoRelation:edit',NULL,2,0,0,'system',NOW()),
(414,411,'导出','F',NULL,NULL,'gd:promoRelation:export',NULL,3,0,0,'system',NOW()),
(415,400,'奖励规则','C','promoRule','gd/promoRule/index','gd:promoRule:list','Setting',4,0,0,'system',NOW()),
(416,415,'查询','F',NULL,NULL,'gd:promoRule:query',NULL,1,0,0,'system',NOW()),
(417,415,'新增','F',NULL,NULL,'gd:promoRule:add',NULL,2,0,0,'system',NOW()),
(418,415,'修改','F',NULL,NULL,'gd:promoRule:edit',NULL,3,0,0,'system',NOW()),
(419,415,'删除','F',NULL,NULL,'gd:promoRule:remove',NULL,4,0,0,'system',NOW()),
(420,400,'奖励记录','C','promoReward','gd/promoReward/index','gd:promoReward:list','Coin',5,0,0,'system',NOW()),
(421,420,'查询','F',NULL,NULL,'gd:promoReward:query',NULL,1,0,0,'system',NOW()),
(422,420,'入账/冲正','F',NULL,NULL,'gd:promoReward:edit',NULL,2,0,0,'system',NOW()),
(423,420,'导出','F',NULL,NULL,'gd:promoReward:export',NULL,3,0,0,'system',NOW()),
(424,400,'推广报表','C','promoReport','gd/promoReport/index','gd:promoReport:list','TrendCharts',6,0,0,'system',NOW()),
(425,400,'风控记录','C','promoRisk','gd/promoRisk/index','gd:promoRisk:list','Warning',7,0,0,'system',NOW()),
(426,425,'查询','F',NULL,NULL,'gd:promoRisk:query',NULL,1,0,0,'system',NOW()),
(427,425,'处置','F',NULL,NULL,'gd:promoRisk:edit',NULL,2,0,0,'system',NOW()),
(428,425,'导出','F',NULL,NULL,'gd:promoRisk:export',NULL,3,0,0,'system',NOW());

INSERT IGNORE INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
(2,400),(2,401),(2,402),(2,403),(2,404),(2,405),(2,406),(2,407),(2,408),(2,409),(2,410),
(2,411),(2,412),(2,413),(2,414),(2,415),(2,416),(2,417),(2,418),(2,419),(2,420),(2,421),(2,422),(2,423),
(2,424),(2,425),(2,426),(2,427),(2,428),
(3,400),(3,401),(3,402),(3,407),(3,408),(3,409),(3,411),(3,412),(3,420),(3,421),(3,424),(3,425),(3,426);

-- 6. 种子数据：规则版本 V2026.1（严格按设计文档 §5.2 默认值）
INSERT INTO `gd_promo_rule` (`id`,`version`,`name`,`new_user_beans`,`member_reg_beans`,`member_first_beans`,`member_order_rate`,`agent_reg_beans`,`agent_first_beans`,`agent_order_rate`,`region_reg_beans`,`region_first_beans`,`region_order_rate`,`settle_days`,`status`,`publish_time`,`remark`,`create_by`,`create_time`) VALUES
(1,'V2026.1','2026标准两级推广规则（掼豆）',20,20,50,5.00,30,80,10.00,5,20,3.00,7,0,DATE_SUB(NOW(),INTERVAL 30 DAY),'每笔注册或消费最多 2 个受益人（直属推广人 + 最近代理），奖励统一发放掼豆（仅可兑券，不可提现）','admin',DATE_SUB(NOW(),INTERVAL 30 DAY));

-- 种子代理：会员1南京一级、会员5苏州一级、会员2南京秦淮区二级（挂靠会员1）
INSERT INTO `gd_agent` (`id`,`member_id`,`level`,`parent_agent_id`,`province`,`city`,`district`,`region_code`,`status`,`sign_time`,`remark`,`create_by`,`create_time`) VALUES
(1,1,1,NULL,'江苏省','南京市',NULL,'320100',0,DATE_SUB(NOW(),INTERVAL 60 DAY),'南京市独家一级城市代理','admin',DATE_SUB(NOW(),INTERVAL 60 DAY)),
(2,5,1,NULL,'江苏省','苏州市',NULL,'320500',0,DATE_SUB(NOW(),INTERVAL 45 DAY),'苏州市独家一级城市代理','admin',DATE_SUB(NOW(),INTERVAL 45 DAY)),
(3,2,2,1,'江苏省','南京市','秦淮区','320104',0,DATE_SUB(NOW(),INTERVAL 35 DAY),'新街口/秦淮区核心二级代理','admin',DATE_SUB(NOW(),INTERVAL 35 DAY));

-- 待审核代理申请（会员7 申请无锡市一级，会员8 申请南京鼓楼区二级）
INSERT INTO `gd_agent_apply` (`member_id`,`real_name`,`phone`,`apply_level`,`province`,`city`,`district`,`parent_agent_id`,`intro`,`l1_status`,`audit_status`,`create_by`,`create_time`) VALUES
(7,'周明远','13800000007',1,'江苏省','无锡市',NULL,NULL,'深耕无锡太湖棋牌社群 5 年，拥有 3 个合作茶社资源，计划每月组织 4 场城市积分赛。',0,0,'13800000007',DATE_SUB(NOW(),INTERVAL 2 DAY)),
(8,'林清扬','13800000008',2,'江苏省','南京市','鼓楼区',1,'鼓楼区高校校友掼蛋社团发起人，申请成为南京一级代理旗下区县推广员。',0,0,'13800000008',DATE_SUB(NOW(),INTERVAL 1 DAY));

-- 推广渠道码
INSERT INTO `gd_promo_channel` (`code`,`owner_member_id`,`name`,`scene`,`target_id`,`visit_count`,`reg_count`,`order_count`,`status`,`create_by`,`create_time`) VALUES
('NJ-XJK01',1,'新街口竞技馆前台立牌','home',NULL,186,12,8,0,'13800000001',DATE_SUB(NOW(),INTERVAL 40 DAY)),
('NJ-EV01',1,'秋季公开赛海报通道','event',1,124,7,5,0,'13800000001',DATE_SUB(NOW(),INTERVAL 20 DAY)),
('NJ-QH01',2,'秦淮牌友社群专链','home',NULL,98,9,4,0,'13800000002',DATE_SUB(NOW(),INTERVAL 25 DAY)),
('SZ-GY01',5,'苏州工业园合作门店','home',NULL,112,8,5,0,'13800000005',DATE_SUB(NOW(),INTERVAL 30 DAY));

-- 迁移历史 gd_invite_record -> gd_promo_relation（原表只读保留）
INSERT IGNORE INTO `gd_promo_relation` (`member_id`,`promoter_id`,`agent_l2_id`,`agent_l1_id`,`channel_code`,`bind_time`,`lock_expire`,`bind_source`,`first_order_done`,`first_order_time`,`remark`,`create_by`,`create_time`)
SELECT ir.invitee_id,
       ir.inviter_id,
       CASE WHEN a.level = 2 THEN ir.inviter_id ELSE NULL END,
       CASE WHEN a.level = 1 THEN ir.inviter_id WHEN a.level = 2 THEN pa.member_id ELSE NULL END,
       CASE ir.inviter_id WHEN 1 THEN 'NJ-XJK01' WHEN 2 THEN 'NJ-QH01' WHEN 5 THEN 'SZ-GY01' ELSE NULL END,
       IFNULL(ir.create_time, NOW()),
       DATE_ADD(IFNULL(ir.create_time, NOW()), INTERVAL 365 DAY),
       'migrate',
       IF(EXISTS(SELECT 1 FROM gd_payment_order po WHERE po.member_id = ir.invitee_id AND po.pay_status = 1 AND po.pay_amount >= 10), 1, 0),
       (SELECT MIN(po.pay_time) FROM gd_payment_order po WHERE po.member_id = ir.invitee_id AND po.pay_status = 1 AND po.pay_amount >= 10),
       '由历史邀请记录迁移',
       'system',
       IFNULL(ir.create_time, NOW())
FROM gd_invite_record ir
LEFT JOIN gd_agent a ON a.member_id = ir.inviter_id AND a.status = 0
LEFT JOIN gd_agent pa ON pa.id = a.parent_agent_id AND pa.status = 0;

-- 漏斗演示访问日志
INSERT INTO `gd_promo_visit` (`promo_code`,`channel_code`,`visitor_key`,`event_type`,`ip`,`scene`,`create_by`,`create_time`) VALUES
('GD000001','NJ-XJK01','v-1001','share','112.4.18.11','home','system',DATE_SUB(NOW(),INTERVAL 10 DAY)),
('GD000001','NJ-XJK01','v-1002','open','112.4.18.21','home','system',DATE_SUB(NOW(),INTERVAL 9 DAY)),
('GD000001','NJ-XJK01','v-1003','open','112.4.18.22','home','system',DATE_SUB(NOW(),INTERVAL 8 DAY)),
('GD000001','NJ-XJK01','m-7','register','112.4.18.22','home','system',DATE_SUB(NOW(),INTERVAL 8 DAY)),
('GD000001','NJ-XJK01','m-7','first_order','112.4.18.22','home','system',DATE_SUB(NOW(),INTERVAL 7 DAY)),
('GD000001','NJ-EV01','v-1004','open','112.4.19.10','event','system',DATE_SUB(NOW(),INTERVAL 5 DAY)),
('GD000001','NJ-EV01','m-8','register','112.4.19.10','event','system',DATE_SUB(NOW(),INTERVAL 5 DAY)),
('GD000002','NJ-QH01','v-2001','open','114.221.1.9','home','system',DATE_SUB(NOW(),INTERVAL 6 DAY)),
('GD000002','NJ-QH01','m-10','register','114.221.1.9','home','system',DATE_SUB(NOW(),INTERVAL 6 DAY)),
('GD000002','NJ-QH01','m-10','first_order','114.221.1.9','home','system',DATE_SUB(NOW(),INTERVAL 4 DAY)),
('GD000005','SZ-GY01','v-5001','open','58.211.3.4','home','system',DATE_SUB(NOW(),INTERVAL 3 DAY)),
('GD000005','SZ-GY01','m-13','register','58.211.3.4','home','system',DATE_SUB(NOW(),INTERVAL 3 DAY));

-- 演示推广奖励明细（含已入账、待入账、已冲回）
INSERT IGNORE INTO `gd_promo_reward` (`biz_type`,`order_no`,`source_member_id`,`beneficiary_id`,`role_type`,`rule_version`,`order_amount`,`beans`,`status`,`settle_time`,`settled_at`,`remark`,`create_by`,`create_time`) VALUES
(1,'REG_7',7,1,3,'V2026.1',0.00,30,1,DATE_SUB(NOW(),INTERVAL 20 DAY),DATE_SUB(NOW(),INTERVAL 20 DAY),'直推新人注册奖励（一级代理）','system',DATE_SUB(NOW(),INTERVAL 20 DAY)),
(1,'REG_8',8,1,3,'V2026.1',0.00,30,1,DATE_SUB(NOW(),INTERVAL 18 DAY),DATE_SUB(NOW(),INTERVAL 18 DAY),'直推新人注册奖励（一级代理）','system',DATE_SUB(NOW(),INTERVAL 18 DAY)),
(1,'REG_10',10,2,3,'V2026.1',0.00,30,1,DATE_SUB(NOW(),INTERVAL 15 DAY),DATE_SUB(NOW(),INTERVAL 15 DAY),'直推新人注册奖励（二级代理）','system',DATE_SUB(NOW(),INTERVAL 15 DAY)),
(1,'REG_10',10,1,4,'V2026.1',0.00,5,1,DATE_SUB(NOW(),INTERVAL 15 DAY),DATE_SUB(NOW(),INTERVAL 15 DAY),'区域代理注册奖励（二级下线注册）','system',DATE_SUB(NOW(),INTERVAL 15 DAY)),
(2,'PC202611221900000008',10,2,3,'V2026.1',196.00,100,1,DATE_SUB(NOW(),INTERVAL 6 DAY),DATE_SUB(NOW(),INTERVAL 6 DAY),'首单奖励：固定80 + 实付196×10%','system',DATE_SUB(NOW(),INTERVAL 13 DAY)),
(2,'PC202611221900000008',10,1,4,'V2026.1',196.00,26,1,DATE_SUB(NOW(),INTERVAL 6 DAY),DATE_SUB(NOW(),INTERVAL 6 DAY),'区域首单奖励：固定20 + 实付196×3%','system',DATE_SUB(NOW(),INTERVAL 13 DAY)),
(2,'PC202612031900000007',8,1,3,'V2026.1',294.00,109,0,DATE_ADD(NOW(),INTERVAL 4 DAY),NULL,'首单奖励（满7天自动入账）：固定80 + 294×10%','system',DATE_SUB(NOW(),INTERVAL 3 DAY)),
(1,'REG_13',13,5,3,'V2026.1',0.00,30,1,DATE_SUB(NOW(),INTERVAL 12 DAY),DATE_SUB(NOW(),INTERVAL 12 DAY),'直推新人注册奖励（苏州一级代理）','system',DATE_SUB(NOW(),INTERVAL 12 DAY)),
(1,'REG_15',15,5,3,'V2026.1',0.00,30,1,DATE_SUB(NOW(),INTERVAL 10 DAY),DATE_SUB(NOW(),INTERVAL 10 DAY),'直推新人注册奖励（苏州一级代理）','system',DATE_SUB(NOW(),INTERVAL 10 DAY));

-- 演示风控命中记录
INSERT INTO `gd_promo_risk` (`member_id`,`rule_code`,`detail`,`handled`,`remark`,`create_by`,`create_time`) VALUES
(12,'SELF_INVITE','尝试使用本人推广码注册/绑定，已自动拦截',2,'系统自动拦截','system',DATE_SUB(NOW(),INTERVAL 4 DAY)),
(16,'IP_BURST','同 IP 114.221.88.12 在 1 小时内发起 4 次推广注册访问，请运营复核',0,NULL,'system',DATE_SUB(NOW(),INTERVAL 1 DAY));

-- 7. 统一支付流水历史回填（会员开卡 biz_type=3、储值充值 biz_type=7，幂等不冲突）
INSERT IGNORE INTO `gd_payment_order` (`order_no`,`biz_type`,`biz_id`,`biz_title`,`member_id`,`fee_amount`,`discount_amount`,`pay_amount`,`pay_status`,`pay_channel`,`transaction_id`,`pay_time`,`create_by`,`create_time`)
SELECT CONCAT('P', o.order_no), 3, o.id, CONCAT('会员开卡：', IFNULL(o.card_name,'会员卡')), o.member_id, o.amount, 0.00, o.amount,
       IF(o.pay_status=3, 3, 1), IFNULL(o.pay_channel,1), CONCAT('BC_', o.order_no), IFNULL(o.pay_time, o.create_time), 'system', IFNULL(o.pay_time, o.create_time)
FROM gd_card_order o WHERE o.pay_status IN (1, 3);

INSERT IGNORE INTO `gd_payment_order` (`order_no`,`biz_type`,`biz_id`,`biz_title`,`member_id`,`fee_amount`,`discount_amount`,`pay_amount`,`pay_status`,`pay_channel`,`transaction_id`,`pay_time`,`refund_reason`,`refund_time`,`create_by`,`create_time`)
SELECT CONCAT('P', o.order_no), 7, o.id, CONCAT('储值充值：', IFNULL(o.plan_name,'余额充值')), o.member_id, o.pay_amount, 0.00, o.pay_amount,
       IF(o.pay_status=3, 3, 1), IFNULL(o.pay_channel,1), CONCAT('BR_', o.order_no), IFNULL(o.pay_time, o.create_time), o.refund_reason, o.refund_time, 'system', IFNULL(o.pay_time, o.create_time)
FROM gd_recharge_order o WHERE o.pay_status IN (1, 3);
