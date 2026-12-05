-- =============================================================================
-- 山城约掼 v3.1.1 幂等增量迁移脚本
-- 对应《重庆山城约掼商业计划书（2027—2029）》阶段 0：
--   1. 新增 gd_member_real_auth（渐进式实名与未成年人核验台账）
--   2. 新增 gd_refund_rule（可配置预收款退款规则模板）
--   3. gd_member 扩展实名状态/脱敏证件/出生年/未成年人级别/首实名赠豆防重/段位编号
--   4. 补录重庆两江东方蔚莱旗舰店（600㎡·20桌·4包间）及 5 家重庆试点基地（保留既有 ID 1..6 零破坏）
--   5. 补录 2 场重庆即将开局的示范约局（供首页“三秒决策”直接体验）
--   6. 新增 SPX 001~006 团体标准与 2027-2029 生态蓝图公开文档及 6 条 ngram 检索切片
--   7. 新增 2 组字典 / 12 项参数（含 mp.audit.mode 首审灰度开关）/ 10 条菜单权限
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 实名认证与未成年人核验台账
CREATE TABLE IF NOT EXISTS gd_member_real_auth (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  member_id       BIGINT       NOT NULL COMMENT '会员ID',
  real_name       VARCHAR(50)  NOT NULL COMMENT '真实姓名',
  id_card_mask    VARCHAR(32)  NOT NULL COMMENT '脱敏身份证号（如 500106********1234）',
  id_card_hash    VARCHAR(64)  NOT NULL COMMENT '身份证号SHA-256摘要（防重复实名，不落明文）',
  birth_date      VARCHAR(10)  DEFAULT NULL COMMENT '出生日期 YYYY-MM-DD',
  birth_year      INT          DEFAULT NULL COMMENT '出生年份',
  age_at_submit   INT          DEFAULT NULL COMMENT '提交时周岁',
  minor_level     TINYINT      NOT NULL DEFAULT 0 COMMENT '0成人(>=18) 1青少年(16-17) 2限消(<16)',
  auth_channel    VARCHAR(24)  NOT NULL DEFAULT 'IDCARD_MOCK' COMMENT '核验渠道：IDCARD_MOCK/MANUAL/FACE_API',
  status          TINYINT      NOT NULL DEFAULT 0 COMMENT '0待审核 1已通过 2已驳回',
  audit_remark    VARCHAR(255) DEFAULT NULL COMMENT '审核备注/驳回理由',
  audit_by        VARCHAR(64)  DEFAULT NULL COMMENT '审核人',
  audit_time      DATETIME     DEFAULT NULL COMMENT '审核时间',
  reward_beans    INT          NOT NULL DEFAULT 0 COMMENT '本次发放实名掼豆（防重）',
  create_by       VARCHAR(64)  DEFAULT 'system',
  create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)  DEFAULT 'system',
  update_time     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_member_status (member_id, status),
  KEY idx_idcard_hash (id_card_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员实名认证与未成年人保护核验台账';

-- 2. 可配置预收款退款规则模板（小程序提审与消保合规）
CREATE TABLE IF NOT EXISTS gd_refund_rule (
  id                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  biz_type             VARCHAR(30)  NOT NULL COMMENT '业务编码：EVENT/MATCH/TABLE/CARD/COURSE/SHOP',
  biz_name             VARCHAR(60)  NOT NULL COMMENT '业务名称',
  free_hours_before    INT          NOT NULL DEFAULT 24 COMMENT '开场前多少小时免费全额退款',
  partial_hours_before INT          NOT NULL DEFAULT 2 COMMENT '部分退款截止小时数',
  partial_rate         INT          NOT NULL DEFAULT 50 COMMENT '部分退款比例（0-100%）',
  arrival_desc         VARCHAR(100) NOT NULL DEFAULT '原路退回，1-3个工作日到账' COMMENT '到账时效说明',
  bean_revert_tip      VARCHAR(180) NOT NULL DEFAULT '退款成功后，对应赠送或抵扣的掼豆同步原路调整' COMMENT '掼豆同步处理说明',
  summary_line         VARCHAR(200) NOT NULL COMMENT '收银台一句话提示',
  rule_text            TEXT         NOT NULL COMMENT '完整退款条款',
  sort                 INT          NOT NULL DEFAULT 0 COMMENT '排序',
  status               TINYINT      NOT NULL DEFAULT 0 COMMENT '0启用 1停用',
  create_by            VARCHAR(64)  DEFAULT 'system',
  create_time          DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by            VARCHAR(64)  DEFAULT 'system',
  update_time          DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_biz_type (biz_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='可配置预收款退款规则模板';

-- 3. 幂等扩展 gd_member 实名与未成年人字段
DROP PROCEDURE IF EXISTS sp_v311_alter_member;
DELIMITER $$
CREATE PROCEDURE sp_v311_alter_member()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='real_auth_status') THEN
    ALTER TABLE gd_member ADD COLUMN real_auth_status TINYINT NOT NULL DEFAULT 0 COMMENT '0未实名 1已实名 2审核中';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='id_card_mask') THEN
    ALTER TABLE gd_member ADD COLUMN id_card_mask VARCHAR(32) DEFAULT NULL COMMENT '脱敏身份证号';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='birth_year') THEN
    ALTER TABLE gd_member ADD COLUMN birth_year INT DEFAULT NULL COMMENT '出生年份';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='is_minor') THEN
    ALTER TABLE gd_member ADD COLUMN is_minor TINYINT NOT NULL DEFAULT 0 COMMENT '0成人 1青少年(16-17) 2限消(<16)';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='real_auth_time') THEN
    ALTER TABLE gd_member ADD COLUMN real_auth_time DATETIME DEFAULT NULL COMMENT '实名通过时间';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='real_auth_rewarded') THEN
    ALTER TABLE gd_member ADD COLUMN real_auth_rewarded TINYINT NOT NULL DEFAULT 0 COMMENT '是否已发放首次实名100豆';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member' AND COLUMN_NAME='dan_code') THEN
    ALTER TABLE gd_member ADD COLUMN dan_code VARCHAR(32) DEFAULT NULL COMMENT 'GB-GP 18级等级证书编号（兼容SPX段位映射）';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_card_type' AND COLUMN_NAME='unlimited_flag') THEN
    ALTER TABLE gd_card_type ADD COLUMN unlimited_flag TINYINT NOT NULL DEFAULT 0 COMMENT '1=有效期内不限次到场训练（自带茶）';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gd_member_card' AND COLUMN_NAME='unlimited_flag') THEN
    ALTER TABLE gd_member_card ADD COLUMN unlimited_flag TINYINT NOT NULL DEFAULT 0 COMMENT '1=有效期内不限次（核销不扣减剩余次数）';
  END IF;
