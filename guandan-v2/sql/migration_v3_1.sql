-- ============================================================================
-- 山城约掼 v3.1 幂等增量迁移脚本：掼蛋多专区论坛 + 版主治理 + 好友/私信/私聊/群组 IM
-- 新增 12 张表（94 -> 106 表）| +4 字典 | +4 参数 | +26 菜单 | 8 专区 | 8 帖子 | 2 群组 | 演示会话
-- 可重复执行（100% 幂等）
-- ============================================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ==================== A. 掼蛋论坛（6 张表） ====================
CREATE TABLE IF NOT EXISTS gd_forum_zone (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  name VARCHAR(60) NOT NULL COMMENT '专区名称',
  slug VARCHAR(40) NOT NULL COMMENT '唯一标识',
  icon VARCHAR(50) DEFAULT 'chat-o' COMMENT '图标',
  intro VARCHAR(300) DEFAULT '' COMMENT '专区简介',
  notice VARCHAR(500) DEFAULT '' COMMENT '专区公告',
  join_mode TINYINT DEFAULT 0 COMMENT '加入方式 0自由加入 1需版主审核',
  need_join_post TINYINT DEFAULT 1 COMMENT '发帖/回复前是否必须加入 1是 0否',
  post_mode TINYINT DEFAULT 0 COMMENT '发帖权限 0全员可发 1仅版主/官方',
  member_count INT DEFAULT 0 COMMENT '成员数',
  post_count INT DEFAULT 0 COMMENT '帖子数',
  sort INT DEFAULT 0 COMMENT '排序',
  status TINYINT DEFAULT 0 COMMENT '状态 0正常 1停用',
  create_by VARCHAR(64) DEFAULT 'system',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'system',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_forum_zone_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='掼蛋论坛专区';

CREATE TABLE IF NOT EXISTS gd_forum_zone_member (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  zone_id BIGINT NOT NULL COMMENT '专区ID',
  member_id BIGINT NOT NULL COMMENT '会员ID',
  role TINYINT DEFAULT 0 COMMENT '角色 0普通成员 1普通版主 2首席版主',
  join_status TINYINT DEFAULT 1 COMMENT '状态 0待审 1已加入 2拒绝 3已踢出',
  mute_until DATETIME DEFAULT NULL COMMENT '禁言截止时间',
  mute_reason VARCHAR(200) DEFAULT '' COMMENT '禁言原因',
  join_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_zone_member (zone_id, member_id),
  KEY idx_zm_member (member_id, join_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='论坛专区成员与版主';

CREATE TABLE IF NOT EXISTS gd_forum_post (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  zone_id BIGINT NOT NULL COMMENT '专区ID',
  member_id BIGINT NOT NULL COMMENT '作者会员ID',
  title VARCHAR(160) NOT NULL COMMENT '帖子标题',
  content TEXT NOT NULL COMMENT '帖子正文',
  images_json TEXT COMMENT '图片URL数组JSON',
  tags VARCHAR(200) DEFAULT '' COMMENT '话题标签(逗号分隔)',
  ref_type VARCHAR(24) DEFAULT '' COMMENT '关联卡片类型 event/match/org/kb',
  ref_id BIGINT DEFAULT NULL COMMENT '关联对象ID',
  pin_level TINYINT DEFAULT 0 COMMENT '置顶级别 0普通 1专区置顶 2全站置顶',
  is_sunk TINYINT DEFAULT 0 COMMENT '是否沉底 0正常 1沉底(新回复不顶起)',
  is_essence TINYINT DEFAULT 0 COMMENT '是否加精 0否 1是',
  is_locked TINYINT DEFAULT 0 COMMENT '锁定评论 0否 1禁止新回复',
  essence_rewarded TINYINT DEFAULT 0 COMMENT '是否已发放加精掼豆 0否 1是',
  view_count INT DEFAULT 0 COMMENT '浏览量',
  like_count INT DEFAULT 0 COMMENT '点赞数',
  comment_count INT DEFAULT 0 COMMENT '回复数',
  fav_count INT DEFAULT 0 COMMENT '收藏数',
  last_reply_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '最后回复时间',
  status TINYINT DEFAULT 0 COMMENT '状态 0正常 1作者自删 2版主删除 3平台屏蔽',
  del_reason VARCHAR(200) DEFAULT '' COMMENT '删除/屏蔽原因',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_fp_sort (zone_id, status, pin_level, is_sunk, last_reply_time),
  KEY idx_fp_member (member_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='掼蛋论坛帖子';

CREATE TABLE IF NOT EXISTS gd_forum_comment (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  post_id BIGINT NOT NULL COMMENT '帖子ID',
  zone_id BIGINT NOT NULL COMMENT '专区ID',
  member_id BIGINT NOT NULL COMMENT '评论人ID',
  root_id BIGINT DEFAULT 0 COMMENT '一级评论ID(0表示一级评论)',
  parent_id BIGINT DEFAULT 0 COMMENT '父评论ID',
  reply_to_member_id BIGINT DEFAULT NULL COMMENT '被回复人ID',
  content VARCHAR(1000) NOT NULL COMMENT '评论正文',
  floor_no INT DEFAULT 1 COMMENT '楼层号',
  like_count INT DEFAULT 0 COMMENT '点赞数',
  status TINYINT DEFAULT 0 COMMENT '状态 0正常 1作者自删 2版主删除',
  del_reason VARCHAR(200) DEFAULT '' COMMENT '删除原因',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_fc_post (post_id, status, root_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='论坛二级楼中楼评论';

CREATE TABLE IF NOT EXISTS gd_forum_react (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  target_type TINYINT NOT NULL COMMENT '1帖子 2评论',
  target_id BIGINT NOT NULL COMMENT '目标ID',
  member_id BIGINT NOT NULL COMMENT '会员ID',
  react_type TINYINT NOT NULL COMMENT '1点赞 2收藏',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_forum_react (target_type, target_id, member_id, react_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='论坛点赞与收藏防重表';

CREATE TABLE IF NOT EXISTS gd_forum_mod_log (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  zone_id BIGINT DEFAULT 0 COMMENT '专区ID',
  operator_id BIGINT NOT NULL COMMENT '操作人ID(会员或管理员)',
  operator_type VARCHAR(16) DEFAULT 'mod' COMMENT 'mod版主/admin后台/user举报',
  action VARCHAR(32) NOT NULL COMMENT 'PIN/UNPIN/PIN_GLOBAL/SINK/UNSINK/ESSENCE/UNESSENCE/DELETE_POST/RESTORE_POST/LOCK/UNLOCK/DELETE_COMMENT/MUTE/UNMUTE/SET_MOD/REPORT',
  target_type VARCHAR(16) NOT NULL COMMENT 'post/comment/member',
  target_id BIGINT NOT NULL COMMENT '目标ID',
  reason VARCHAR(300) DEFAULT '' COMMENT '原因说明',
  create_by VARCHAR(64) DEFAULT 'system',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'system',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_fml_zone (zone_id, create_time),
  KEY idx_fml_action (action, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='论坛版主治理审计与举报日志';

-- ==================== B. 好友 / 私信 / 私聊 / 群组 IM（6 张表） ====================
CREATE TABLE IF NOT EXISTS gd_friend_apply (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  from_member_id BIGINT NOT NULL COMMENT '申请人ID',
  to_member_id BIGINT NOT NULL COMMENT '接收人ID',
  hello_msg VARCHAR(200) DEFAULT '' COMMENT '验证留言',
  source VARCHAR(40) DEFAULT 'search' COMMENT '来源 search/profile/forum/group',
  status TINYINT DEFAULT 0 COMMENT '0待处理 1已同意 2已拒绝',
  handle_time DATETIME DEFAULT NULL COMMENT '处理时间',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_fa_to (to_member_id, status, id),
  KEY idx_fa_from (from_member_id, to_member_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='好友申请记录';

CREATE TABLE IF NOT EXISTS gd_friend (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  member_id BIGINT NOT NULL COMMENT '本人ID',
  friend_id BIGINT NOT NULL COMMENT '好友ID',
  alias VARCHAR(50) DEFAULT '' COMMENT '备注名',
  is_star TINYINT DEFAULT 0 COMMENT '星标好友 0否 1是',
  is_blocked TINYINT DEFAULT 0 COMMENT '是否拉黑 0正常 1已拉黑',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_gd_friend (member_id, friend_id),
  KEY idx_gf_friend (friend_id, is_blocked)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='双向好友与拉黑表';

CREATE TABLE IF NOT EXISTS gd_im_conv (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  conv_type TINYINT NOT NULL DEFAULT 1 COMMENT '1好友单聊 2多人群聊 3陌生人私信',
  biz_key VARCHAR(64) NOT NULL COMMENT '业务唯一键 c2c:min:max / grp:groupId',
  last_msg_seq BIGINT DEFAULT 0 COMMENT '最新消息序号',
  last_msg_preview VARCHAR(200) DEFAULT '' COMMENT '最后消息摘要',
  last_msg_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '最后活跃时间',
  status TINYINT DEFAULT 0 COMMENT '0正常 1已关闭',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_im_conv_biz (biz_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='IM会话主表';

CREATE TABLE IF NOT EXISTS gd_im_conv_member (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  conv_id BIGINT NOT NULL COMMENT '会话ID',
  member_id BIGINT NOT NULL COMMENT '会员ID',
  role TINYINT DEFAULT 0 COMMENT '群角色 0成员 1管理员 2群主',
  nickname_in_group VARCHAR(50) DEFAULT '' COMMENT '群昵称',
  last_read_seq BIGINT DEFAULT 0 COMMENT '已读序号',
  unread_count INT DEFAULT 0 COMMENT '未读数',
  is_pinned TINYINT DEFAULT 0 COMMENT '置顶 0否 1是',
  is_muted TINYINT DEFAULT 0 COMMENT '免打扰 0否 1是',
  mute_until DATETIME DEFAULT NULL COMMENT '群内单人禁言截止',
  join_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_im_cm (conv_id, member_id),
  KEY idx_im_cm_member (member_id, is_pinned)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='IM会话成员状态';

CREATE TABLE IF NOT EXISTS gd_im_group (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  conv_id BIGINT DEFAULT NULL COMMENT '关联会话ID',
  name VARCHAR(80) NOT NULL COMMENT '群名称',
  group_type TINYINT DEFAULT 1 COMMENT '1自建群 2约局临时群 3俱乐部官方群 4赛事交流群',
  ref_id BIGINT DEFAULT NULL COMMENT '关联业务ID(matchId/orgId/eventId)',
  owner_id BIGINT NOT NULL COMMENT '群主会员ID',
  notice VARCHAR(500) DEFAULT '' COMMENT '群公告',
  join_mode TINYINT DEFAULT 0 COMMENT '0自由加入 1仅邀请码',
  max_members INT DEFAULT 200 COMMENT '人数上限',
  member_count INT DEFAULT 1 COMMENT '当前人数',
  mute_all TINYINT DEFAULT 0 COMMENT '全员禁言 0否 1是',
  invite_code VARCHAR(16) NOT NULL COMMENT '入群邀请码',
  status TINYINT DEFAULT 0 COMMENT '0正常 1已解散',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_im_grp_code (invite_code),
  KEY idx_im_grp_ref (group_type, ref_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='IM多人群组';

CREATE TABLE IF NOT EXISTS gd_im_msg (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  conv_id BIGINT NOT NULL COMMENT '会话ID',
  msg_seq BIGINT NOT NULL COMMENT '会话内单调递增序号',
  client_msg_id VARCHAR(64) DEFAULT NULL COMMENT '客户端幂等ID',
  sender_id BIGINT NOT NULL COMMENT '发送人ID(0表示系统)',
  msg_type TINYINT DEFAULT 1 COMMENT '1文本 2图片 4业务卡片 5系统提示',
  content TEXT NOT NULL COMMENT '消息内容',
  extra_json TEXT COMMENT '扩展卡片JSON',
  reply_msg_id BIGINT DEFAULT NULL COMMENT '引用消息ID',
  status TINYINT DEFAULT 0 COMMENT '0正常 1已撤回 2系统屏蔽',
  create_by VARCHAR(64) DEFAULT 'app',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by VARCHAR(64) DEFAULT 'app',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_im_conv_seq (conv_id, msg_seq),
  KEY idx_im_client (sender_id, client_msg_id),
  KEY idx_im_create (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='IM私聊/私信/群聊消息';

-- ==================== C. 字典与参数 ====================
INSERT IGNORE INTO sys_dict_type (id, dict_name, dict_type, status, remark, create_by) VALUES
  (97,  '论坛帖子状态', 'gd_forum_post_status', 0, 'v3.1 论坛帖子状态', 'admin'),
  (98,  '论坛置顶级别', 'gd_forum_pin_level',   0, 'v3.1 置顶级别', 'admin'),
  (99,  'IM群组类型',   'gd_im_group_type',     0, 'v3.1 4类群组', 'admin'),
  (100, 'IM消息状态',   'gd_im_msg_status',     0, 'v3.1 消息状态', 'admin');

INSERT IGNORE INTO sys_dict_data (dict_type, dict_label, dict_value, tag_type, sort, status, create_by)
SELECT t.dt, t.dl, t.dv, t.tt, t.s, 0, 'admin' FROM (
  SELECT 'gd_forum_post_status' dt, '正常' dl, '0' dv, 'success' tt, 1 s
  UNION ALL SELECT 'gd_forum_post_status', '作者自删', '1', 'info', 2
  UNION ALL SELECT 'gd_forum_post_status', '版主删除', '2', 'warning', 3
  UNION ALL SELECT 'gd_forum_post_status', '平台屏蔽', '3', 'danger', 4
  UNION ALL SELECT 'gd_forum_pin_level', '普通', '0', 'info', 1
  UNION ALL SELECT 'gd_forum_pin_level', '专区置顶', '1', 'warning', 2
  UNION ALL SELECT 'gd_forum_pin_level', '全站置顶', '2', 'danger', 3
  UNION ALL SELECT 'gd_im_group_type', '自建群', '1', 'info', 1
  UNION ALL SELECT 'gd_im_group_type', '约局临时群', '2', 'primary', 2
  UNION ALL SELECT 'gd_im_group_type', '俱乐部官方群', '3', 'success', 3
  UNION ALL SELECT 'gd_im_group_type', '赛事交流群', '4', 'warning', 4
  UNION ALL SELECT 'gd_im_msg_status', '正常', '0', 'success', 1
  UNION ALL SELECT 'gd_im_msg_status', '已撤回', '1', 'info', 2
  UNION ALL SELECT 'gd_im_msg_status', '系统屏蔽', '2', 'danger', 3
) t
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data d WHERE d.dict_type = t.dt AND d.dict_value = t.dv
);

INSERT IGNORE INTO sys_config (config_name, config_key, config_value, remark, create_by) VALUES
  ('帖子加精奖励掼豆', 'gd.forum.essenceBeans', '20', '版主/管理员将帖子加精时自动奖励作者的不可提现掼豆（每帖仅发一次）', 'admin'),
  ('陌生人私信未回复上限', 'gd.im.strangerMaxMsgs', '3', '非好友在对方回复前最多可发送的纯文字私信条数（防骚扰）', 'admin'),
  ('消息撤回时限(秒)', 'gd.im.recallSeconds', '120', '发送后允许撤回的时间窗口（默认120秒=2分钟）', 'admin'),
  ('自建群默认人数上限', 'gd.im.groupMaxMembers', '200', '牌友自建群组默认最大成员数', 'admin');

-- ==================== D. PC 后台菜单（ID 461~486，一级目录「社区与IM」） ====================
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, perms, icon, sort, visible, status, create_by) VALUES
  (461, 0,   '社区与IM',     'M', '/social',      NULL,                   '',                      'ChatLineRound', 10, 0, 0, 'admin'),
  (462, 461, '论坛专区',     'C', 'forumZone',    'gd/forumZone/index',   'gd:forumZone:list',     'Grid',          1, 0, 0, 'admin'),
  (463, 462, '查询',         'F', '', NULL, 'gd:forumZone:query',  '', 1, 0, 0, 'admin'),
  (464, 462, '新增',         'F', '', NULL, 'gd:forumZone:add',    '', 2, 0, 0, 'admin'),
  (465, 462, '修改',         'F', '', NULL, 'gd:forumZone:edit',   '', 3, 0, 0, 'admin'),
  (466, 462, '删除',         'F', '', NULL, 'gd:forumZone:remove', '', 4, 0, 0, 'admin'),
  (467, 461, '帖子治理',     'C', 'forumPost',    'gd/forumPost/index',   'gd:forumPost:list',     'DocumentCopy',  2, 0, 0, 'admin'),
  (468, 467, '查询',         'F', '', NULL, 'gd:forumPost:query',  '', 1, 0, 0, 'admin'),
  (469, 467, '治理',         'F', '', NULL, 'gd:forumPost:edit',   '', 2, 0, 0, 'admin'),
  (470, 467, '删除',         'F', '', NULL, 'gd:forumPost:remove', '', 3, 0, 0, 'admin'),
  (471, 467, '新增',         'F', '', NULL, 'gd:forumPost:add',    '', 4, 0, 0, 'admin'),
  (472, 461, '版主审计日志', 'C', 'forumModLog',  'gd/forumModLog/index', 'gd:forumModLog:list',   'Memo',          3, 0, 0, 'admin'),
  (473, 472, '查询',         'F', '', NULL, 'gd:forumModLog:query','', 1, 0, 0, 'admin'),
  (474, 472, '删除',         'F', '', NULL, 'gd:forumModLog:remove','',2, 0, 0, 'admin'),
  (475, 472, '导出',         'F', '', NULL, 'gd:forumModLog:export','',3, 0, 0, 'admin'),
  (476, 472, '备注',         'F', '', NULL, 'gd:forumModLog:edit', '', 4, 0, 0, 'admin'),
  (477, 461, '群组管理',     'C', 'imGroup',      'gd/imGroup/index',     'gd:imGroup:list',       'UserFilled',    4, 0, 0, 'admin'),
  (478, 477, '查询',         'F', '', NULL, 'gd:imGroup:query',    '', 1, 0, 0, 'admin'),
  (479, 477, '新增',         'F', '', NULL, 'gd:imGroup:add',      '', 2, 0, 0, 'admin'),
  (480, 477, '修改',         'F', '', NULL, 'gd:imGroup:edit',     '', 3, 0, 0, 'admin'),
  (481, 477, '删除',         'F', '', NULL, 'gd:imGroup:remove',   '', 4, 0, 0, 'admin'),
  (482, 461, '聊天合规审计', 'C', 'imMsg',        'gd/imMsg/index',       'gd:imMsg:list',         'Shield',        5, 0, 0, 'admin'),
  (483, 482, '查询',         'F', '', NULL, 'gd:imMsg:query',      '', 1, 0, 0, 'admin'),
  (484, 482, '屏蔽',         'F', '', NULL, 'gd:imMsg:edit',       '', 2, 0, 0, 'admin'),
  (485, 482, '删除',         'F', '', NULL, 'gd:imMsg:remove',     '', 3, 0, 0, 'admin'),
  (486, 482, '导出',         'F', '', NULL, 'gd:imMsg:export',     '', 4, 0, 0, 'admin');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.id FROM (SELECT 1 role_id UNION ALL SELECT 2) r
JOIN sys_menu m ON m.id BETWEEN 461 AND 486;

-- ==================== E. 种子数据（8 大专区 / 版主 / 8 帖子 / 评论 / 好友 / 2 群组 / 消息） ====================
INSERT IGNORE INTO gd_forum_zone (id, name, slug, icon, intro, notice, join_mode, need_join_post, post_mode, member_count, post_count, sort, status, create_by) VALUES
  (1, '官方公告与播报', 'notice',    'volume-o',     '赛程通知、战报公示、等级认定 5 日阳光公示与协会动态', '本专区仅官方与版主可发帖，全体牌友可加入参与文明评论。', 0, 1, 1, 6, 1, 1, 0, 'admin'),
  (2, '山城闲聊茶馆',   'teahouse',  'smile-o',      '畅所欲言、日常打卡、交友吹水、牌桌趣事分享',         '倡导健康绿色竞技文化，严禁涉赌彩头与人身攻击。',         0, 1, 0, 8, 2, 2, 0, 'admin'),
  (3, '复盘与技巧切磋', 'skills',    'diamond-o',    '残局讨论、唐氏 3W 炸弹原则、八大口诀与三十六计实战',   '发复盘帖建议注明当前级数、手牌与对手剩牌张数。',           0, 1, 0, 6, 1, 3, 0, 'admin'),
  (4, '规则争议与判罚', 'rules',     'balance-o',    '赛场疑难判例讨论，支持一键联动 AI 知识助手秒查双口径', '请注明采用国标试行(CN_STD)还是国际版 39 条(INTL_2026)。',  0, 1, 0, 5, 1, 4, 0, 'admin'),
  (5, '找搭子与招新',   'partner',   'friends-o',    '固定搭档招募、团体赛组队、高校校友与俱乐部招新',       '建议附上常驻区域、打牌时段与大致段位水平。',               0, 1, 0, 5, 1, 5, 0, 'admin'),
  (6, '重庆同城圈子',   'chongqing', 'location-o',   '沙坪坝、渝中、江北、南岸、两江新区本地牌友交流',       '欢迎重庆各区县牌友签到打卡、相约合作基地切磋。',           0, 1, 0, 5, 1, 6, 0, 'admin'),
  (7, '导师裁判交流圈', 'mentors',   'certificate',  '执裁经验分享、3T 教学心得与国际准导师成长交流',        '欢迎持证裁判、教练与助教交流赛场规范与教学案例。',         0, 1, 0, 3, 0, 7, 0, 'admin'),
  (8, '装备测评与好物', 'gear',      'bag-o',        '专业扑克、静音桌布、报牌器、发牌机与茶饮体验分享',     '禁止发布违法外挂或虚假广告，违者删帖禁言。',               0, 1, 0, 4, 1, 8, 0, 'admin');

-- 成员与版主（member#1 为 1/2/3/4 专区首席版主，member#2 为 2/3 普通版主）
INSERT IGNORE INTO gd_forum_zone_member (zone_id, member_id, role, join_status, create_by) VALUES
  (1, 1, 2, 1, 'admin'), (1, 2, 1, 1, 'admin'), (1, 3, 0, 1, 'app'), (1, 4, 0, 1, 'app'), (1, 5, 0, 1, 'app'), (1, 6, 0, 1, 'app'),
  (2, 1, 2, 1, 'admin'), (2, 2, 1, 1, 'admin'), (2, 3, 0, 1, 'app'), (2, 4, 0, 1, 'app'), (2, 5, 0, 1, 'app'), (2, 6, 0, 1, 'app'), (2, 7, 0, 1, 'app'), (2, 8, 0, 1, 'app'),
  (3, 1, 2, 1, 'admin'), (3, 2, 1, 1, 'admin'), (3, 3, 0, 1, 'app'), (3, 4, 0, 1, 'app'), (3, 5, 0, 1, 'app'), (3, 6, 0, 1, 'app'),
  (4, 1, 2, 1, 'admin'), (4, 2, 0, 1, 'app'),   (4, 3, 0, 1, 'app'), (4, 4, 0, 1, 'app'), (4, 5, 0, 1, 'app'),
  (5, 1, 0, 1, 'app'),   (5, 2, 0, 1, 'app'),   (5, 3, 0, 1, 'app'), (5, 4, 0, 1, 'app'), (5, 5, 0, 1, 'app'),
  (6, 1, 2, 1, 'admin'), (6, 2, 0, 1, 'app'),   (6, 3, 0, 1, 'app'), (6, 4, 0, 1, 'app'), (6, 5, 0, 1, 'app'),
  (7, 1, 2, 1, 'admin'), (7, 2, 1, 1, 'admin'), (7, 3, 0, 1, 'app'),
  (8, 1, 0, 1, 'app'),   (8, 2, 0, 1, 'app'),   (8, 3, 0, 1, 'app'), (8, 4, 0, 1, 'app');

-- 8 篇高质量演示帖子
INSERT IGNORE INTO gd_forum_post (id, zone_id, member_id, title, content, tags, ref_type, ref_id, pin_level, is_sunk, is_essence, is_locked, essence_rewarded, view_count, like_count, comment_count, fav_count, last_reply_time, status, create_by) VALUES
  (1, 1, 1, '【全站置顶】欢迎来到「山城约掼」官方论坛！文明竞技公约与版主招募', '各位山城掼友大家好！\n\n山城约掼俱乐部（隶属重庆市沙坪坝区掼牌运动协会体系）官方论坛今日正式上线！\n\n📌 本论坛设有 8 大主题专区，加入对应专区即可发帖、回复交流：\n1. 支持**专区管理员（版主）置顶、沉底、加精（奖励 20 掼豆）、锁评、删帖与禁言**，全程留痕审计；\n2. 严禁发布任何涉赌彩头、现金下注、外挂作弊及广告引流内容；\n3. 遇到规则争议可直接点击帖子内「问 AI 助手」秒查国标试行 & 国际版 39 条双口径！\n\n欢迎点击下方卡片阅读《山城约掼俱乐部简介》，以牌会友、竞技修身！', '官方公告,文明公约,版主招募', 'kb', 13, 2, 0, 1, 0, 1, 368, 42, 2, 18, NOW(), 0, 'app'),
  (2, 2, 3, '周末在沙坪坝打完 4 轮瑞士轮，手气爆棚摸到两次天王炸！', '今天参加俱乐部季度积分赛，第三轮关键打 A 局，我和搭档居然在两副牌里各凑了一手同花顺 + 一手四王天王炸，直接 6:0 双上过 A！\n\n现场的四模式大屏倒计时和手机扫码录分太丝滑了，大家这周末战绩怎么样？来茶馆晒晒！', '周末战绩,天王炸,打卡', 'event', 5, 0, 0, 0, 0, 0, 126, 15, 2, 4, DATE_SUB(NOW(), INTERVAL 20 MINUTE), 0, 'app'),
  (3, 2, 4, '新人报到！刚从斗地主转来学掼蛋，请问先看哪篇教程好？', '朋友拉我进了山城约掼，以前只会斗地主，昨晚被「红心逢人配」和「同花顺压 5 炸」搞晕了哈哈哈。有没有热心大佬推荐个快速上手路径？', '新人报到,求带', 'kb', 9, 0, 0, 0, 0, 0, 94, 9, 1, 3, DATE_SUB(NOW(), INTERVAL 45 MINUTE), 0, 'app'),
  (4, 3, 2, '【干货复盘】用唐氏 3W 炸弹原则拆解残局：为什么这手 6 炸不能抢先出？', '昨天陪打复盘遇到一副非常经典的牌：\n- 当前我方打 10，对手打 8；\n- 上家（对手）报剩 4 张出单 K，我手里有 `小王 + 6张7炸 + 单9`；\n- 很多牌友习惯直接 6 炸抢牌权，结果下家（对手）反手 7 炸送走上家！\n\n套用 **唐氏 3W 炸弹原则**：\n1. **When**：对方上家 4 张极可能是对+两单或 4 炸，我方队友还没表态；\n2. **Why**：用小王先试探卡位即可，炸完后我只剩单 9 反而失去控制权；\n3. **Who**：优先留炸盯防下家主攻手！\n\n实战改用小王压 K，果然逼出下家大王，队友接手顺子直接头游！欢迎各位讨论不同打法。', '3W原则,残局复盘,精华攻略', 'kb', 10, 1, 0, 1, 0, 1, 245, 31, 2, 24, DATE_SUB(NOW(), INTERVAL 10 MINUTE), 0, 'app'),
  (5, 4, 5, '请教裁判：对手迟到 7 分钟到场，到底升 2 级还是升 3 级？', '上周参加两场不同俱乐部的比赛，同样是迟到 7 分钟，一场裁判判我们从 4 打起（升 2 级），另一场判从 5 打起（升 3 级），请问哪个才是标准呀？', '迟到判罚,双口径,裁判答疑', 'kb', 11, 0, 0, 0, 0, 0, 178, 18, 1, 11, DATE_SUB(NOW(), INTERVAL 1 HOUR), 0, 'app'),
  (6, 5, 6, '【找固定搭档】沙坪坝/江北周末下午场，心态好不甩锅', '本人目前业余 4 级水平，记王记主习惯较好，打牌佛系沟通、绝不抱怨搭档（遵循 3O 搭档思维哈哈）。想找一位常驻沙坪坝或江北的固定搭档一起备战下个月精英赛，欢迎直接点我头像发私信或加好友！', '找搭档,沙坪坝,精英赛', '', NULL, 0, 0, 0, 0, 0, 88, 7, 0, 2, DATE_SUB(NOW(), INTERVAL 2 HOUR), 0, 'app'),
  (7, 6, 1, '重庆高校校友联谊赛筹备调研：大家最希望在哪天开赛？', '近期重师、重大、西政、重邮等校友群呼声很高，计划在沙坪坝合作基地举办一场 64 人（32 对）校友联谊瑞士轮积分赛，大家更倾向周六下午还是周日下午？欢迎在评论区投票留言！', '重庆同城,高校校友,赛事调研', '', NULL, 1, 0, 0, 0, 0, 152, 21, 0, 6, DATE_SUB(NOW(), INTERVAL 3 HOUR), 0, 'app'),
  (8, 8, 2, '实测商城那款加厚静音绒面桌布：抓牌手感确实不打滑', '上周用 100 掼豆抵扣入手了山城约掼 IP 静音桌布（墨绿款），厚度扎实，周末在家里约牌友打了 3 小时洗牌声音小了很多，扑克牌字号也很大适合长辈。', '装备测评,桌布,好物', '', NULL, 0, 0, 0, 0, 0, 79, 11, 0, 5, DATE_SUB(NOW(), INTERVAL 5 HOUR), 0, 'app');

INSERT IGNORE INTO gd_forum_comment (id, post_id, zone_id, member_id, root_id, parent_id, reply_to_member_id, content, floor_no, like_count, status, create_by) VALUES
  (1, 1, 1, 2, 0, 0, NULL, '支持官方论坛上线！欢迎大家多来「复盘与技巧切磋」专区交流！', 1, 8, 0, 'app'),
  (2, 1, 1, 3, 1, 1, 2, '已加入技巧区，等大佬多发残局干货！', 1, 3, 0, 'app'),
  (3, 2, 2, 4, 0, 0, NULL, '太欧了吧！我打一个月才摸到一次四王😂', 1, 4, 0, 'app'),
  (4, 2, 2, 1, 0, 0, NULL, '恭喜恭喜！记得去赛事详情页领电子荣誉证书海报~', 2, 5, 0, 'app'),
  (5, 3, 2, 2, 0, 0, NULL, '推荐直接去「权威知识库」看《新手 3 分钟看懂 10 大牌型》，再刷几道「每日一题」顺便赚掼豆！', 1, 6, 0, 'app'),
  (6, 4, 3, 3, 0, 0, NULL, '学到了！以前看到剩 4 张就慌着甩炸，难怪总被反炸。', 1, 5, 0, 'app'),
  (7, 4, 3, 1, 0, 0, NULL, '非常标准的 3W 思路，已为本帖加精并奖励 20 掼豆！', 2, 7, 0, 'app'),
  (8, 5, 4, 1, 0, 0, NULL, '这两个都对，只是规则包口径不同：国标试行(CN_STD)升 2 级从 4 打起；国际版 39 条(INTL_2026 第11条)升 3 级从 5 打起，以当场竞赛规程为准。', 1, 12, 0, 'app');

-- 双向好友 & 1 条待处理申请
INSERT IGNORE INTO gd_friend (member_id, friend_id, alias, is_star, is_blocked, create_by) VALUES
  (1, 2, '江南牌王(搭档)', 1, 0, 'app'), (2, 1, '山城会长', 1, 0, 'app'),
  (1, 3, '茶馆老板',       0, 0, 'app'), (3, 1, '',        0, 0, 'app'),
  (1, 4, '',               0, 0, 'app'), (4, 1, '',        0, 0, 'app');

INSERT IGNORE INTO gd_friend_apply (id, from_member_id, to_member_id, hello_msg, source, status, create_by) VALUES
  (1, 5, 1, '您好，上周季度赛在 2 号桌同场竞技过，想加个好友约牌！', 'forum', 0, 'app');

-- 2 个官方群组 + 1 个好友单聊 + 1 个陌生人私信
INSERT IGNORE INTO gd_im_conv (id, conv_type, biz_key, last_msg_seq, last_msg_preview, last_msg_time, status, create_by) VALUES
  (1, 2, 'grp:1',   2, '江南牌王：周末沙坪坝交流赛大家记得提前 15 分钟签到哦~', NOW(), 0, 'app'),
  (2, 2, 'grp:2',   1, '系统：欢迎加入赛事交流群，裁判将在此同步轮次对阵与成绩。', DATE_SUB(NOW(), INTERVAL 30 MINUTE), 0, 'app'),
  (3, 1, 'c2c:1:2', 2, '明天下午 2 点新街口还是沙坪坝开局？', DATE_SUB(NOW(), INTERVAL 5 MINUTE), 0, 'app'),
  (4, 3, 'c2c:1:6', 1, '你好！在论坛看到你，周末校友赛可以一起组队吗？', DATE_SUB(NOW(), INTERVAL 12 MINUTE), 0, 'app');

INSERT IGNORE INTO gd_im_group (id, conv_id, name, group_type, ref_id, owner_id, notice, join_mode, max_members, member_count, mute_all, invite_code, status, create_by) VALUES
  (1, 1, '山城约掼官方交流总群', 3, 1, 1, '欢迎加入山城约掼！重庆市沙坪坝区掼牌运动协会官方交流群。以牌会友、文明竞技，严禁一切涉赌彩头与广告。', 0, 500, 6, 0, 'SCYG8888', 0, 'admin'),
  (2, 2, '赛事#5 现场选手交流群', 4, 5, 1, '本群用于本场瑞士轮积分赛对阵播报、签到提醒与成绩公示，争议请于赛后 30 分钟内联系裁判长。', 0, 200, 5, 0, 'EV0005', 0, 'admin');

INSERT IGNORE INTO gd_im_conv_member (conv_id, member_id, role, last_read_seq, unread_count, is_pinned, create_by) VALUES
  (1, 1, 2, 1, 1, 1, 'admin'), (1, 2, 1, 2, 0, 0, 'app'), (1, 3, 0, 0, 2, 0, 'app'), (1, 4, 0, 0, 2, 0, 'app'), (1, 5, 0, 0, 2, 0, 'app'), (1, 6, 0, 0, 2, 0, 'app'),
  (2, 1, 2, 1, 0, 0, 'admin'), (2, 2, 1, 1, 0, 0, 'app'), (2, 3, 0, 0, 1, 0, 'app'), (2, 4, 0, 0, 1, 0, 'app'), (2, 5, 0, 0, 1, 0, 'app'),
  (3, 1, 0, 1, 1, 0, 'app'),   (3, 2, 0, 2, 0, 0, 'app'),
  (4, 1, 0, 0, 1, 0, 'app'),   (4, 6, 0, 1, 0, 0, 'app');

INSERT IGNORE INTO gd_im_msg (id, conv_id, msg_seq, client_msg_id, sender_id, msg_type, content, status, create_by) VALUES
  (1, 1, 1, 'seed-1-1', 0, 5, '欢迎加入「山城约掼官方交流总群」！请共同维护绿色健康的竞技环境。', 0, 'system'),
  (2, 1, 2, 'seed-1-2', 2, 1, '周末沙坪坝交流赛大家记得提前 15 分钟签到哦~', 0, 'app'),
  (3, 2, 1, 'seed-2-1', 0, 5, '欢迎加入赛事交流群，裁判将在此同步轮次对阵与成绩。', 0, 'system'),
  (4, 3, 1, 'seed-3-1', 1, 1, '搭档，这周技巧区那篇 3W 复盘写得真不错！', 0, 'app'),
  (5, 3, 2, 'seed-3-2', 2, 1, '明天下午 2 点新街口还是沙坪坝开局？', 0, 'app'),
  (6, 4, 1, 'seed-4-1', 6, 1, '你好！在论坛看到你，周末校友赛可以一起组队吗？', 0, 'app');

SET FOREIGN_KEY_CHECKS = 1;
