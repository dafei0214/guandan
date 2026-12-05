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
