-- =============================================================================
-- 山城约掼 v3.2 幂等增量迁移脚本
-- 对应《重庆山城约掼商业计划书（2027—2029）》2027 Q1 核心经营与“三套账”风控：
--   1. gd_vip_plan / gd_member_vip（5 档平台年费会员 + 2,000 豆抵 1 月掼友卡）
--   2. gd_table_session / gd_silver_ticket_log / gd_invoice_apply（门店开台/点茶/银票/电子发票）
--   3. gd_event_split_ledger（赛事报名费 25%×4 订单级四向自动分账只读台账）
--   4. gd_daily_reconcile / gd_store_assessment（三套账日结对账 >0.1% 告警 + 门店 4 项月度考核）
--   5. gd_complaint（投诉 24h SLA 与封号 7 日申诉闭环）
--   6. gd_match 扩展饭闲局/费用方式/GB-GP 18级区间/最低成局/24h复盘标记
--   7. gd_member 扩展 silver_balance（银票预付余额）/ vip_plan_code / vip_expire_time
--   8. sys_role 补齐城市运营/裁判/教练导师/财务 4 角色（完整覆盖 BP 表 19 全部 7 岗）
--   9. 新增 6 组字典 / 6 项参数 / 31 条菜单权限（IDs 497..527）+ 示范数据
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 五档平台年费会员方案（BP 表 5）
CREATE TABLE IF NOT EXISTS gd_vip_plan (
  id                 BIGINT        NOT NULL AUTO_INCREMENT,
  plan_code          VARCHAR(24)   NOT NULL COMMENT 'FREE/LITE/FRIEND/VIP/BLACK',
  plan_name          VARCHAR(50)   NOT NULL COMMENT '档位名称',
  tier_level         INT           NOT NULL DEFAULT 0 COMMENT '档位序号 0..4',
  annual_price       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '年费(元)',
  valid_days         INT           NOT NULL DEFAULT 365 COMMENT '有效天数(0=长期)',
  event_discount     INT           NOT NULL DEFAULT 100 COMMENT '赛事报名折扣(100=无折,80=8折,0=免报名)',
  room_discount      INT           NOT NULL DEFAULT 100 COMMENT '包间折扣(100=无折,80=8折,60=6折)',
  shop_discount      INT           NOT NULL DEFAULT 100 COMMENT '商城折扣(100=无折,95=95折)',
  monthly_vouchers   INT           NOT NULL DEFAULT 0 COMMENT '每月体验券张数',
  coach_lessons      INT           NOT NULL DEFAULT 0 COMMENT '赠送教练/私教课时',
  free_event_flag    TINYINT       NOT NULL DEFAULT 0 COMMENT '1=常规赛免报名费',
  cross_city_flag    TINYINT       NOT NULL DEFAULT 0 COMMENT '1=支持跨城约局权益',
  city_league_pass   TINYINT       NOT NULL DEFAULT 0 COMMENT '1=城市赛直通资格',
  bean_renew_monthly INT           NOT NULL DEFAULT 0 COMMENT '掼豆月续费所需豆数(如掼友卡2000豆/月)',
  badge_color        VARCHAR(32)   DEFAULT '#64748b' COMMENT '卡面主题色',
  fit_crowd          VARCHAR(120)  DEFAULT NULL COMMENT '适配人群',
  benefits_text      VARCHAR(500)  DEFAULT NULL COMMENT '核心权益摘要',
  sort               INT           NOT NULL DEFAULT 0,
  status             TINYINT       NOT NULL DEFAULT 0 COMMENT '0启用 1停用',
  create_by          VARCHAR(64)   DEFAULT 'system',
  create_time        DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by          VARCHAR(64)   DEFAULT 'system',
  update_time        DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_plan_code (plan_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='平台五档年费会员方案';

-- 2. 会员平台 VIP 开通记录
CREATE TABLE IF NOT EXISTS gd_member_vip (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  order_no        VARCHAR(48)   NOT NULL COMMENT '开通/续费单号',
  member_id       BIGINT        NOT NULL COMMENT '会员ID',
  plan_code       VARCHAR(24)   NOT NULL COMMENT '档位编码',
  plan_name       VARCHAR(50)   NOT NULL COMMENT '档位名称',
  pay_mode        VARCHAR(16)   NOT NULL DEFAULT 'CASH' COMMENT 'CASH/BALANCE/BEAN/FREE',
  pay_amount      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实付金额(元)',
  beans_used      INT           NOT NULL DEFAULT 0 COMMENT '消耗掼豆数',
  start_time      DATETIME      NOT NULL,
  expire_time     DATETIME      NOT NULL,
  remain_vouchers INT           NOT NULL DEFAULT 0 COMMENT '剩余体验券',
  remain_lessons  INT           NOT NULL DEFAULT 0 COMMENT '剩余教练课',
  status          TINYINT       NOT NULL DEFAULT 0 COMMENT '0生效中 1已过期 2已退订',
  remark          VARCHAR(255)  DEFAULT NULL,
  create_by       VARCHAR(64)   DEFAULT 'system',
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT 'system',
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_member_expire (member_id, status, expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员平台VIP开通与权益记录';

-- 3. 门店实时开台收银会话（BP §6.3 选桌/开台/续时/点茶/结账）
CREATE TABLE IF NOT EXISTS gd_table_session (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  session_no      VARCHAR(48)   NOT NULL COMMENT '开台单号',
  base_id         BIGINT        NOT NULL COMMENT '基地ID',
  table_id        BIGINT        NOT NULL COMMENT '牌桌/包间ID',
  table_name      VARCHAR(60)   NOT NULL COMMENT '牌桌名快照',
  member_id       BIGINT        NOT NULL COMMENT '开台会员ID',
  scene_zone      VARCHAR(24)   NOT NULL DEFAULT 'HALL' COMMENT 'HALL散客区/VIP_ZONE会员区/ROOM包间区',
  player_count    INT           NOT NULL DEFAULT 4 COMMENT '到店人数',
  hourly_rate     DECIMAL(10,2) NOT NULL DEFAULT 60.00 COMMENT '小时单价(元)',
  booked_minutes  INT           NOT NULL DEFAULT 180 COMMENT '预计/累计时长(分钟)',
  start_time      DATETIME      NOT NULL,
  end_time        DATETIME      DEFAULT NULL,
  table_amount    DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '台费/包间费(元)',
  tea_amount      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '茶水/餐饮加单总额(元)',
  tea_items_json  TEXT          DEFAULT NULL COMMENT '点茶加单明细 JSON',
  discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '最优折减免(不叠加)',
  discount_source VARCHAR(80)   DEFAULT NULL COMMENT '命中的最优折扣来源',
  pay_amount      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '应收/实付总额(元)',
  pay_method      VARCHAR(20)   DEFAULT NULL COMMENT 'BALANCE/SILVER/MOCK_WX/CARD_FREE',
  locker_note     VARCHAR(120)  DEFAULT NULL COMMENT '牌具/私物寄存备注',
  status          TINYINT       NOT NULL DEFAULT 0 COMMENT '0开台中 1已结账 2已取消',
  remark          VARCHAR(255)  DEFAULT NULL,
  create_by       VARCHAR(64)   DEFAULT 'system',
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT 'system',
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_session_no (session_no),
  KEY idx_base_status (base_id, status, start_time),
  KEY idx_member_st (member_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='门店实时开台点茶收银会话';

-- 4. 银票预付流水（只读防篡改，BP §6.3）
CREATE TABLE IF NOT EXISTS gd_silver_ticket_log (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  member_id     BIGINT        NOT NULL,
  change_amount DECIMAL(10,2) NOT NULL COMMENT '正=充入/退回 负=开台消费',
  after_amount  DECIMAL(10,2) NOT NULL,
  biz_type      VARCHAR(24)   NOT NULL COMMENT 'RECHARGE/SESSION_PAY/REFUND/ADJUST',
  biz_no        VARCHAR(48)   DEFAULT NULL,
  remark        VARCHAR(255)  DEFAULT NULL,
  create_by     VARCHAR(64)   DEFAULT 'system',
  create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by     VARCHAR(64)   DEFAULT 'system',
  update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_member_ct (member_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='银票预付账本流水（只读）';

-- 5. 电子发票申请台账（BP 表 4）
CREATE TABLE IF NOT EXISTS gd_invoice_apply (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  apply_no     VARCHAR(48)   NOT NULL,
  member_id    BIGINT        NOT NULL,
  title_type   TINYINT       NOT NULL DEFAULT 1 COMMENT '1个人 2企业/社会组织',
  invoice_title VARCHAR(120) NOT NULL COMMENT '发票抬头',
  tax_no       VARCHAR(40)   DEFAULT NULL COMMENT '纳税人识别号（企业必填）',
  email        VARCHAR(120)  NOT NULL COMMENT '接收电子发票邮箱',
  order_nos    VARCHAR(300)  DEFAULT NULL COMMENT '关联订单号列表',
  amount       DECIMAL(10,2) NOT NULL COMMENT '开票金额(元)',
  category_name VARCHAR(60)  NOT NULL DEFAULT '体育赛事/场地服务费',
  status       TINYINT       NOT NULL DEFAULT 0 COMMENT '0待开票 1已开票 2已驳回',
  invoice_no   VARCHAR(64)   DEFAULT NULL COMMENT '发票号码',
  invoice_url  VARCHAR(255)  DEFAULT NULL COMMENT '电子发票下载链接',
  audit_by     VARCHAR(64)   DEFAULT NULL,
  audit_time   DATETIME      DEFAULT NULL,
  audit_remark VARCHAR(255)  DEFAULT NULL,
  create_by    VARCHAR(64)   DEFAULT 'system',
  create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)   DEFAULT 'system',
  update_time  DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_apply_no (apply_no),
  KEY idx_member_st (member_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='电子发票申请与开票台账';

-- 6. 赛事报名费 25%×4 四向自动分账只读台账（BP §8.2 表 7）
CREATE TABLE IF NOT EXISTS gd_event_split_ledger (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  order_no        VARCHAR(48)   NOT NULL COMMENT '来源支付单号（幂等唯一）',
  event_id        BIGINT        NOT NULL COMMENT '赛事ID',
  event_name      VARCHAR(120)  DEFAULT NULL,
  member_id       BIGINT        NOT NULL COMMENT '报名选手ID',
  gross_amount    DECIMAL(10,2) NOT NULL COMMENT '报名实付总额(元)',
  gross_beans     INT           NOT NULL DEFAULT 0 COMMENT '折合掼豆(10豆=1元)',
  pool_amount     DECIMAL(10,2) NOT NULL COMMENT '名次奖池 25%',
  channel_amount  DECIMAL(10,2) NOT NULL COMMENT '渠道与俱乐部 25%',
  platform_amount DECIMAL(10,2) NOT NULL COMMENT '平台留存 25%',
  ops_amount      DECIMAL(10,2) NOT NULL COMMENT '赛事运营 25%（含尾差）',
  pool_settled    TINYINT       NOT NULL DEFAULT 0 COMMENT '0待发放 1已发放',
  status          TINYINT       NOT NULL DEFAULT 0 COMMENT '0正常 1已退款冲销',
  settled_by      VARCHAR(64)   DEFAULT NULL,
  settled_time    DATETIME      DEFAULT NULL,
  remark          VARCHAR(255)  DEFAULT NULL,
  create_by       VARCHAR(64)   DEFAULT 'system',
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT 'system',
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_event_st (event_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='赛事报名费四向自动分账只读台账';

-- 7. 三套账每日凌晨自动对账记录（BP §15.5 差异 > 0.1% 告警）
CREATE TABLE IF NOT EXISTS gd_daily_reconcile (
  id                 BIGINT        NOT NULL AUTO_INCREMENT,
  biz_date           VARCHAR(10)   NOT NULL COMMENT '对账日期 YYYY-MM-DD',
  order_count        INT           NOT NULL DEFAULT 0 COMMENT '已付订单笔数',
  order_gross_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '业务订单应收总额',
  pay_net_amount     DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '统一支付流水实收总额',
  wallet_pay_amount  DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '余额/银票扣款流水总额',
  refund_amount      DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '当日退款总额',
  split_total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '四向分账合计总额',
  prepaid_balance    DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '期末预收款总额(余额+银票+豆折元)',
  diff_amount        DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '最大三方差异绝对值',
  diff_rate_pct      DECIMAL(8,4)  NOT NULL DEFAULT 0.0000 COMMENT '差异率(%)，超0.1%告警',
  status             TINYINT       NOT NULL DEFAULT 0 COMMENT '0对齐正常 1差异告警(>0.1%) 2已人工核销',
  alert_msg          VARCHAR(300)  DEFAULT NULL,
  checked_by         VARCHAR(64)   DEFAULT NULL,
  checked_time       DATETIME      DEFAULT NULL,
  create_by          VARCHAR(64)   DEFAULT 'system',
  create_time        DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by          VARCHAR(64)   DEFAULT 'system',
  update_time        DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_biz_date (biz_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='三套账每日对账与预收款备付台账';

-- 8. 门店 4 项月度考核与红黄牌记录（BP §15.7）
CREATE TABLE IF NOT EXISTS gd_store_assessment (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  period             VARCHAR(7)   NOT NULL COMMENT '考核月份 YYYY-MM',
  base_id            BIGINT       NOT NULL COMMENT '基地ID',
  base_name          VARCHAR(100) NOT NULL,
  match_fill_rate    DECIMAL(5,2) NOT NULL DEFAULT 100.00 COMMENT '成局率(%) 达标>=70',
  repurchase_rate    DECIMAL(5,2) NOT NULL DEFAULT 50.00  COMMENT '30日复购率(%) 达标>=40',
  complaint_rate     DECIMAL(5,2) NOT NULL DEFAULT 0.00   COMMENT '投诉率(%) 达标<=3',
  online_settle_rate DECIMAL(5,2) NOT NULL DEFAULT 100.00 COMMENT '线上结算占比(%) 达标>=80',
  passed             TINYINT      NOT NULL DEFAULT 1 COMMENT '1达标 0不达标',
  consec_fail_months INT          NOT NULL DEFAULT 0 COMMENT '连续不达标月数',
  action_level       TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1督导名单(连2月) 2暂停导流(连3月)',
  fail_reasons       VARCHAR(255) DEFAULT NULL,
  create_by          VARCHAR(64)  DEFAULT 'system',
  create_time        DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by          VARCHAR(64)  DEFAULT 'system',
  update_time        DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_period_base (period, base_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='门店四项月度考核与督导红黄牌';

-- 9. 投诉 24h 响应与封号 7 日申诉闭环工单（BP §15.4）
CREATE TABLE IF NOT EXISTS gd_complaint (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  ticket_no         VARCHAR(48)   NOT NULL,
  ticket_type       TINYINT       NOT NULL DEFAULT 1 COMMENT '1赛场争议 2约局爽约 3门店服务 4封号申诉(7日内)',
  member_id         BIGINT        NOT NULL COMMENT '投诉/申诉人ID',
  target_type       VARCHAR(24)   DEFAULT NULL COMMENT 'BASE/EVENT/MATCH/MEMBER',
  target_id         BIGINT        DEFAULT NULL,
  title             VARCHAR(120)  NOT NULL,
  content           TEXT          NOT NULL,
  evidence_images   TEXT          DEFAULT NULL COMMENT '现场照片/计分截图JSON',
  sla_deadline      DATETIME      NOT NULL COMMENT '24小时首次响应截止时间',
  first_reply_time  DATETIME      DEFAULT NULL,
  first_reply_by    VARCHAR(64)   DEFAULT NULL,
  first_reply_note  VARCHAR(300)  DEFAULT NULL,
  ruling_action     VARCHAR(24)   DEFAULT NULL COMMENT 'WARN警告/REFUND退款/BAN禁赛/UNBAN解封/REJECT驳回',
  ruling_note       VARCHAR(500)  DEFAULT NULL,
  ruling_by         VARCHAR(64)   DEFAULT NULL,
  ruling_time       DATETIME      DEFAULT NULL,
  member_confirmed  TINYINT       NOT NULL DEFAULT 0 COMMENT '0未确认 1已确认归档',
  status            TINYINT       NOT NULL DEFAULT 0 COMMENT '0待受理 1处理中(已响应) 2已裁定 3已归档',
  create_by         VARCHAR(64)   DEFAULT 'system',
  create_time       DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by         VARCHAR(64)   DEFAULT 'system',
  update_time       DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_ticket_no (ticket_no),
  KEY idx_status_sla (status, sla_deadline),
  KEY idx_member_ct (member_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='投诉24h响应与封号7日申诉工单';

-- 10. 幂等扩展 gd_match & gd_member 字段
DROP PROCEDURE IF EXISTS sp_v32_alter_tables;
DELIMITER $$
CREATE PROCEDURE sp_v32_alter_tables()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_match' AND COLUMN_NAME='match_scene') THEN
    ALTER TABLE gd_match ADD COLUMN match_scene TINYINT NOT NULL DEFAULT 2 COMMENT '1熟人局 2拼桌局 3饭闲局';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_match' AND COLUMN_NAME='fee_split_mode') THEN
    ALTER TABLE gd_match ADD COLUMN fee_split_mode TINYINT NOT NULL DEFAULT 1 COMMENT '1AA制 2发起人请客 3会员/场馆卡抵扣';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_match' AND COLUMN_NAME='min_rank') THEN
    ALTER TABLE gd_match ADD COLUMN min_rank INT NOT NULL DEFAULT 0 COMMENT '最低等级(GB-GP 18级,0不限)';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_match' AND COLUMN_NAME='max_rank') THEN
    ALTER TABLE gd_match ADD COLUMN max_rank INT NOT NULL DEFAULT 0 COMMENT '最高等级(GB-GP 18级,0不限)';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_match' AND COLUMN_NAME='min_players') THEN
    ALTER TABLE gd_match ADD COLUMN min_players INT NOT NULL DEFAULT 4 COMMENT '最低成局人数';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_match' AND COLUMN_NAME='auto_cancel_hours') THEN
    ALTER TABLE gd_match ADD COLUMN auto_cancel_hours INT NOT NULL DEFAULT 2 COMMENT '开局前N小时未满最低人数自动取消';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_match' AND COLUMN_NAME='recap_sent') THEN
    ALTER TABLE gd_match ADD COLUMN recap_sent TINYINT NOT NULL DEFAULT 0 COMMENT '赛后24h复盘推送已发标记';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='silver_balance') THEN
    ALTER TABLE gd_member ADD COLUMN silver_balance DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '银票预付余额(元，专用于门店到店消费)';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='vip_plan_code') THEN
    ALTER TABLE gd_member ADD COLUMN vip_plan_code VARCHAR(24) NOT NULL DEFAULT 'FREE' COMMENT '当前平台VIP档位编码';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='vip_expire_time') THEN
    ALTER TABLE gd_member ADD COLUMN vip_expire_time DATETIME DEFAULT NULL COMMENT '平台VIP到期时间';
  END IF;
END$$
DELIMITER ;
CALL sp_v32_alter_tables();
DROP PROCEDURE IF EXISTS sp_v32_alter_tables;

-- 11. 补齐 BP 表 19 角色体系（保留既有 1..4，新增 5..8）
INSERT IGNORE INTO sys_role (id, role_name, role_key, sort, status, remark, create_by, create_time) VALUES
(5, '城市运营', 'cityops',  5, 0, 'BP表19：本城用户/门店/赛事/认证初审/分销与报表', 'system', NOW()),
(6, '赛事裁判', 'referee',  6, 0, 'BP表19：执裁与计分、成绩确认、赛事报表', 'system', NOW()),
(7, '教练导师', 'mentor',   7, 0, 'BP表19：课程培训记录、授课与学员报表', 'system', NOW()),
(8, '财务专员', 'finance',  8, 0, 'BP表19：全量资金账、三套账对账、四向分账、开票结算（与审核岗分离）', 'system', NOW());

-- 12. 字典（+6 组）
INSERT IGNORE INTO sys_dict_type (dict_name, dict_type, status, remark, create_by, create_time) VALUES
('约局场景',     'gd_match_scene',      0, 'BP§6.3 熟人局/拼桌局/饭闲局', 'system', NOW()),
('约局费用方式', 'gd_fee_split_mode',   0, 'BP§6.3 AA/请客/会员抵扣', 'system', NOW()),
('开台状态',     'gd_table_sess_st',    0, 'v3.2 门店开台收银状态', 'system', NOW()),
('开票状态',     'gd_invoice_status',   0, 'v3.2 电子发票申请状态', 'system', NOW()),
('对账状态',     'gd_reconcile_status', 0, 'v3.2 三套账日结状态', 'system', NOW()),
('投诉工单状态', 'gd_complaint_status', 0, 'v3.2 投诉24h/申诉7日状态', 'system', NOW());

INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by, create_time)
SELECT v.dt, v.dl, v.dv, v.tt, v.s, 0, 'system', NOW() FROM (
  SELECT 'gd_match_scene' dt, '熟人局' dl, '1' dv, 'info' tt, 1 s UNION ALL
  SELECT 'gd_match_scene', '拼桌局', '2', 'primary', 2 UNION ALL
  SELECT 'gd_match_scene', '饭闲局', '3', 'success', 3 UNION ALL
  SELECT 'gd_fee_split_mode', 'AA制', '1', 'primary', 1 UNION ALL
  SELECT 'gd_fee_split_mode', '发起人请客', '2', 'warning', 2 UNION ALL
  SELECT 'gd_fee_split_mode', '会员/场馆卡抵扣', '3', 'success', 3 UNION ALL
  SELECT 'gd_table_sess_st', '开台中', '0', 'warning', 1 UNION ALL
  SELECT 'gd_table_sess_st', '已结账', '1', 'success', 2 UNION ALL
  SELECT 'gd_table_sess_st', '已取消', '2', 'info', 3 UNION ALL
  SELECT 'gd_invoice_status', '待开票', '0', 'warning', 1 UNION ALL
  SELECT 'gd_invoice_status', '已开票', '1', 'success', 2 UNION ALL
  SELECT 'gd_invoice_status', '已驳回', '2', 'danger', 3 UNION ALL
  SELECT 'gd_reconcile_status', '对齐正常', '0', 'success', 1 UNION ALL
  SELECT 'gd_reconcile_status', '差异告警(>0.1%)', '1', 'danger', 2 UNION ALL
  SELECT 'gd_reconcile_status', '已人工核销', '2', 'info', 3 UNION ALL
  SELECT 'gd_complaint_status', '待受理', '0', 'danger', 1 UNION ALL
  SELECT 'gd_complaint_status', '处理中', '1', 'warning', 2 UNION ALL
  SELECT 'gd_complaint_status', '已裁定', '2', 'primary', 3 UNION ALL
  SELECT 'gd_complaint_status', '已归档', '3', 'success', 4
) v WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data d WHERE d.dict_type=v.dt AND d.dict_value=v.dv);

-- 13. 参数配置（+6 项）
INSERT IGNORE INTO sys_config (config_name, config_key, config_value, config_type, config_group, remark, create_by, create_time) VALUES
('掼豆固定兑换比例(豆/元)', 'gd.bean.rate', '10', 0, 'finance', 'BP§8.1 长期锁定 10 掼豆 = 1 元，禁止随意改动', 'system', NOW()),
('赛事报名费默认豆数', 'gd.event.defaultBeans', '200', 0, 'finance', 'BP表6：默认 200 豆/人次（折20元），不足可用现金补差', 'system', NOW()),
('三套账日结告警阈值(%)', 'gd.reconcile.alertPct', '0.1', 0, 'finance', 'BP§15.5 三方流水差异超过 0.1% 自动标红告警', 'system', NOW()),
('审改/审资严格分离', 'gd.sod.strict', 'false', 0, 'compliance', 'BP§15.2 true=连超管也禁止自审自批；false=非超管严格分离、超管可演示', 'system', NOW()),
('投诉首次响应SLA(小时)', 'gd.complaint.slaHours', '24', 0, 'compliance', 'BP§15.4 投诉须在 24 小时内首次响应', 'system', NOW()),
('封号申诉窗口(天)', 'gd.ban.appealDays', '7', 0, 'compliance', 'BP§15.4 账号封禁后开放 7 日申诉入口', 'system', NOW());

-- 14. 菜单权限（+31 条：IDs 497..527，一级目录「经营与账务」/ops）
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, perms, icon, sort, visible, status, remark, create_by, create_time) VALUES
(497, 0,   '经营与账务',   'M', '/ops', '', '', 'Money', 8, 0, 0, 'v3.2 核心经营闭环与三套账风控中心', 'system', NOW()),
(498, 497, '五档平台会员', 'C', 'vipPlan',      'gd/vipPlan/index',      'gd:vipPlan:list',      'Medal',        1, 0, 0, 'BP表5 五档年费会员配置', 'system', NOW()),
(499, 498, '查询', 'F', '', '', 'gd:vipPlan:query',  '', 1, 0, 0, '', 'system', NOW()),
(500, 498, '新增', 'F', '', '', 'gd:vipPlan:add',    '', 2, 0, 0, '', 'system', NOW()),
(501, 498, '编辑', 'F', '', '', 'gd:vipPlan:edit',   '', 3, 0, 0, '', 'system', NOW()),
(502, 498, '删除', 'F', '', '', 'gd:vipPlan:remove', '', 4, 0, 0, '', 'system', NOW()),
(503, 497, '门店开台收银', 'C', 'tableSession', 'gd/tableSession/index', 'gd:tableSession:list', 'Timer',        2, 0, 0, 'BP§6.3 实时开台/续时/点茶/结账', 'system', NOW()),
(504, 503, '查询', 'F', '', '', 'gd:tableSession:query',  '', 1, 0, 0, '', 'system', NOW()),
(505, 503, '编辑', 'F', '', '', 'gd:tableSession:edit',   '', 2, 0, 0, '', 'system', NOW()),
(506, 503, '结账', 'F', '', '', 'gd:tableSession:settle', '', 3, 0, 0, '', 'system', NOW()),
(507, 497, '四向分账台账', 'C', 'eventSplit',   'gd/eventSplit/index',   'gd:eventSplit:list',   'PieChart',     3, 0, 0, 'BP§8.2 赛事报名费25%×4只读台账', 'system', NOW()),
(508, 507, '查询', 'F', '', '', 'gd:eventSplit:query',  '', 1, 0, 0, '', 'system', NOW()),
(509, 507, '奖池发放', 'F', '', '', 'gd:eventSplit:settle', '', 2, 0, 0, '', 'system', NOW()),
(510, 497, '三套账与8数看板', 'C', 'reconcile', 'gd/reconcile/index',    'gd:reconcile:list',    'DataAnalysis', 4, 0, 0, 'BP§15.5-15.7 首屏8数KPI/日结对账/月结三表/门店4项考核', 'system', NOW()),
(511, 510, '查询', 'F', '', '', 'gd:reconcile:query', '', 1, 0, 0, '', 'system', NOW()),
(512, 510, '跑批对账', 'F', '', '', 'gd:reconcile:run', '', 2, 0, 0, '', 'system', NOW()),
(513, 510, '核销确认', 'F', '', '', 'gd:reconcile:edit', '', 3, 0, 0, '', 'system', NOW()),
(514, 497, '电子发票台账', 'C', 'invoiceApply', 'gd/invoiceApply/index', 'gd:invoiceApply:list', 'Tickets',      5, 0, 0, '电子发票申请审核与开票', 'system', NOW()),
(515, 514, '查询', 'F', '', '', 'gd:invoiceApply:query', '', 1, 0, 0, '', 'system', NOW()),
(516, 514, '开票审核', 'F', '', '', 'gd:invoiceApply:audit', '', 2, 0, 0, '', 'system', NOW()),
(517, 514, '编辑', 'F', '', '', 'gd:invoiceApply:edit', '', 3, 0, 0, '', 'system', NOW()),
(518, 497, '投诉与申诉',   'C', 'complaint',    'gd/complaint/index',    'gd:complaint:list',    'Service',      6, 0, 0, '投诉24h首次响应与封号7日申诉', 'system', NOW()),
(519, 518, '查询', 'F', '', '', 'gd:complaint:query', '', 1, 0, 0, '', 'system', NOW()),
(520, 518, '受理响应', 'F', '', '', 'gd:complaint:reply', '', 2, 0, 0, '', 'system', NOW()),
(521, 518, '裁定归档', 'F', '', '', 'gd:complaint:rule', '', 3, 0, 0, '', 'system', NOW()),
(522, 518, '编辑', 'F', '', '', 'gd:complaint:edit', '', 4, 0, 0, '', 'system', NOW()),
(523, 503, '开台', 'F', '', '', 'gd:tableSession:add', '', 4, 0, 0, '', 'system', NOW()),
(524, 507, '导出', 'F', '', '', 'gd:eventSplit:export', '', 3, 0, 0, '', 'system', NOW()),
(525, 510, '门店考核', 'F', '', '', 'gd:reconcile:assess', '', 4, 0, 0, '', 'system', NOW()),
(526, 514, '导出', 'F', '', '', 'gd:invoiceApply:export', '', 4, 0, 0, '', 'system', NOW()),
(527, 518, '导出', 'F', '', '', 'gd:complaint:export', '', 5, 0, 0, '', 'system', NOW());

-- 授权给超管(1)、运营(2)、财务(8 账务/分账/发票)、客服(3 投诉)、馆长(4 开台)、城市运营(5 看板/考核/投诉)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id BETWEEN 497 AND 527;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2, id FROM sys_menu WHERE id BETWEEN 497 AND 527;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(8,497),(8,507),(8,508),(8,509),(8,524),(8,510),(8,511),(8,512),(8,513),(8,514),(8,515),(8,516),(8,526),
(3,497),(3,518),(3,519),(3,520),(3,521),
(4,497),(4,503),(4,504),(4,505),(4,506),(4,523),
(5,497),(5,503),(5,504),(5,510),(5,511),(5,525),(5,518),(5,519);

-- 15. 预置 5 档平台会员（BP 表 5）
INSERT IGNORE INTO gd_vip_plan
(plan_code, plan_name, tier_level, annual_price, valid_days, event_discount, room_discount, shop_discount, monthly_vouchers, coach_lessons, free_event_flag, cross_city_flag, city_league_pass, bean_renew_monthly, badge_color, fit_crowd, benefits_text, sort, status) VALUES
('FREE',   '体验卡', 0,    0.00,   0, 100, 100, 100, 0, 0, 0, 0, 0,    0, '#64748b', '首次到店、观望用户',   '实名注册赠100豆、参与公开局、基础战绩记录', 1, 0),
('LITE',   '轻享卡', 1,  199.00, 365,  90, 100, 100, 2, 0, 0, 0, 0,    0, '#2563eb', '月均到店 1—2 次',      '约局优先、赛事 9 折、每月 2 张体验券', 2, 0),
('FRIEND', '掼友卡', 2,  365.00, 365,  80, 100,  95, 2, 0, 0, 0, 0, 2000, '#c81e1e', '月均到店 3—4 次（主力）', '全年不限次约局、赛事 8 折、商城 95 折、等级申报代办、支持 2000 豆抵 1 个月', 3, 0),
('VIP',    '尊享卡', 3,  980.00, 365,  80,  80,  95, 4, 2, 0, 1, 0,    0, '#b45309', '商务接待型用户',       '专属座位、包间 8 折、教练课 2 节、跨城约局权益、赛事 8 折', 4, 0),
('BLACK',  '黑金卡', 4, 1980.00, 365,   0,  60,  90, 6, 6, 1, 1, 1,    0, '#18181b', '高频高客单、圈层核心', '全年包间 6 折、私教 6 节、常规赛事免报名、城市赛直通、跨城互通', 5, 0);

-- 16. 更新重庆 2 场示范约局的场景/费用标签
UPDATE gd_match SET match_scene = 3, fee_split_mode = 1, min_players = 4 WHERE title LIKE '%饭闲%';
UPDATE gd_match SET match_scene = 2, fee_split_mode = 3, min_rank = 1, max_rank = 9, min_players = 4 WHERE title LIKE '%冲段训练%';

-- 17. 给主测号 #1 预置 ¥200 银票体验金（幂等）+ 示范四向分账/开台/发票/投诉/考核数据
UPDATE gd_member SET silver_balance = 200.00 WHERE id = 1 AND silver_balance = 0.00
  AND NOT EXISTS (SELECT 1 FROM gd_silver_ticket_log WHERE member_id = 1);

INSERT INTO gd_silver_ticket_log (member_id, change_amount, after_amount, biz_type, biz_no, remark)
SELECT 1, 200.00, 200.00, 'RECHARGE', 'SLV-SEED-0001', 'v3.2 旗舰店银票预付体验金'
WHERE NOT EXISTS (SELECT 1 FROM gd_silver_ticket_log WHERE biz_no = 'SLV-SEED-0001');

INSERT IGNORE INTO gd_event_split_ledger
(order_no, event_id, event_name, member_id, gross_amount, gross_beans, pool_amount, channel_amount, platform_amount, ops_amount, pool_settled, status, remark) VALUES
('SPLIT-SEED-001', 5, '2026山城约掼春季公开赛', 1, 20.00, 200, 5.00, 5.00, 5.00, 5.00, 0, 0, 'BP表7 标准200豆(¥20)报名费四向等分示例'),
('SPLIT-SEED-002', 5, '2026山城约掼春季公开赛', 2, 20.00, 200, 5.00, 5.00, 5.00, 5.00, 0, 0, 'BP表7 标准200豆(¥20)报名费四向等分示例'),
('SPLIT-SEED-003', 5, '2026山城约掼春季公开赛', 3, 50.00, 500, 12.50, 12.50, 12.50, 12.50, 0, 0, '商业积分赛报名费四向等分示例');

INSERT IGNORE INTO gd_table_session
(session_no, base_id, table_id, table_name, member_id, scene_zone, player_count, hourly_rate, booked_minutes, start_time, table_amount, tea_amount, tea_items_json, discount_amount, discount_source, pay_amount, pay_method, locker_note, status, remark)
SELECT 'TS-SEED-0001', 7, t.id, t.table_name, 1, 'ROOM', 4, 260.00, 180, NOW() - INTERVAL 1 HOUR, 260.00, 68.00,
       '[{"name":"永川秀芽功夫茶","price":48,"qty":1},{"name":"山城茶点拼盘","price":20,"qty":1}]',
       0.00, '原价（未叠加）', 328.00, NULL, '牌具寄存柜 #08', 0, '旗舰店商务包间进行中示例'
FROM gd_base_table t WHERE t.base_id = 7 AND t.table_type = 2 ORDER BY t.id LIMIT 1;

INSERT IGNORE INTO gd_invoice_apply
(apply_no, member_id, title_type, invoice_title, tax_no, email, order_nos, amount, category_name, status) VALUES
('INV-SEED-0001', 1, 2, '重庆山城科技发展有限公司', '91500106MA5U00001X', 'finance@scyg-demo.cn', 'SPLIT-SEED-001', 211.00, '体育场地/会员服务费', 0);

INSERT IGNORE INTO gd_complaint
(ticket_no, ticket_type, member_id, target_type, target_id, title, content, sla_deadline, status) VALUES
('CMP-SEED-0001', 1, 3, 'EVENT', 5, '第3轮桌台记分确认复核建议', '对手报牌时节奏偏快，建议赛前裁判长再次重申报牌清晰度要求。', NOW() + INTERVAL 20 HOUR, 0);