END$$
DELIMITER ;
CALL sp_v311_alter_member();
DROP PROCEDURE IF EXISTS sp_v311_alter_member;

-- 3.1 211 / 985 场馆卡切换为商业计划书口径（自带茶·有效期内不限次到场训练；保留 free_times=9999 兼容既有核销查询）
UPDATE gd_card_type
SET name = '985元场馆年卡（不限次）',
    free_times = 9999,
    valid_days = 365,
    unlimited_flag = 1,
    description = '指定基地 365 天有效期内不限次到场训练（自带茶）。可与平台会员叠加购买，折扣不重复计算按最优一项执行；不可提现、不可转赠。'
WHERE id = 1;

UPDATE gd_card_type
SET name = '211元场馆月卡（不限次）',
    free_times = 9999,
    valid_days = 30,
    unlimited_flag = 1,
    description = '指定基地 30 天有效期内不限次到场训练（自带茶）。可与平台会员叠加购买，折扣不重复计算按最优一项执行；不可提现、不可转赠。'
WHERE id = 2;

-- 4. 字典（+2 组）
INSERT IGNORE INTO sys_dict_type (dict_name, dict_type, status, remark, create_by, create_time) VALUES
('实名认证状态', 'gd_real_auth_status', 0, 'v3.1.1 渐进式实名审核状态', 'system', NOW()),
('未成年人分级', 'gd_minor_level', 0, 'v3.1.1 未成年人保护分级', 'system', NOW());

INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by, create_time)
SELECT 'gd_real_auth_status', '待审核', '0', 'warning', 1, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='gd_real_auth_status' AND dict_value='0');
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by, create_time)
SELECT 'gd_real_auth_status', '已通过', '1', 'success', 2, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='gd_real_auth_status' AND dict_value='1');
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by, create_time)
SELECT 'gd_real_auth_status', '已驳回', '2', 'danger', 3, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='gd_real_auth_status' AND dict_value='2');

INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by, create_time)
SELECT 'gd_minor_level', '成人(≥18岁)', '0', 'success', 1, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='gd_minor_level' AND dict_value='0');
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by, create_time)
SELECT 'gd_minor_level', '青少年(16-17岁)', '1', 'warning', 2, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='gd_minor_level' AND dict_value='1');
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by, create_time)
SELECT 'gd_minor_level', '限消(<16岁)', '2', 'danger', 3, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type='gd_minor_level' AND dict_value='2');

