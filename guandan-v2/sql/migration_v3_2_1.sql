-- =============================================================================
-- 山城约掼 v3.2.1 幂等增量优化脚本
--   1. 为 v3.2 经营闭环与三套账高频查询补充 9 组复合索引（按列/索引存在性幂等创建）
--   2. 将三套账每日对账（02:05）与约局自动取消/24h复盘（每小时 :20）纳入 sys_job 统一调度与日志审计
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 幂等补充 9 组高频复合索引
DROP PROCEDURE IF EXISTS sp_v321_add_index;
DELIMITER $$
CREATE PROCEDURE sp_v321_add_index(IN p_tbl VARCHAR(64), IN p_idx VARCHAR(64), IN p_cols VARCHAR(200), IN p_req_col VARCHAR(64))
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

CALL sp_v321_add_index('gd_table_session',      'idx_v321_ts_table_st',     '`table_id`, `status`', 'table_id');
CALL sp_v321_add_index('gd_table_session',      'idx_v321_ts_base_st_ct',   '`base_id`, `status`, `create_time`', 'create_time');
CALL sp_v321_add_index('gd_event_split_ledger', 'idx_v321_esl_st_ct',       '`status`, `create_time`', 'create_time');
CALL sp_v321_add_index('gd_silver_ticket_log',  'idx_v321_stl_ct_amt',      '`create_time`, `change_amount`', 'change_amount');
CALL sp_v321_add_index('gd_balance_log',        'idx_v321_bl_ct_amt',       '`create_time`, `change_amount`', 'change_amount');
CALL sp_v321_add_index('gd_payment_order',      'idx_v321_pay_st_ptime',    '`pay_status`, `pay_time`', 'pay_time');
CALL sp_v321_add_index('gd_payment_order',      'idx_v321_pay_st_rtime',    '`pay_status`, `refund_time`', 'refund_time');
CALL sp_v321_add_index('gd_complaint',          'idx_v321_cmp_target_ct',   '`target_type`, `target_id`, `create_time`', 'target_type');
CALL sp_v321_add_index('gd_match',              'idx_v321_match_recap',     '`status`, `recap_sent`, `start_time`', 'recap_sent');

DROP PROCEDURE IF EXISTS sp_v321_add_index;

-- 2. 幂等注册 2 项 v3.2 统一调度任务（可在「系统管理 -> 定时任务」启停/立即执行/查日志）
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, concurrent, status, remark, create_by, create_time)
SELECT '三套账每日对账', 2, 'gdTask.dailyReconcile()', '0 5 2 * * ?', 0, 0,
       '每日 02:05 核对昨日业务应收、支付实收与余额/银票扣款流水，差异超阈值自动标红告警（BP §15.5）', 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'gdTask.dailyReconcile()');

INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, concurrent, status, remark, create_by, create_time)
SELECT '约局自动取消与复盘', 2, 'gdTask.matchLifecycle()', '0 20 * * * ?', 0, 0,
       '每小时检查未达最低成局人数的待开局约局并自动取消推荐邻近局，同时推送赛后 24h 复盘提醒（BP §7.5）', 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'gdTask.matchLifecycle()');
