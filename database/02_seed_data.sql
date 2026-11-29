-- ============================================================================
-- 智弈掼蛋竞技平台 - MySQL 8 初始预置数据脚本
-- 默认超级管理员: admin / admin123  |  运营专员: operator / 123456
-- 合作基地馆长: baseowner / 123456 |  普通选手: player01 / 123456
-- (注：应用启动时 DataBootstrapRunner 也会自动校验并补全完整演示数据集)
-- ============================================================================
USE `guandan_platform`;
SET NAMES utf8mb4;

-- 预置角色
INSERT IGNORE INTO `sys_role` (`id`, `role_code`, `role_name`, `description`, `sort_order`, `status`) VALUES
(1, 'SUPER_ADMIN', '超级管理员', '拥有系统全部管理、日志清空、参数配置、任务调度及服务自愈权限', 1, 1),
(2, 'OPERATOR', '平台运营专员', '负责合作基地审核、约局监管、会员订单、赛事课程及营销裂变运营', 2, 1),
(3, 'BASE_OWNER', '合作基地馆长', '负责所属合作基地信息维护与会员基地次卡扫码核销扣次', 3, 1),
(4, 'PLAYER', '普通竞技会员', '移动端H5/小程序竞技选手，支持约搭子、报名赛事课程、会员卡及邀请裂变', 4, 1);

-- 预置系统参数配置
INSERT IGNORE INTO `sys_config` (`config_name`, `config_key`, `config_value`, `config_group`, `built_in`, `remark`) VALUES
('平台官方名称', 'site.name', '智弈掼蛋竞技平台', 'SYSTEM', 1, '展示在PC后台与移动端H5的品牌名称'),
('合规敏感词拦截开关', 'compliance.word_filter.enabled', 'true', 'COMPLIANCE', 1, '开启后自动拦截涉赌、提现等微信违规字眼'),
('合规禁用敏感词库', 'compliance.forbidden_words', '赌博,提现,下注,筹码,彩金,返现,抽水,赢钱,赌资,房卡交易', 'COMPLIANCE', 1, '逗号分隔，发布约局/基地/赛事时实时阻断'),
('登录验证码有效期(秒)', 'auth.captcha.expire_seconds', '300', 'SECURITY', 1, '4位纯数字图形验证码过期时间'),
('登录态长期缓存天数', 'auth.remember_login.days', '30', 'SECURITY', 1, '勾选保持登录状态时的Token缓存天数'),
('密码本地记忆天数', 'auth.remember_password.days', '30', 'SECURITY', 1, '登录页保存密码的最大有效天数'),
('211元季卡单基地默认次数', 'member.card211.base_times', '5', 'MEMBER', 1, '开通211元卡后，各合作基地默认获赠免费核销次数'),
('985元畅打年卡单基地默认次数', 'member.card985.base_times', '12', 'MEMBER', 1, '开通985元卡后，各合作基地默认获赠免费核销次数'),
('邀请好友双边赠券天数', 'marketing.invite.coupon_days', '30', 'MARKETING', 1, '好友注册后双方获得的免费体验券有效天数'),
('约局满员微信订阅通知', 'match.full_notify.enabled', 'true', 'SOCIAL', 1, '约搭子人数满员后自动向发起人与参与者推送订阅消息'),
('定时磁盘清理保留天数', 'sys.disk.retain_days', '7', 'MONITOR', 1, '定时清理磁盘任务清理超过该天数的临时导出与缓存文件'),
('服务监控自动恢复开关', 'sys.monitor.auto_recover', 'true', 'MONITOR', 1, '巡检发现受管服务异常时自动触发拉起恢复流程'),
('微信订阅消息模板ID', 'wechat.subscribe.match_full_tpl', 'WX_TPL_GUANDAN_MATCH_FULL_2026', 'WECHAT', 1, '微信小程序满员提醒订阅模板编号');

-- 预置字典类型
INSERT IGNORE INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `remark`) VALUES
('竞技段位体系', 'gd_dan_level', 1, '官方绿码竞技段位等级'),
('会员卡类型', 'gd_member_card', 1, '211竞技季卡与985畅打年卡'),
('基地审核状态', 'gd_audit_status', 1, '基地入驻审核流转状态'),
('约局招募状态', 'gd_match_status', 1, '约搭子大厅状态枚举'),
('核销方式', 'gd_verify_type', 1, '基地老板扫码或后台手动扣次'),
('认证课程分类', 'gd_course_category', 1, '官方认证课程级别分类'),
('赛事状态', 'gd_tournament_status', 1, '官方赛程生命周期状态'),
('通用启停状态', 'sys_normal_disable', 1, '系统通用正常/停用状态');

-- 预置字典项
INSERT IGNORE INTO `sys_dict_data` (`dict_type`, `dict_label`, `dict_value`, `css_class`, `sort_order`, `status`) VALUES
('gd_dan_level', '业余一段', '1', 'info', 1, 1),
('gd_dan_level', '业余二段', '2', 'info', 2, 1),
('gd_dan_level', '业余三段', '3', 'primary', 3, 1),
('gd_dan_level', '业余四段', '4', 'primary', 4, 1),
('gd_dan_level', '竞技五段', '5', 'success', 5, 1),
('gd_dan_level', '竞技六段', '6', 'success', 6, 1),
('gd_dan_level', '竞技七段', '7', 'warning', 7, 1),
('gd_dan_level', '竞技八段', '8', 'warning', 8, 1),
('gd_dan_level', '竞技九段', '9', 'danger', 9, 1),
('gd_dan_level', '特级大师', '10', 'danger', 10, 1),
('gd_member_card', '普通选手', 'NONE', 'info', 1, 1),
('gd_member_card', '211元竞技季卡', 'CARD_211', 'primary', 2, 1),
('gd_member_card', '985元畅打年卡', 'CARD_985', 'warning', 3, 1),
('gd_audit_status', '待审核', '0', 'warning', 1, 1),
('gd_audit_status', '已通过', '1', 'success', 2, 1),
('gd_audit_status', '已驳回', '2', 'danger', 3, 1),
('gd_match_status', '招募中', '0', 'primary', 1, 1),
('gd_match_status', '已满员', '1', 'success', 2, 1),
('gd_match_status', '已结束', '2', 'info', 3, 1),
('gd_match_status', '已取消', '3', 'danger', 4, 1),
('gd_verify_type', '基地扫码核销', 'SCAN', 'success', 1, 1),
('gd_verify_type', '后台手动扣次', 'ADMIN', 'warning', 2, 1),
('gd_course_category', '入门筑基', '入门筑基', 'info', 1, 1),
('gd_course_category', '进阶实训', '进阶实训', 'primary', 2, 1),
('gd_course_category', '裁判认证', '裁判认证', 'warning', 3, 1),
('gd_course_category', '大师讲堂', '大师讲堂', 'success', 4, 1);