-- 5. 参数配置（+13 项）
INSERT IGNORE INTO sys_config (config_name, config_key, config_value, config_type, config_group, remark, create_by, create_time) VALUES
('默认展示城市', 'gd.app.defaultCity', '重庆市', 0, 'brand', '首页三秒决策默认定位城市', 'system', NOW()),
('等级认定主标准', 'gd.rank.standard', 'GB-GP-18', 0, 'brand', '已拍板采用 GB-GP-2026-003 18级双轨主标准（业余9+专业9），兼容SPX 1-9段映射', 'system', NOW()),
('实名自动核验开关', 'gd.auth.realname.autoApprove', 'true', 0, 'compliance', 'true=演示模式按GB 11643-1999校验码自动通过；正式接人脸API改false', 'system', NOW()),
('首次实名奖励掼豆', 'gd.auth.realname.rewardBeans', '100', 0, 'compliance', '商业计划书表6：完成实名认证一次性发放100不可提现掼豆', 'system', NOW()),
('消费前强制实名', 'gd.auth.realname.enforceConsume', 'false', 0, 'compliance', 'true=未实名禁止下单/用豆/报正式赛；默认false兼容免实名体验', 'system', NOW()),
('未成年人限制消费年龄', 'gd.auth.minor.blockUnderAge', '16', 0, 'compliance', '商业计划书表18：未满16周岁实名用户禁止消费支付', 'system', NOW()),
('小程序首审灰度模式', 'mp.audit.mode', 'false', 0, 'mp', 'true=首次提审模式，仅露约局/赛事/会员核心闭环，隐藏社区/商城/分销/IM', 'system', NOW()),
('模块开关-掼蛋论坛', 'mp.module.forum.enabled', 'true', 0, 'mp', '控制H5/小程序端论坛入口显隐', 'system', NOW()),
('模块开关-私信与群组IM', 'mp.module.im.enabled', 'true', 0, 'mp', '控制H5/小程序端私信/好友/群组入口显隐', 'system', NOW()),
('模块开关-自营供应商城', 'mp.module.shop.enabled', 'true', 0, 'mp', '控制H5/小程序端商城入口显隐', 'system', NOW()),
('模块开关-推广与代理', 'mp.module.promo.enabled', 'true', 0, 'mp', '控制H5/小程序端邀请推广与代理入口显隐', 'system', NOW()),
('模块开关-陪打预约', 'mp.module.coach.enabled', 'true', 0, 'mp', '控制H5/小程序端陪打预约入口显隐', 'system', NOW()),
('AI备用模型名称', 'gd.ai.fallbackModel', 'hy4-flash', 0, 'ai', '主模型遇503/429/超时时自动切换的备用模型（不含密钥）', 'system', NOW()),
('AI单次输出Token上限', 'gd.ai.maxTokens', '768', 0, 'ai', 'WorkBuddy兼容网关max_tokens上限(1-8192)，控制单次预占积分', 'system', NOW()),
('团体标准合规声明', 'gd.compliance.boundary', '本平台前台等级主标准采用 GB-GP 18级双轨体系（兼设沙坪坝区掼牌运动协会 SPX 001~006 团体标准映射），属行业协会体系内资质，非国家标准或职业资格。严禁任何形式赌博与筹码兑现，掼豆仅作不可提现内部积分。', 0, 'compliance', '统一展示于首页底部、关于页、证书页与收银台', 'system', NOW());

-- 更新已有合规提示语，补齐“团体标准/不可提现”口径
UPDATE sys_config
SET config_value = '绿色智力竞技 · 严禁赌博 · 掼豆仅作不可提现内部积分 · 协会团体标准（非国家标准）'
WHERE config_key = 'gd.compliance.notice';

-- 6. 菜单权限（+10 条：IDs 487..496）
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, perms, icon, sort, visible, status, remark, create_by, create_time) VALUES
(487, 3,   '实名认证审核', 'C', 'realAuth', 'gd/realAuth/index', 'gd:realAuth:list', 'UserFilled', 2, 0, 0, '渐进式实名与未成年人核验审核台', 'system', NOW()),
(488, 487, '实名查询',     'F', '', '', 'gd:realAuth:query', '', 1, 0, 0, '', 'system', NOW()),
(489, 487, '实名编辑',     'F', '', '', 'gd:realAuth:edit',  '', 2, 0, 0, '', 'system', NOW()),
(490, 487, '实名审核',     'F', '', '', 'gd:realAuth:audit', '', 3, 0, 0, '', 'system', NOW()),
(491, 196, '合规与首审开关', 'C', 'refundRule', 'gd/refundRule/index', 'gd:refundRule:list', 'CircleCheck', 9, 0, 0, '预收款退款规则与小程序首次提审灰度控制台', 'system', NOW()),
(492, 491, '规则查询',     'F', '', '', 'gd:refundRule:query',  '', 1, 0, 0, '', 'system', NOW()),
(493, 491, '规则新增',     'F', '', '', 'gd:refundRule:add',    '', 2, 0, 0, '', 'system', NOW()),
(494, 491, '规则编辑',     'F', '', '', 'gd:refundRule:edit',   '', 3, 0, 0, '', 'system', NOW()),
(495, 491, '规则删除',     'F', '', '', 'gd:refundRule:remove', '', 4, 0, 0, '', 'system', NOW()),
(496, 491, '开关配置',     'F', '', '', 'gd:refundRule:config', '', 5, 0, 0, '', 'system', NOW());

