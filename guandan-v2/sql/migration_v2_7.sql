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
