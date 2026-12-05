-- =============================================================================
-- 山城约掼 v3.1.2 幂等增量优化脚本
--   1. 补全重庆 6 家认证基地（IDs 7..12）真实牌桌与独立包间（共 54 张，含两江东方蔚莱旗舰店 20 赛台 + 4 商务包间）
--   2. 补齐 v2.8 Review P1-#13 及论坛/IM 高频查询 10 组复合索引（按列/索引存在性幂等创建）
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 幂等补录重庆 6 家基地牌桌与包间（table_type: 1=标准赛台/大厅, 2=独立包间）
DROP PROCEDURE IF EXISTS sp_v312_seed_cq_tables;
DELIMITER $$
CREATE PROCEDURE sp_v312_seed_cq_tables()
BEGIN
  DECLARE i INT DEFAULT 1;
  DECLARE tname VARCHAR(50);

  -- #7 两江东方蔚莱旗舰店：10张散客赛台(A01-A10) + 10张会员赛台(B01-B10) + 4个独立商务包间
  WHILE i <= 10 DO
    SET tname = CONCAT('A', LPAD(i, 2, '0'), ' 散客赛台');
    IF NOT EXISTS (SELECT 1 FROM gd_base_table WHERE base_id = 7 AND table_name = tname) THEN
      INSERT INTO gd_base_table (base_id, table_name, table_type, capacity, price, status, sort, remark, create_by, create_time)
      VALUES (7, tname, 1, 4, 80.00, 0, i, '散客开放区 · 标准自动洗牌竞技桌（支持拼桌/饭闲局）', 'system', NOW());
    END IF;
    SET tname = CONCAT('B', LPAD(i, 2, '0'), ' 会员赛台');
    IF NOT EXISTS (SELECT 1 FROM gd_base_table WHERE base_id = 7 AND table_name = tname) THEN
      INSERT INTO gd_base_table (base_id, table_name, table_type, capacity, price, status, sort, remark, create_by, create_time)
      VALUES (7, tname, 1, 4, 100.00, 0, 10 + i, '会员专属区 · 配电子计分器与牌具寄存柜', 'system', NOW());
    END IF;
    SET i = i + 1;
  END WHILE;

  INSERT INTO gd_base_table (base_id, table_name, table_type, capacity, price, status, sort, remark, create_by, create_time)
  SELECT 7, 'V1 两江厅（商务包间）', 2, 6, 260.00, 0, 21, '独立静音商务包间 · 含功夫茶具与复盘屏', 'system', NOW()
  WHERE NOT EXISTS (SELECT 1 FROM gd_base_table WHERE base_id = 7 AND table_name = 'V1 两江厅（商务包间）');
  INSERT INTO gd_base_table (base_id, table_name, table_type, capacity, price, status, sort, remark, create_by, create_time)
  SELECT 7, 'V2 蔚莱厅（商务包间）', 2, 6, 260.00, 0, 22, '独立静音商务包间 · 含茶水服务', 'system', NOW()
  WHERE NOT EXISTS (SELECT 1 FROM gd_base_table WHERE base_id = 7 AND table_name = 'V2 蔚莱厅（商务包间）');
  INSERT INTO gd_base_table (base_id, table_name, table_type, capacity, price, status, sort, remark, create_by, create_time)
  SELECT 7, 'V3 山城厅（双桌包间）', 2, 10, 380.00, 0, 23, '高端双桌接待包间 · 适合企业团建/小型定制赛', 'system', NOW()
  WHERE NOT EXISTS (SELECT 1 FROM gd_base_table WHERE base_id = 7 AND table_name = 'V3 山城厅（双桌包间）');
  INSERT INTO gd_base_table (base_id, table_name, table_type, capacity, price, status, sort, remark, create_by, create_time)
  SELECT 7, 'V4 渝州厅（直播复盘间）', 2, 8, 320.00, 0, 24, '含赛事直播机位与教学复盘大屏', 'system', NOW()
  WHERE NOT EXISTS (SELECT 1 FROM gd_base_table WHERE base_id = 7 AND table_name = 'V4 渝州厅（直播复盘间）');

  -- #8~#12 其余 5 家重庆试点基地各 6 张（4 赛台 + 2 包间 = 30 张）
  SET i = 8;
  WHILE i <= 12 DO
    IF NOT EXISTS (SELECT 1 FROM gd_base_table WHERE base_id = i AND table_name = 'A1 标准赛台') THEN
      INSERT INTO gd_base_table (base_id, table_name, table_type, capacity, price, status, sort, remark, create_by, create_time) VALUES
      (i, 'A1 标准赛台', 1, 4, 68.00, 0, 1, '自动洗牌竞技桌', 'system', NOW()),
      (i, 'A2 标准赛台', 1, 4, 68.00, 0, 2, '自动洗牌竞技桌', 'system', NOW()),
      (i, 'A3 标准赛台', 1, 4, 68.00, 0, 3, '自动洗牌竞技桌', 'system', NOW()),
      (i, 'A4 标准赛台', 1, 4, 68.00, 0, 4, '自动洗牌竞技桌', 'system', NOW()),
      (i, 'V1 巴渝包间', 2, 6, 188.00, 0, 5, '独立包间 · 含基础茶水', 'system', NOW()),
      (i, 'V2 嘉陵包间', 2, 8, 228.00, 0, 6, '独立包间 · 适合商务/校友局', 'system', NOW());
    END IF;
    SET i = i + 1;
  END WHILE;