-- 授权给超管(1)、运营(2)，并将实名审核授权给客服(3)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(1,487),(1,488),(1,489),(1,490),(1,491),(1,492),(1,493),(1,494),(1,495),(1,496),
(2,487),(2,488),(2,489),(2,490),(2,491),(2,492),(2,493),(2,494),(2,495),(2,496),
(3,487),(3,488),(3,490);

-- 7. 预置 6 套可配置预收款退款规则模板
INSERT IGNORE INTO gd_refund_rule
(biz_type, biz_name, free_hours_before, partial_hours_before, partial_rate, arrival_desc, bean_revert_tip, summary_line, rule_text, sort, status) VALUES
('EVENT', '赛事报名费', 24, 2, 50, '原路退回（余额即时、微信1-3个工作日）', '退款后同步扣回该笔订单获赠的掼豆与推广积分，抵扣的掼豆原路返还。',
 '开赛前 24 小时免费全额退 · 原路 1-3 个工作日到账',
 '1. 开赛前 24 小时（含）以上申请退赛，全额 100% 原路退回。\n2. 开赛前 2~24 小时内申请退赛，扣除场地及编排物料占位费后退还 50%。\n3. 开赛前 2 小时内或已检录编排后原则上不支持自助退款；因不可抗力或主办方取消赛事的，100% 全额退回。\n4. 退款到账时效：储值余额即时到账，微信支付 1-3 个工作日原路退回；对应掼豆奖励同步冲回。', 1, 0),
('MATCH', '约局/台费拼桌', 4, 1, 50, '未成局自动全额原路退回', '未成局自动撤销并返还已抵扣掼豆，不扣信用分。',
 '开局前 4 小时免费退 · 未成局自动全额退',
 '1. 未达最低成局人数自动取消时，系统 100% 全额原路退款并推荐附近已成局。\n2. 开局前 4 小时以上主动退出，免费全额退回。\n3. 开局前 1~4 小时退出退还 50%；开局前 1 小时内爽约不退并按信用规则扣分。', 2, 0),
('TABLE', '基地牌桌/包间预订', 6, 2, 70, '原路退回（余额即时、微信1-3个工作日）', '使用次卡预订且在免费退改期内取消的，自动返还次卡次数。',
 '开台前 6 小时免费退改 · 过期未到不退',
 '1. 预约时段开始前 6 小时以上取消，全额退款或全额返还次卡。\n2. 预约开始前 2~6 小时取消，退还 70%（包间茶点备料另计）。\n3. 预约开始前 2 小时内取消或爽约未核销不予退款；如需改期请联系门店店长协商。', 3, 0),
('CARD', '会员卡与场馆卡', 168, 0, 0, '7日内未使用可全额退，已核销按单次门市价扣除', '退款后同步撤销购卡赠送的优惠券与 15% 推荐人掼豆奖励。',
 '购卡 7 日内未核销可全额原路退 · 预收款专户管理',
 '1. 购卡后 7 日内（168 小时）且未发生任何核销记录，支持 100% 无理由全额原路退回。\n2. 已产生核销或超过 7 日申请退卡的，按已使用次数乘以门店单次挂牌价扣除后退还剩余余额。\n3. 会员费与储值属预收款项，实行专户留痕管理，按实际消耗确认收入。', 4, 0),
('COURSE', '培训课程与考级', 48, 12, 50, '原路退回（1-3个工作日）', '补考预约不重复收费；作弊取消成绩者考务费不退。',
 '开课/开考前 48 小时免费全额退',
 '1. 开课或统考前 48 小时以上申请退费，100% 原路退回。\n2. 开课/开考前 12~48 小时申请，退还 50% 或免费顺延至下月考期一次。\n3. 开课/开考前 12 小时内及已参加考核者不予退费。', 5, 0),
('SHOP', '自营供应商城', 168, 0, 0, '签收7日内不影响二次销售可退，1-3工作日退款', '退款后同步扣回 1% 购物返豆，抵扣的自营掼豆原路返还。',
 '未发货随时退 · 实物签收 7 日内无理由退换',
 '1. 订单未发货前支持一键全额原路退款。\n2. 实物牌具/文创签收后 7 日内包装完好不影响二次销售可申请退换货（定制商品及已拆封食品茶叶除外）。\n3. 电子券/门票未核销且在有效期内支持随时全额退。', 6, 0);

