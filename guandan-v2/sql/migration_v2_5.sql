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
