-- =====================================================================
-- 山城约掼竞技平台 v2.9 增量迁移脚本（100% 幂等，可重复执行）
-- 覆盖：专业办赛规则/检录排重/判罚级数/工作人员分桌/开幕式资源库/
--       现场抽奖大屏/俱乐部评级与三维榜/周边商城10大品类与电子券
-- =====================================================================
SET NAMES utf8mb4;

-- 幂等加列存储过程（执行完毕自动清理）
DROP PROCEDURE IF EXISTS `_gd_add_col`;
DELIMITER $$
CREATE PROCEDURE `_gd_add_col`(IN p_tbl VARCHAR(64), IN p_col VARCHAR(64), IN p_def VARCHAR(500))
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_tbl AND COLUMN_NAME = p_col
  ) THEN
    SET @sql = CONCAT('ALTER TABLE `', p_tbl, '` ADD COLUMN `', p_col, '` ', p_def);
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
  END IF;
END$$
DELIMITER ;

-- 1. 扩展 gd_event（类型标签 + 专业办赛规则 + 安全告知书 + 投屏装修）
CALL _gd_add_col('gd_event', 'event_tag', "tinyint DEFAULT 1 COMMENT '类型标签: 1新手场 2精英赛 3主题赛 4联谊赛 5企业定制'");
CALL _gd_add_col('gd_event', 'deals_per_round', "int DEFAULT 9 COMMENT '每轮副数'");
CALL _gd_add_col('gd_event', 'round_minutes', "int DEFAULT 50 COMMENT '每轮时长(分)'");
CALL _gd_add_col('gd_event', 'avoid_same_unit', "tinyint DEFAULT 0 COMMENT '同单位回避: 0无限制 1首轮不碰 2全程不碰'");
CALL _gd_add_col('gd_event', 'bye_points', "decimal(4,1) DEFAULT 2.0 COMMENT '轮空场分: 2.0 / 1.5 / 1.0'");
CALL _gd_add_col('gd_event', 'bye_count_win', "tinyint DEFAULT 0 COMMENT '轮空算胜轮次: 0否 1是'");
CALL _gd_add_col('gd_event', 'allow_rematch', "tinyint DEFAULT 0 COMMENT '允许再次相遇: 0否 1是'");
CALL _gd_add_col('gd_event', 'rank_factors', "varchar(120) DEFAULT 'point,net,score,opponent,cumul,wins' COMMENT '破同分因子排序'");
CALL _gd_add_col('gd_event', 'team_top_n', "int DEFAULT 2 COMMENT '团体成绩取前N对'");
CALL _gd_add_col('gd_event', 'round_locked', "tinyint DEFAULT 0 COMMENT '当前轮桌次锁定: 0未锁 1已锁'");
CALL _gd_add_col('gd_event', 'safety_notice', "text COMMENT '赛事安全与责任告知书'");
CALL _gd_add_col('gd_event', 'contact_name', "varchar(40) DEFAULT NULL COMMENT '竞赛联系人'");
CALL _gd_add_col('gd_event', 'contact_phone', "varchar(20) DEFAULT NULL COMMENT '竞赛联系手机'");
CALL _gd_add_col('gd_event', 'screen_config', "varchar(1000) DEFAULT NULL COMMENT '大屏装修JSON'");

-- 2. 扩展 gd_event_signup（签到检录 + 单位/领队/固定号/段位ID排重）
CALL _gd_add_col('gd_event_signup', 'checked_in', "tinyint DEFAULT 0 COMMENT '现场签到: 0未签 1已签'");
CALL _gd_add_col('gd_event_signup', 'checkin_time', "datetime DEFAULT NULL COMMENT '签到时间'");
CALL _gd_add_col('gd_event_signup', 'unit_name', "varchar(80) DEFAULT NULL COMMENT '地区/单位'");
CALL _gd_add_col('gd_event_signup', 'leader_name', "varchar(40) DEFAULT NULL COMMENT '领队姓名'");
CALL _gd_add_col('gd_event_signup', 'fixed_no', "varchar(20) DEFAULT NULL COMMENT '固定参赛号'");
CALL _gd_add_col('gd_event_signup', 'health_note', "varchar(120) DEFAULT NULL COMMENT '身体状况备注'");
CALL _gd_add_col('gd_event_signup', 'rank_cert_no', "varchar(40) DEFAULT NULL COMMENT '段位/蛋位ID'");
CALL _gd_add_col('gd_event_signup', 'signed_notice', "tinyint DEFAULT 1 COMMENT '是否已同意安全告知书'");