-- 8. 重庆样板旗舰店（两江东方蔚莱酒店八楼）及 5 家重庆试点基地（IDs 7..12，保留 1..6 零回归）
UPDATE gd_base SET sort = sort + 10 WHERE id <= 6 AND sort < 10;

INSERT IGNORE INTO gd_base
(id, name, cover, images, city, address, longitude, latitude, contact, phone, business_hours, table_count, booking_slots, fee_mode, game_price, intro, owner_id, org_id, status, recommend, source, sort, create_by, create_time) VALUES
(7, '山城约掼·两江东方蔚莱旗舰店', '/api/files/seed/base1.png', '["/api/files/seed/base1.png","/api/files/seed/base2.png"]',
 '重庆市', '两江新区东方蔚莱酒店八楼（约600㎡·20赛台·4包间）', 106.519800, 29.615200, '旗舰店店长', '023-67890001',
 '09:30-23:30', 20, '["10:00-13:00","13:30-17:30","18:30-22:30"]', 2, 100.00,
 '山城约掼首家城市会客厅样板店（2026年11月29日开业），面积约600㎡，设20张标准赛台、4个独立商务包间、茶水吧、复盘区、直播位与小型发布区，划分为散客区/会员区/包间区三大场景，支持标准瑞士移位赛与段位统考。',
 1, 1, 0, 1, 1, 1, 'system', NOW()),
(8, '山城约掼·沙坪坝三峡广场基地', '/api/files/seed/base2.png', '["/api/files/seed/base2.png"]',
 '重庆市', '沙坪坝区三峡广场煌华新纪元 12 楼', 106.463300, 29.557900, '林馆长', '023-65310002',
 '10:00-23:00', 12, '["10:00-13:00","14:00-18:00","19:00-23:00"]', 2, 80.00,
 '紧邻沙坪坝区掼牌运动协会，高校校友会与教职工联赛定点场馆，配备 12 张标准竞技赛台与电子计分大屏，支持科目二/三/四线下实操考试。',
 1, 1, 0, 1, 1, 2, 'system', NOW()),
(9, '山城约掼·渝中解放碑商务基地', '/api/files/seed/base3.png', '["/api/files/seed/base3.png"]',
 '重庆市', '渝中区民权路 88 号英利国际广场 9 楼', 106.577000, 29.556700, '周主理人', '023-63720003',
 '11:00-23:30', 10, '["12:00-15:00","15:00-18:30","19:00-23:00"]', 2, 120.00,
 '服务解放碑 CBD 金融商务与商会圈层，主打午后“饭闲局”与企业团建定制赛，含 3 间静音江景商务包间。',
 NULL, 1, 0, 1, 2, 3, 'system', NOW()),
(10, '山城约掼·江北观音桥星光基地', '/api/files/seed/base4.png', '["/api/files/seed/base4.png"]',
 '重庆市', '江北区观音桥步行街星光 68 广场 B 座 6 楼', 106.531800, 29.575000, '陈主理人', '023-67750004',
 '10:00-23:30', 12, '["10:00-13:00","14:00-18:00","19:00-23:00"]', 2, 88.00,
 '江北核心商圈高人气社交基地，每晚固定开设新手启蒙拼桌局与 4-6 段进阶交流局，地铁直达。',
 NULL, 1, 0, 1, 2, 4, 'system', NOW()),
(11, '山城约掼·南岸南滨路江景基地', '/api/files/seed/base5.png', '["/api/files/seed/base5.png"]',
 '重庆市', '南岸区南滨路东原 1891 时光道 C 馆 4 楼', 106.596500, 29.546200, '唐主理人', '023-62890005',
 '10:00-23:00', 8, '["13:00-17:00","18:30-22:30"]', 2, 90.00,
 '一线渝中半岛夜景茶空间改造标准基地，主打周末双人搭档赛与银龄康养文体局。',
 NULL, 1, 0, 1, 2, 5, 'system', NOW()),
(12, '山城约掼·万州高笋塘示范基地', '/api/files/seed/base6.png', '["/api/files/seed/base6.png"]',
 '重庆市', '万州区高笋塘广场国贸中心 7 楼', 108.382200, 30.807800, '刘主理人', '023-58210006',
 '10:00-22:30', 8, '["13:30-17:30","18:30-22:00"]', 2, 60.00,
 '渝东北区县中心首家认证示范基地，输出统一赛制、题库与持证裁判，承办万州区周末积分赛。',
 NULL, 1, 0, 0, 2, 6, 'system', NOW());