END$$
DELIMITER ;
CALL sp_v312_seed_cq_tables();
DROP PROCEDURE IF EXISTS sp_v312_seed_cq_tables;

-- 2. 幂等创建高频复合索引（同时校验表、首列与索引不存在，防止不同历史库结构报错）
DROP PROCEDURE IF EXISTS sp_v312_add_index;
DELIMITER $$
CREATE PROCEDURE sp_v312_add_index(IN p_tbl VARCHAR(64), IN p_idx VARCHAR(64), IN p_cols VARCHAR(200), IN p_req_col VARCHAR(64))
BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_tbl AND COLUMN_NAME = p_req_col)
     AND NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_tbl AND INDEX_NAME = p_idx) THEN
    SET @ddl = CONCAT('ALTER TABLE `', p_tbl, '` ADD INDEX `', p_idx, '` (', p_cols, ')');
    PREPARE st FROM @ddl;
    EXECUTE st;
    DEALLOCATE PREPARE st;
  END IF;
END$$
DELIMITER ;

CALL sp_v312_add_index('gd_payment_order', 'idx_v312_pay_ctime',       '`create_time`', 'create_time');
CALL sp_v312_add_index('gd_payment_order', 'idx_v312_pay_st_exp',      '`pay_status`, `expire_time`', 'expire_time');
CALL sp_v312_add_index('gd_event_signup',  'idx_v312_ev_pay_no',       '`payment_order_no`', 'payment_order_no');
CALL sp_v312_add_index('gd_shop_order',    'idx_v312_shop_st_ctime',   '`status`, `create_time`', 'create_time');
CALL sp_v312_add_index('gd_shop_order',    'idx_v312_shop_st_ship',    '`status`, `ship_time`', 'ship_time');
CALL sp_v312_add_index('gd_promo_visit',   'idx_v312_pv_type_ip_ct',   '`event_type`, `ip`, `create_time`', 'ip');
CALL sp_v312_add_index('gd_promo_reward',  'idx_v312_pr_ben_st_ct',    '`beneficiary_id`, `status`, `create_time`', 'beneficiary_id');
CALL sp_v312_add_index('gd_member',        'idx_v312_mem_pts_rank',    '`points`, `rank_level`', 'rank_level');
CALL sp_v312_add_index('gd_forum_post',    'idx_v312_fp_feed',         '`zone_id`, `status`, `pin_level`, `is_sunk`, `last_reply_time`', 'last_reply_time');
CALL sp_v312_add_index('gd_im_msg',        'idx_v312_im_conv_seq',     '`conv_id`, `msg_seq`', 'msg_seq');

DROP PROCEDURE IF EXISTS sp_v312_add_index;