-- 3. 扩展 gd_event_table（2~A+级数 + 8种状态/判罚 + 奖惩微调 + 单桌锁）
CALL _gd_add_col('gd_event_table', 'level_a', "varchar(8) DEFAULT NULL COMMENT 'A方级数(2~A+)'");
CALL _gd_add_col('gd_event_table', 'level_b', "varchar(8) DEFAULT NULL COMMENT 'B方级数(2~A+)'");
CALL _gd_add_col('gd_event_table', 'penalty_a', "tinyint DEFAULT 0 COMMENT 'A方状态/判罚: 0正常 1判负 2弃权 3犯规 4轮空 5违例 6取消资格 7警告'");
CALL _gd_add_col('gd_event_table', 'penalty_b', "tinyint DEFAULT 0 COMMENT 'B方状态/判罚'");
CALL _gd_add_col('gd_event_table', 'adj_point_a', "decimal(5,1) DEFAULT 0.0 COMMENT 'A方场分奖惩'");
CALL _gd_add_col('gd_event_table', 'adj_point_b', "decimal(5,1) DEFAULT 0.0 COMMENT 'B方场分奖惩'");
CALL _gd_add_col('gd_event_table', 'adj_net_a', "int DEFAULT 0 COMMENT 'A方级差分奖惩'");
CALL _gd_add_col('gd_event_table', 'adj_net_b', "int DEFAULT 0 COMMENT 'B方级差分奖惩'");
CALL _gd_add_col('gd_event_table', 'locked', "tinyint DEFAULT 0 COMMENT '单桌成绩锁定: 0未锁 1已锁'");

-- 4. 扩展 gd_org（S/A/B/C 评级 + 俱乐部等级特权配置）
CALL _gd_add_col('gd_org', 'rating_grade', "varchar(4) DEFAULT 'A' COMMENT '俱乐部评级: S/A/B/C'");
CALL _gd_add_col('gd_org', 'benefit_config', "text COMMENT '会员等级特权与专属福利JSON'");

-- 5. 扩展 gd_shop_goods（实物/核销券/门票双履约 + 掼豆抵扣上限）
CALL _gd_add_col('gd_shop_goods', 'fulfill_type', "tinyint DEFAULT 1 COMMENT '履约类型: 1实物快递 2到店核销券 3赛事电子门票'");
CALL _gd_add_col('gd_shop_goods', 'bean_price', "int DEFAULT 0 COMMENT '支持抵扣/兑换掼豆数(0表示纯现金)'");

DROP PROCEDURE IF EXISTS `_gd_add_col`;

