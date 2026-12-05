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