-- 9. 补录 2 场重庆即将开局的示范约局（幂等）
INSERT INTO gd_match (title, base_id, start_time, duration, max_players, joined_count, level_limit, description, creator_id, status, full_notified, create_by, create_time)
SELECT '两江旗舰店·午后饭闲轻竞技局（AA茶位）', 7, DATE_ADD(CURDATE(), INTERVAL 1 DAY) + INTERVAL 14 HOUR, 180, 4, 2, 0,
       '东方蔚莱酒店8楼旗舰店开放赛台，1-4段友好拼桌，节奏轻松，赛后可体验AI复盘。', 1, 0, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM gd_match WHERE title = '两江旗舰店·午后饭闲轻竞技局（AA茶位）');

INSERT INTO gd_match (title, base_id, start_time, duration, max_players, joined_count, level_limit, description, creator_id, status, full_notified, create_by, create_time)
SELECT '沙坪坝三峡广场·周末冲段训练局（3=1）', 8, DATE_ADD(CURDATE(), INTERVAL 2 DAY) + INTERVAL 19 HOUR, 180, 4, 3, 2,
       '按 SPX 002 科目三定级赛标准练习 9 副/轮，文明竞技不抱怨队友，已有3人差1搭子！', 2, 0, 0, 'system', NOW()
WHERE NOT EXISTS (SELECT 1 FROM gd_match WHERE title = '沙坪坝三峡广场·周末冲段训练局（3=1）');

-- 10. 预置 2 条实名核验演示数据（保留 member#1 未实名，方便用户亲自体验实名领 100 豆！）
UPDATE gd_member
SET real_name = '王牌友', real_auth_status = 1, id_card_mask = '500106********101X', birth_year = 1988, is_minor = 0, real_auth_time = NOW(), real_auth_rewarded = 1
WHERE id = 2 AND real_auth_status = 0;

INSERT INTO gd_member_real_auth
(member_id, real_name, id_card_mask, id_card_hash, birth_date, birth_year, age_at_submit, minor_level, auth_channel, status, audit_remark, audit_by, audit_time, reward_beans)
SELECT 2, '王牌友', '500106********101X', SHA2('DEMO-MEMBER-2-50010619880512101X', 256), '1988-05-12', 1988, 38, 0, 'IDCARD_MOCK', 1, '系统示范已实名账号', 'admin', NOW(), 100
WHERE NOT EXISTS (SELECT 1 FROM gd_member_real_auth WHERE member_id = 2);

INSERT INTO gd_member_real_auth
(member_id, real_name, id_card_mask, id_card_hash, birth_date, birth_year, age_at_submit, minor_level, auth_channel, status, audit_remark, reward_beans)
SELECT 4, '李山城', '500103********2341', SHA2('DEMO-MEMBER-4-500103199208202341', 256), '1992-08-20', 1992, 34, 0, 'MANUAL', 0, '待人工复核示例', 0
WHERE NOT EXISTS (SELECT 1 FROM gd_member_real_auth WHERE member_id = 4);

UPDATE gd_member SET real_auth_status = 2 WHERE id = 4 AND real_auth_status = 0;