-- 6. 新建 gd_event_worker（赛事工作人员/裁判分桌指派）
CREATE TABLE IF NOT EXISTS `gd_event_worker` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` bigint NOT NULL COMMENT '赛事ID',
  `member_id` bigint DEFAULT NULL COMMENT '关联会员ID(用于H5裁判工作台)',
  `name` varchar(40) NOT NULL COMMENT '姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `work_type` tinyint DEFAULT 1 COMMENT '工作类型: 1裁判 2编排 3其他',
  `city` varchar(40) DEFAULT NULL COMMENT '所在城市',
  `start_table` int DEFAULT 1 COMMENT '负责起始桌号',
  `end_table` int DEFAULT 99 COMMENT '负责结束桌号',
  `sort` int DEFAULT 0 COMMENT '排序',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ew_event` (`event_id`),
  KEY `idx_ew_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事工作人员与裁判分桌';

-- 7. 新建 gd_event_resource（开幕式与现场投屏赛事资源库）
CREATE TABLE IF NOT EXISTS `gd_event_resource` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(80) NOT NULL COMMENT '资源名称',
  `res_type` tinyint DEFAULT 1 COMMENT '资源类型: 1投屏图文 2音频 3视频 4二维码',
  `subtitle` varchar(120) DEFAULT NULL COMMENT '副标题',
  `content` text COMMENT '投屏正文或二维码跳转链接',
  `media_url` varchar(255) DEFAULT NULL COMMENT '图片/音频/视频地址',
  `bg_theme` varchar(20) DEFAULT 'crimson' COMMENT '投屏背景主题: crimson/obsidian/gold',
  `sort` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 0 COMMENT '状态: 0启用 1停用',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='开幕式与现场投屏赛事资源库';

-- 8. 新建 gd_event_lottery_item（现场抽奖奖品池）
CREATE TABLE IF NOT EXISTS `gd_event_lottery_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` bigint NOT NULL COMMENT '赛事ID',
  `title` varchar(60) NOT NULL COMMENT '奖项名称(如一等奖)',
  `prize_name` varchar(100) NOT NULL COMMENT '奖品名称',
  `total_qty` int NOT NULL DEFAULT 1 COMMENT '名额总数',
  `drawn_qty` int NOT NULL DEFAULT 0 COMMENT '已抽数量',
  `pool_scope` tinyint DEFAULT 1 COMMENT '抽奖范围: 1已签到选手 2工作人员 3全部',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_li_event` (`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事现场抽奖奖品池';

-- 9. 新建 gd_event_lottery_log（现场抽奖中奖记录）
CREATE TABLE IF NOT EXISTS `gd_event_lottery_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` bigint NOT NULL COMMENT '赛事ID',
  `item_id` bigint NOT NULL COMMENT '奖项ID',
  `item_title` varchar(60) DEFAULT NULL COMMENT '奖项名',
  `prize_name` varchar(100) DEFAULT NULL COMMENT '奖品名',
  `member_id` bigint DEFAULT NULL COMMENT '会员ID',
  `winner_name` varchar(60) NOT NULL COMMENT '中奖人姓名',
  `winner_phone` varchar(20) DEFAULT NULL COMMENT '脱敏手机号',
  `winner_role` varchar(20) DEFAULT '选手' COMMENT '身份: 选手/工作人员',
  `unit_name` varchar(80) DEFAULT NULL COMMENT '所属单位',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ll_event` (`event_id`),
  KEY `idx_ll_item` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事现场抽奖中奖记录';

-- 10. 预置 v2.9 数据字典（幂等）
INSERT IGNORE INTO `sys_dict_type` (`dict_name`,`dict_type`,`status`,`remark`,`create_by`,`create_time`) VALUES
('赛事类型标签','gd_event_tag',0,'H5赛事分层发现胶囊标签','system',NOW()),
('桌台判罚状态','gd_table_penalty',0,'专业办赛8种异常/判罚状态','system',NOW()),
('工作人员类型','gd_worker_type',0,'赛事现场执裁与编排角色','system',NOW()),
('同单位回避','gd_avoid_unit',0,'瑞士制同单位相碰回避策略','system',NOW()),
('商品履约类型','gd_shop_fulfill',0,'周边商城实物/核销券/门票','system',NOW());

INSERT INTO `sys_dict_data` (`dict_type`,`dict_label`,`dict_value`,`tag_type`,`sort`,`status`,`create_by`,`create_time`)
SELECT t.dict_type, t.dict_label, t.dict_value, t.tag_type, t.sort, 0, 'system', NOW()
FROM (
  SELECT 'gd_event_tag' dict_type, '新手场' dict_label, '1' dict_value, 'success' tag_type, 1 sort UNION ALL
  SELECT 'gd_event_tag', '精英赛', '2', 'danger', 2 UNION ALL
  SELECT 'gd_event_tag', '主题赛', '3', 'primary', 3 UNION ALL
  SELECT 'gd_event_tag', '联谊赛', '4', 'warning', 4 UNION ALL
  SELECT 'gd_event_tag', '企业定制', '5', 'info', 5 UNION ALL
  SELECT 'gd_table_penalty', '正常', '0', 'success', 0 UNION ALL
  SELECT 'gd_table_penalty', '判负', '1', 'danger', 1 UNION ALL
  SELECT 'gd_table_penalty', '弃权', '2', 'warning', 2 UNION ALL
  SELECT 'gd_table_penalty', '犯规', '3', 'danger', 3 UNION ALL
  SELECT 'gd_table_penalty', '轮空', '4', 'info', 4 UNION ALL
  SELECT 'gd_table_penalty', '违例', '5', 'warning', 5 UNION ALL
  SELECT 'gd_table_penalty', '取消资格', '6', 'danger', 6 UNION ALL
  SELECT 'gd_table_penalty', '警告', '7', 'warning', 7 UNION ALL
  SELECT 'gd_worker_type', '裁判', '1', 'danger', 1 UNION ALL
  SELECT 'gd_worker_type', '编排', '2', 'primary', 2 UNION ALL
  SELECT 'gd_worker_type', '其他', '3', 'info', 3 UNION ALL
  SELECT 'gd_avoid_unit', '无限制', '0', 'info', 0 UNION ALL
  SELECT 'gd_avoid_unit', '首轮同单位不碰', '1', 'warning', 1 UNION ALL
  SELECT 'gd_avoid_unit', '全程同单位回避', '2', 'success', 2 UNION ALL
  SELECT 'gd_shop_fulfill', '实物快递', '1', 'primary', 1 UNION ALL
  SELECT 'gd_shop_fulfill', '到店核销券', '2', 'warning', 2 UNION ALL
  SELECT 'gd_shop_fulfill', '赛事电子门票', '3', 'danger', 3
) t
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_dict_data` d WHERE d.dict_type = t.dict_type AND d.dict_value = t.dict_value
);

-- 11. 预置 v2.9 系统参数（幂等）
INSERT IGNORE INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`config_group`,`remark`,`create_by`,`create_time`) VALUES
('邀友横幅奖励掼豆','gd.promo.inviteBannerBeans','100',0,'推广','显示在H5「我的」页邀友横幅上的最高可领掼豆数','system',NOW()),
('商城掼豆抵扣汇率(豆/元)','gd.shop.beanRate','10',0,'商城','1元人民币对应抵扣的掼豆数（仅不可提现积分兑换）','system',NOW());

-- 12. 预置后台菜单：赛事课程(99) -> 开幕式资源(430)
INSERT IGNORE INTO `sys_menu` (`id`,`parent_id`,`menu_name`,`menu_type`,`path`,`component`,`perms`,`icon`,`sort`,`visible`,`status`,`create_by`,`create_time`) VALUES
(430,99,'开幕式资源','C','eventResource','gd/eventResource/index','gd:eventResource:list','VideoPlay',10,0,0,'system',NOW()),
(431,430,'资源新增','F',NULL,NULL,'gd:eventResource:add',NULL,1,0,0,'system',NOW()),
(432,430,'资源修改','F',NULL,NULL,'gd:eventResource:edit',NULL,2,0,0,'system',NOW()),
(433,430,'资源删除','F',NULL,NULL,'gd:eventResource:remove',NULL,3,0,0,'system',NOW()),
(434,430,'资源查询','F',NULL,NULL,'gd:eventResource:query',NULL,4,0,0,'system',NOW());

INSERT IGNORE INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
(1,430),(1,431),(1,432),(1,433),(1,434),
(2,430),(2,431),(2,432),(2,433),(2,434);

-- 13. 刷新演示数据（赛事标签/安全告知书/检录/单位）
UPDATE `gd_event` SET
  `event_tag` = CASE `id` WHEN 1 THEN 2 WHEN 2 THEN 1 WHEN 3 THEN 4 WHEN 4 THEN 2 WHEN 5 THEN 3 ELSE 1 END,
  `deals_per_round` = COALESCE(`deals_per_round`, 9),
  `round_minutes` = COALESCE(`round_minutes`, 50),
  `contact_name` = COALESCE(`contact_name`, '张裁判长'),
  `contact_phone` = COALESCE(`contact_phone`, '13800000001'),
  `safety_notice` = COALESCE(`safety_notice`, '《山城约掼赛事通用安全与责任告知书》\n1. 本赛事为纯绿色智力竞技活动，严禁任何形式的赌博、筹码交易及现金彩头。\n2. 参赛选手须自愿报名，确认自身身体健康状况适合参加静坐脑力竞赛；如患有心脑血管等基础疾病请谨慎参赛。\n3. 赛事组织方默认不统一购买个人意外险，建议选手按需自行投保；往返赛场途中请注意交通安全。\n4. 比赛期间请服从裁判判罚，尊重搭档与对手，文明竞技，严禁作弊、私自通牌或扰乱赛场秩序。')
WHERE `id` IN (1,2,3,4,5);

UPDATE `gd_event_signup` SET
  `unit_name` = CASE (`member_id` % 4) WHEN 0 THEN '渝中约掼战队' WHEN 1 THEN '江北观音桥队' WHEN 2 THEN '南岸弹子石队' ELSE '两江新区代表队' END,
  `fixed_no` = COALESCE(`fixed_no`, CONCAT('SC', LPAD(`id`, 3, '0'))),
  `rank_cert_no` = COALESCE(`rank_cert_no`, CONCAT('DW2026', LPAD(`member_id`, 4, '0'))),
  `checked_in` = CASE WHEN `event_id` = 5 AND (`id` % 5 <> 0) THEN 1 ELSE `checked_in` END,
  `checkin_time` = CASE WHEN `event_id` = 5 AND (`id` % 5 <> 0) AND `checkin_time` IS NULL THEN NOW() ELSE `checkin_time` END
WHERE `unit_name` IS NULL;

UPDATE `gd_org` SET
  `rating_grade` = CASE `id` WHEN 1 THEN 'S' WHEN 2 THEN 'A' WHEN 3 THEN 'B' ELSE 'A' END,
  `benefit_config` = COALESCE(`benefit_config`, '[{"level":"新手-白银","title":"常规茶水8折","desc":"到店约局免首小时茶位费"},{"level":"黄金-铂金","title":"月赛优先席位","desc":"俱乐部月度积分赛提前24h锁定名额"},{"level":"钻石-宗师","title":"专属荣耀礼遇","desc":"免费获赠季度定制牌具与免费带队特权"}]')
WHERE `benefit_config` IS NULL;

-- 14. 预置工作人员分桌（让主测试号 13800000001 与 13800000002 可直接体验 H5 裁判手机工作台）
INSERT INTO `gd_event_worker` (`event_id`,`member_id`,`name`,`phone`,`work_type`,`city`,`start_table`,`end_table`,`sort`,`remark`,`create_by`)
SELECT x.event_id, x.member_id, x.name, x.phone, x.work_type, x.city, x.start_table, x.end_table, x.sort, x.remark, 'system'
FROM (
  SELECT 5 event_id, 1 member_id, '张馆长(主裁)' name, '13800000001' phone, 1 work_type, '重庆市' city, 1 start_table, 20 end_table, 1 sort, '全程主裁判' remark UNION ALL
  SELECT 5, 2, '江南牌王(边裁)', '13800000002', 1, '重庆市', 1, 10, 2, '负责1-10号桌巡查' UNION ALL
  SELECT 1, 1, '张馆长(主裁)', '13800000001', 1, '重庆市', 1, 30, 1, '公开赛裁判长' UNION ALL
  SELECT 2, 1, '张馆长(编排)', '13800000001', 2, '重庆市', 1, 16, 1, '月度赛编排长'
) x
WHERE NOT EXISTS (
  SELECT 1 FROM `gd_event_worker` w WHERE w.event_id = x.event_id AND w.member_id = x.member_id
);

-- 15. 预置 8 条开幕式赛事资源（幂等）
INSERT INTO `gd_event_resource` (`name`,`res_type`,`subtitle`,`content`,`media_url`,`bg_theme`,`sort`,`status`,`create_by`)
SELECT r.name, r.res_type, r.subtitle, r.content, r.media_url, r.bg_theme, r.sort, 0, 'system'
FROM (
  SELECT '中华人民共和国国旗' name, 1 res_type, '全体起立 · 肃立注目' subtitle, '五星红旗迎风飘扬\n全体运动员、裁判员、工作人员请起立，行注目礼！' content, NULL media_url, 'crimson' bg_theme, 1 sort UNION ALL
  SELECT '奏唱中华人民共和国国歌', 2, '《义勇军进行曲》 · 开幕式仪式', '起来！不愿做奴隶的人们！\n把我们的血肉，筑成我们新的长城！\n（现场可外接音频文件 URL 直接播放）', NULL, 'crimson', 2 UNION ALL
  SELECT '运动员代表宣誓词', 1, 'ATHLETE OATH · 公平竞技', '我代表全体参赛运动员庄严宣誓：\n严格遵守竞赛规则，服从裁判判罚，尊重对手、尊重搭档；\n坚持绿色健康智力竞技理念，绝不作弊、绝不通牌，\n以饱满的热情赛出风格、赛出水平！', NULL, 'obsidian', 3 UNION ALL
  SELECT '裁判员代表宣誓词', 1, 'REFEREE OATH · 公正执裁', '我代表全体裁判员庄严宣誓：\n坚决服从组委会领导，严格执行现代竞技掼蛋竞赛规则，\n严肃认真、公正准确、秉公执裁、不徇私情，\n圆满完成本次赛事各项执裁任务！', NULL, 'obsidian', 4 UNION ALL
  SELECT '现代竞技掼蛋竞赛规则要点', 1, 'COMPETITION RULES · V2026.1', '1. 采用国家体育总局审定竞技掼蛋规则，每轮规定 9 副或限时 50 分钟。\n2. 计分：双上 6:0、头游+三游 5:1、头游+末游 4:2；场分胜 2 / 平 1 / 负 0。\n3. 排名依次比较：总积分 → 级差分 → 升级数 → 对手分 → 累计分 → 胜轮次。\n4. 严禁私下传递牌情暗号，违者视情节予以警告、判罚或取消资格。', NULL, 'obsidian', 5 UNION ALL
  SELECT '自愿参赛安全承诺书', 1, 'SAFETY COMMITMENT', '本人自愿参加本次山城约掼智力竞技赛事，已充分知悉并同意：\n· 本赛事为纯积分段位竞技，无任何涉赌及现金彩头；\n· 本人身体健康状况良好，具备独立参赛能力；\n· 遵守赛场安全秩序，保管好随身财物，文明观赛参赛。', NULL, 'gold', 6 UNION ALL
  SELECT '山城约掼报名平台二维码', 4, '微信/浏览器扫码 · 查对阵 · 看榜单', '/h5/#/event', '/api/files/seed/logo.png', 'crimson', 7 UNION ALL
  SELECT '山城约掼周边商城二维码', 4, '赛事门票 · 牌具桌布 · 掼豆兑好礼', '/h5/#/shop', '/api/files/seed/logo.png', 'gold', 8
) r
WHERE NOT EXISTS (SELECT 1 FROM `gd_event_resource` e WHERE e.name = r.name);

-- 16. 预置现场抽奖奖品（赛事 #5，幂等）
INSERT INTO `gd_event_lottery_item` (`event_id`,`title`,`prize_name`,`total_qty`,`drawn_qty`,`pool_scope`,`sort`,`create_by`)
SELECT l.event_id, l.title, l.prize_name, l.total_qty, 0, l.pool_scope, l.sort, 'system'
FROM (
  SELECT 5 event_id, '一等奖' title, '山城约掼智能语音报牌器（价值 ¥199）' prize_name, 1 total_qty, 1 pool_scope, 1 sort UNION ALL
  SELECT 5, '二等奖', '竞技专用加厚静音绒面桌布（价值 ¥89）', 2, 1, 2 UNION ALL
  SELECT 5, '三等奖', '山城约掼 IP 联名大字比赛扑克礼盒', 5, 3, 3
) l
WHERE NOT EXISTS (SELECT 1 FROM `gd_event_lottery_item` i WHERE i.event_id = l.event_id AND i.title = l.title);

-- 17. 拓展周边商城分类（对齐 10+ 本地生活与赛事品类）及 3 款电子券/门票演示商品
UPDATE `gd_shop_category` SET `name` = '山城约掼IP' WHERE `name` = '山城掼蛋IP';
INSERT INTO `gd_shop_category` (`name`,`icon`,`description`,`sort`,`status`,`create_by`,`create_time`)
SELECT c.name, c.icon, c.description, c.sort, 0, 'system', NOW()
FROM (
  SELECT '赛事门票' name, 'coupon-o' icon, '官方赛事参赛/观赛电子门票' description, 0 sort UNION ALL
  SELECT '美食套餐', 'hot-o', '合作门店双人餐与茶歇套餐券', 8 UNION ALL
  SELECT '休闲娱乐', 'smile-o', '棋牌生活馆通用入场体验券', 9 UNION ALL
  SELECT '酒水饮料', 'gift-o', '精品茶礼、咖啡与功能饮品', 10 UNION ALL
  SELECT '礼盒礼品', 'diamond-o', '高端伴手礼、富硒鲜果与茶礼盒', 11
) c
WHERE NOT EXISTS (SELECT 1 FROM `gd_shop_category` sc WHERE sc.name = c.name);

-- 刷新部分商品的掼豆可抵扣额度
UPDATE `gd_shop_goods` SET `bean_price` = GREATEST(20, FLOOR(`price` * 2)) WHERE `bean_price` = 0 AND `id` <= 16;

-- 插入 3 款虚拟电子核销券/门票演示商品（含 SKU）
INSERT INTO `gd_shop_goods` (`category_id`,`name`,`subtitle`,`cover`,`images`,`price`,`origin_price`,`stock`,`sold_count`,`unit`,`tag`,`recommend`,`fulfill_type`,`bean_price`,`detail`,`sort`,`status`,`create_by`,`create_time`)
SELECT sc.id, '山城约掼文化生活馆通用入场体验券', '全市认证基地通用 · 到店扫码核销免茶位费', '/api/files/seed/base1.png', '/api/files/seed/base1.png', 20.00, 48.00, 200, 128, '张', 1, 1, 2, 100,
       '山城约掼官方认证基地通用入场体验券。\n· 下单免填收货地址，支付后生成电子核销码\n· 有效期 30 天，支持随时未核销全额退\n· 支持使用最高 100 掼豆抵扣（纯积分权益）', 1, 1, 'system', NOW()
FROM `gd_shop_category` sc WHERE sc.name = '休闲娱乐'
  AND NOT EXISTS (SELECT 1 FROM `gd_shop_goods` g WHERE g.name = '山城约掼文化生活馆通用入场体验券') LIMIT 1;

INSERT INTO `gd_shop_goods` (`category_id`,`name`,`subtitle`,`cover`,`images`,`price`,`origin_price`,`stock`,`sold_count`,`unit`,`tag`,`recommend`,`fulfill_type`,`bean_price`,`detail`,`sort`,`status`,`create_by`,`create_time`)
SELECT sc.id, '2026 山城公开赛电子参赛通行券', '官方积分认证赛 · 含伴手礼与茶水', '/api/files/seed/event1.png', '/api/files/seed/event1.png', 38.00, 68.00, 120, 86, '张', 1, 1, 3, 150,
       '官方认证赛事电子通行门票，支持赛场扫码检录签到，附赠选手矿泉水与赛事定制记分卡。', 2, 1, 'system', NOW()
FROM `gd_shop_category` sc WHERE sc.name = '赛事门票'
  AND NOT EXISTS (SELECT 1 FROM `gd_shop_goods` g WHERE g.name = '2026 山城公开赛电子参赛通行券') LIMIT 1;

INSERT INTO `gd_shop_goods` (`category_id`,`name`,`subtitle`,`cover`,`images`,`price`,`origin_price`,`stock`,`sold_count`,`unit`,`tag`,`recommend`,`fulfill_type`,`bean_price`,`detail`,`sort`,`status`,`create_by`,`create_time`)
SELECT sc.id, '牌友双人竞技茶歇美食套餐券', '含功夫热茶一壶 + 精选双人简餐 + 坚果小食', '/api/files/seed/base2.png', '/api/files/seed/base2.png', 65.00, 118.00, 80, 54, '份', 0, 1, 2, 200,
       '约局打牌能量补给双人餐，可直送牌桌，到店出示电子核销码即可享用。', 3, 1, 'system', NOW()
FROM `gd_shop_category` sc WHERE sc.name = '美食套餐'
  AND NOT EXISTS (SELECT 1 FROM `gd_shop_goods` g WHERE g.name = '牌友双人竞技茶歇美食套餐券') LIMIT 1;

-- 为新增的 3 款虚拟商品补充默认 SKU（幂等）
INSERT INTO `gd_shop_sku` (`goods_id`,`spec_name`,`price`,`stock`,`sold_count`,`sort`,`create_by`,`create_time`)
SELECT g.id, '标准电子券', g.price, g.stock, g.sold_count, 1, 'system', NOW()
FROM `gd_shop_goods` g
WHERE g.fulfill_type IN (2, 3)
  AND NOT EXISTS (SELECT 1 FROM `gd_shop_sku` s WHERE s.goods_id = g.id);