-- 11. 知识库补录：《SPX 001~006 团体标准与山城约掼生态蓝图（公开版）》+ 6 条 ngram 切片
INSERT IGNORE INTO gd_kb_doc
(id, category_id, title, doc_code, author_org, rule_pack, version, summary, tags, content_md, is_featured, is_banner, publish_status, chunk_count, sort) VALUES
(14, 5, '沙坪坝区掼牌运动协会 SPX 001~006 团体标准与生态蓝图（公开版）', 'SPX-STD-2026-001',
 '重庆市沙坪坝区掼牌运动协会 · 山城约掼', 'COMMON', 'V2026.12',
 '汇总山城约掼两江东方蔚莱旗舰店、双主体治理边界、SPX 001~006 六项团体标准、四科考试与 1~9 段体系、机构/赛事认证及 10:1 掼豆四向分账规则。',
 'SPX标准,四科考试,九段,东方蔚莱旗舰店,团体标准,四向分账,山城约掼',
 '# 沙坪坝区掼牌运动协会 SPX 001~006 团体标准与生态蓝图（公开版）\n\n> **品牌主张**：以牌会友 · 以友聚商 · 以商成城  \n> **合规声明**：沙坪坝区掼牌运动协会制定的是行业团体标准，**非国家标准**；颁发的是协会体系内资质，**非职业资格**。\n\n## 一、首家样板旗舰店与“约·认·聚·兑”闭环\n- **旗舰店地址**：重庆两江新区东方蔚莱酒店八楼（约 600㎡、20 张标准赛台、4 个独立包间，2026 年 11 月 29 日开业），划分散客区、会员区、包间区三大场景。\n- **双主体治理**：沙坪坝区掼牌运动协会（非营利：标准、段位、裁判、赛事备案）与山城约掼运营公司（商业：门店、平台、商城、授权结算）严格分离。\n- **四步飞轮**：约（约局拼桌）→ 认（四科考试与段位）→ 聚（俱乐部与基地）→ 兑（商城/课程/城市赛/跨城权益）。\n\n## 二、六项团体标准（SPX 001 ~ SPX 006）\n| 编号 | 标准名称 | 约束对象 | 状态 |\n| :--- | :--- | :--- | :--- |\n| SPX 001 | 掼牌赛事组织与分级规范 | 赛事 | 试行 |\n| SPX 002 | 掼牌选手段位评定规范 | 个人 | 试行 |\n| SPX 003 | 掼牌教练（导师）执业规范 | 个人 | 试行 |\n| SPX 004 | 掼牌裁判员管理与选派规范 | 个人 | 试行 |\n| SPX 005 | 掼牌俱乐部与活动基地认证规范 | 机构 | 试行 |\n| SPX 006 | 掼牌线上平台运营与数据规范 | 平台 | 编制中 |\n\n## 三、个人成长四科考试与 1~9 段\n- **科目一（规则与文化）**：线上机考 50 题（判断 30 + 单选 20，300 题库随机），45 分钟，80 分合格。\n- **科目二（基本技能）**：现场实操（组牌拆牌 / 进贡还贡 / 计分器操作，各 10 分），30 分钟，24 分且无 0 分项合格。\n- **科目三（实战对局）**：6 轮瑞士移位定级赛（9 副/轮），完赛且无严重违规。\n- **科目四（复盘与赛纪）**：口试讲 1 局 3 分钟 + 10 题情景判断，70 分合格。\n- **段位序列（1~9 段）**：1–5 段对应业余五至一级，6–9 段对应专业/高级/国家级/国际高手；编号 `CS-DW-年份-段位-序号`；连续 24 个月未参加正式赛标为休眠。\n\n## 四、机构与六级赛事认证\n- **俱乐部认证（CS-JLB-*）**：≥150㎡、6 赛台、持证主理人（2 段+）与裁判/导师、3 个月试运营≥3 场公开赛/60 人次、75 分验收+公示 5 日。\n- **基地三级授权**：标准基地（150-300㎡/6-10 桌）、城市基地（300-600㎡/10-20 桌）、旗舰基地（600㎡+/20 桌+），百分制 5 维打分 75 分授牌。\n- **六级赛事备案（CS-SS-*）**：俱乐部/区县/地市/省级/国家级/国际级；赛前 15 日申报，赛后 10 日上传成绩册。\n\n## 五、五档会员与掼豆 10:1 四向分配\n- **平台会员五档**：体验卡 0 元 / 轻享卡 199 元 / 掼友卡 365 元 / 尊享卡 980 元 / 黑金卡 1,980 元（与场馆卡叠加时不重复打折，按最优一项执行）。\n- **掼豆规则**：固定 10 豆折 1 元，**不可提现、不可转让、实名核销**；赛事报名费按 **名次奖池 25% / 渠道与俱乐部 25% / 平台留存 25% / 赛事运营 25%** 四向透明分配。',
 1, 0, 1, 6, 2);

INSERT INTO gd_kb_chunk (doc_id, category_id, rule_pack, chapter, clause_no, title, content, keywords, sort, status)
SELECT 14, 5, 'COMMON', '第一章 样板旗舰店与双主体', 'SPX-INTRO-1', '两江东方蔚莱旗舰店与双主体治理',
       '山城约掼首家样板旗舰店位于重庆两江新区东方蔚莱酒店八楼，面积约600平方米，设20张标准赛台、4个独立包间，2026年11月29日开业，分设散客区、会员区、包间区。采用双主体治理：沙坪坝区掼牌运动协会负责标准、段位、裁判与赛事备案；山城约掼运营公司负责门店、平台、商城与结算。',
       '东方蔚莱酒店 两江新区 旗舰店 600平米 20张赛台 4个包间 双主体 沙坪坝区掼牌运动协会', 1, 0
WHERE NOT EXISTS (SELECT 1 FROM gd_kb_chunk WHERE doc_id=14 AND clause_no='SPX-INTRO-1');

INSERT INTO gd_kb_chunk (doc_id, category_id, rule_pack, chapter, clause_no, title, content, keywords, sort, status)
SELECT 14, 5, 'COMMON', '第二章 六项团体标准', 'SPX-001-006', 'SPX 001至SPX 006六项团体标准目录',
       '沙坪坝区掼牌运动协会发布六项团体标准：SPX 001 掼牌赛事组织与分级规范、SPX 002 掼牌选手段位评定规范、SPX 003 掼牌教练(导师)执业规范、SPX 004 掼牌裁判员管理与选派规范、SPX 005 掼牌俱乐部与活动基地认证规范、SPX 006 掼牌线上平台运营与数据规范。修订公示不少于15日，复审周期两年，属团体标准非国家标准。',
       'SPX 001 SPX 002 SPX 003 SPX 004 SPX 005 SPX 006 团体标准 非国家标准 15日公示', 2, 0
WHERE NOT EXISTS (SELECT 1 FROM gd_kb_chunk WHERE doc_id=14 AND clause_no='SPX-001-006');

INSERT INTO gd_kb_chunk (doc_id, category_id, rule_pack, chapter, clause_no, title, content, keywords, sort, status)
SELECT 14, 5, 'COMMON', '第三章 四科考试', 'SPX-002-EXAM', '个人成长认证四科目考试与补考规则',
       '借鉴驾校科目制设置四科：科目一(规则与文化)线上机考50题(判断30+单选20，300题库随机)45分钟80分合格；科目二(基本技能)现场实操组牌拆牌、进贡还贡、计分器操作各10分合计24分且无0分合格；科目三(实战对局)6轮瑞士移位定级赛完赛无严重违规；科目四(复盘与赛纪)口试3分钟+10道情景题70分合格。科一科二成绩有效3年，科一科四7日后可补考年最多3次。',
       '科目一 科目二 科目三 科目四 机考 300题 80分 实操 定级赛 补考 3年有效', 3, 0
WHERE NOT EXISTS (SELECT 1 FROM gd_kb_chunk WHERE doc_id=14 AND clause_no='SPX-002-EXAM');

INSERT INTO gd_kb_chunk (doc_id, category_id, rule_pack, chapter, clause_no, title, content, keywords, sort, status)
SELECT 14, 5, 'COMMON', '第三章 九段序列', 'SPX-002-DAN', '1至9段晋升条件、编号、休眠与降段',
       '通过四科取得1段(入门/业余五级)，逐段晋升至9段(宗师·国际/国际高手)，不允许跨两级申报。电子段位证书编号 CS-DW-年份-段位-序号，纸质证书工本费30元。连续24个月未参加正式赛事标注为休眠；作弊串通、参与赌博或严重违纪降1-2段并1年内不得升段且公示。',
       '1段 9段 九段 晋段 CS-DW 电子证书 24个月 休眠 降段 30元', 4, 0
WHERE NOT EXISTS (SELECT 1 FROM gd_kb_chunk WHERE doc_id=14 AND clause_no='SPX-002-DAN');

INSERT INTO gd_kb_chunk (doc_id, category_id, rule_pack, chapter, clause_no, title, content, keywords, sort, status)
SELECT 14, 5, 'COMMON', '第四章 机构与赛事认证', 'SPX-005-CERT', '俱乐部、三级基地与六级赛事备案标准',
       '俱乐部认证(CS-JLB-年份-序号)要求不少于150平米、6张赛台、持证主理人(2段以上)与裁判/导师，3个月试运营不少于3场公开赛60人次，验收75分以上公示5日。基地分标准/城市/旗舰三级，百分制5维打分75分授牌，未达标给30天整改复验。六级赛事(CS-SS-级别-年份-序号)须赛前15日申报、赛后10日提交成绩册。',
       '俱乐部认证 基地认证 标准基地 城市基地 旗舰基地 75分 赛前15日 赛后10日 CS-JLB CS-SS', 5, 0
WHERE NOT EXISTS (SELECT 1 FROM gd_kb_chunk WHERE doc_id=14 AND clause_no='SPX-005-CERT');

INSERT INTO gd_kb_chunk (doc_id, category_id, rule_pack, chapter, clause_no, title, content, keywords, sort, status)
SELECT 14, 5, 'COMMON', '第五章 会员与掼豆分账', 'SPX-006-BEAN', '五档会员、掼豆10:1与报名费四向分配',
       '平台会员分五档：体验卡0元、轻享卡199元、掼友卡365元、尊享卡980元、黑金卡1980元，与场馆卡叠加时不重复打折按最优一项执行。掼豆固定10豆折1元，不可提现、不可转让、实名核销；实名注册一次性赠100豆。赛事报名费按名次奖池25%、渠道与俱乐部25%、平台留存25%、赛事运营25%四向分配。',
       '五档会员 体验卡 轻享卡 掼友卡 尊享卡 黑金卡 掼豆 10比1 不可提现 四向分配 25% 实名100豆', 6, 0
WHERE NOT EXISTS (SELECT 1 FROM gd_kb_chunk WHERE doc_id=14 AND clause_no='SPX-006-BEAN');
