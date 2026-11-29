CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64) NOT NULL UNIQUE,
  password VARCHAR(128) NOT NULL,
  nickname VARCHAR(64) NOT NULL,
  phone VARCHAR(20),
  email VARCHAR(100),
  avatar VARCHAR(255),
  gender INT DEFAULT 0,
  dan_level INT DEFAULT 1,
  dan_name VARCHAR(32) DEFAULT '业余一段',
  total_points INT DEFAULT 100,
  member_card_type VARCHAR(20) DEFAULT 'NONE',
  member_expire_time DATETIME,
  invite_code VARCHAR(32) UNIQUE,
  invited_by BIGINT,
  status INT DEFAULT 1,
  remark VARCHAR(255),
  deleted INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  role_code VARCHAR(64) NOT NULL UNIQUE,
  role_name VARCHAR(64) NOT NULL,
  description VARCHAR(255),
  sort_order INT DEFAULT 0,
  status INT DEFAULT 1,
  deleted INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_menu (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  parent_id BIGINT NOT NULL DEFAULT 0,
  menu_name VARCHAR(64) NOT NULL,
  menu_type VARCHAR(4) NOT NULL,
  path VARCHAR(128),
  component VARCHAR(128),
  perm_code VARCHAR(100),
  icon VARCHAR(64),
  sort_order INT DEFAULT 0,
  visible INT DEFAULT 1,
  status INT DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_role_menu (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  role_id BIGINT NOT NULL,
  menu_id BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_dict_type (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  dict_name VARCHAR(100) NOT NULL,
  dict_type VARCHAR(100) NOT NULL UNIQUE,
  status INT DEFAULT 1,
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_dict_data (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  dict_type VARCHAR(100) NOT NULL,
  dict_label VARCHAR(100) NOT NULL,
  dict_value VARCHAR(100) NOT NULL,
  css_class VARCHAR(64) DEFAULT 'info',
  sort_order INT DEFAULT 0,
  status INT DEFAULT 1,
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_config (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  config_name VARCHAR(100) NOT NULL,
  config_key VARCHAR(100) NOT NULL UNIQUE,
  config_value VARCHAR(500) NOT NULL,
  config_group VARCHAR(64) DEFAULT 'SYSTEM',
  built_in INT DEFAULT 1,
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_login_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64) NOT NULL,
  ip_addr VARCHAR(64),
  location VARCHAR(128) DEFAULT '内网/本地',
  browser VARCHAR(64),
  os VARCHAR(64),
  status INT DEFAULT 1,
  message VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_oper_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  module VARCHAR(64) NOT NULL,
  business_type VARCHAR(32) NOT NULL,
  oper_name VARCHAR(64),
  request_method VARCHAR(16),
  request_url VARCHAR(255),
  ip_addr VARCHAR(64),
  request_params TEXT,
  summary VARCHAR(255),
  cost_ms BIGINT DEFAULT 0,
  status INT DEFAULT 1,
  error_msg VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_error_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  module VARCHAR(64) DEFAULT '系统核心',
  request_url VARCHAR(255),
  request_method VARCHAR(16),
  exception_type VARCHAR(128),
  error_summary VARCHAR(500) NOT NULL,
  stack_trace CLOB,
  oper_name VARCHAR(64),
  ip_addr VARCHAR(64),
  severity VARCHAR(16) DEFAULT 'ERROR',
  resolved INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_job (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  job_name VARCHAR(100) NOT NULL,
  job_group VARCHAR(64) DEFAULT 'SYSTEM',
  invoke_target VARCHAR(128) NOT NULL,
  cron_expression VARCHAR(64) NOT NULL,
  status INT DEFAULT 1,
  last_run_time DATETIME,
  last_run_result VARCHAR(255),
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_job_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  job_id BIGINT NOT NULL,
  job_name VARCHAR(100) NOT NULL,
  invoke_target VARCHAR(128),
  status INT DEFAULT 1,
  duration_ms BIGINT DEFAULT 0,
  output_message VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_service_monitor (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  service_code VARCHAR(64) NOT NULL UNIQUE,
  service_name VARCHAR(100) NOT NULL,
  endpoint VARCHAR(128),
  status VARCHAR(16) DEFAULT 'UP',
  auto_recover INT DEFAULT 1,
  recover_count INT DEFAULT 0,
  response_ms BIGINT DEFAULT 0,
  last_check_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  last_recover_time DATETIME,
  health_detail VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_base (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  base_name VARCHAR(128) NOT NULL,
  city VARCHAR(64) DEFAULT '南京市',
  address VARCHAR(255) NOT NULL,
  longitude DECIMAL(10,6) DEFAULT 118.796877,
  latitude DECIMAL(10,6) DEFAULT 32.060255,
  contact_name VARCHAR(64),
  contact_phone VARCHAR(32),
  table_count INT DEFAULT 12,
  open_hours VARCHAR(64) DEFAULT '09:00-22:30',
  cover_url VARCHAR(255),
  default_free_times INT DEFAULT 6,
  recommend_flag INT DEFAULT 1,
  rating DECIMAL(2,1) DEFAULT 4.9,
  intro VARCHAR(500),
  status INT DEFAULT 1,
  deleted INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_base_apply (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  apply_user_id BIGINT,
  apply_user_name VARCHAR(64),
  base_name VARCHAR(128) NOT NULL,
  city VARCHAR(64),
  address VARCHAR(255) NOT NULL,
  longitude DECIMAL(10,6),
  latitude DECIMAL(10,6),
  contact_name VARCHAR(64) NOT NULL,
  contact_phone VARCHAR(32) NOT NULL,
  table_count INT DEFAULT 10,
  license_url VARCHAR(255),
  intro VARCHAR(500),
  audit_status INT DEFAULT 0,
  audit_remark VARCHAR(255),
  audit_by VARCHAR(64),
  audit_time DATETIME,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_match (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(128) NOT NULL,
  base_id BIGINT NOT NULL,
  base_name VARCHAR(128) NOT NULL,
  creator_id BIGINT NOT NULL,
  creator_name VARCHAR(64) NOT NULL,
  match_time DATETIME NOT NULL,
  max_players INT NOT NULL DEFAULT 4,
  current_players INT NOT NULL DEFAULT 1,
  min_dan_level INT DEFAULT 1,
  remark VARCHAR(500),
  status INT DEFAULT 0,
  notify_sent INT DEFAULT 0,
  notify_log VARCHAR(500),
  share_code VARCHAR(32),
  deleted INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_match_signup (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  match_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  user_dan_name VARCHAR(32) DEFAULT '业余一段',
  subscribe_notify INT DEFAULT 1,
  notified_flag INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_member_order (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_no VARCHAR(64) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  card_type VARCHAR(20) NOT NULL,
  card_name VARCHAR(64) NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  grant_times_per_base INT NOT NULL DEFAULT 5,
  pay_status INT DEFAULT 1,
  pay_channel VARCHAR(32) DEFAULT 'WECHAT',
  pay_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_member_base_quota (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  base_id BIGINT NOT NULL,
  base_name VARCHAR(128) NOT NULL,
  card_type VARCHAR(20) DEFAULT 'CARD_211',
  total_times INT NOT NULL DEFAULT 0,
  used_times INT NOT NULL DEFAULT 0,
  remaining_times INT NOT NULL DEFAULT 0,
  expire_time DATETIME,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_verify_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  verify_code VARCHAR(64) NOT NULL,
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  base_id BIGINT NOT NULL,
  base_name VARCHAR(128) NOT NULL,
  verify_times INT NOT NULL DEFAULT 1,
  before_remaining INT DEFAULT 0,
  after_remaining INT DEFAULT 0,
  verify_type VARCHAR(20) NOT NULL DEFAULT 'SCAN',
  operator_name VARCHAR(64) NOT NULL,
  remark VARCHAR(255),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_tournament (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(128) NOT NULL,
  season_name VARCHAR(64) DEFAULT '2026秋季赛季',
  base_id BIGINT,
  base_name VARCHAR(128),
  cover_url VARCHAR(255),
  start_time DATETIME NOT NULL,
  end_time DATETIME,
  max_participants INT DEFAULT 128,
  current_participants INT DEFAULT 0,
  reward_points INT DEFAULT 300,
  dan_promotion_rule VARCHAR(255) DEFAULT '前16名获得官方段位晋升资格',
  description TEXT,
  status INT DEFAULT 1,
  deleted INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_tournament_signup (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tournament_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  user_dan_name VARCHAR(32) DEFAULT '业余一段',
  earned_points INT DEFAULT 0,
  rank_no INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_course (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(128) NOT NULL,
  category VARCHAR(32) DEFAULT '进阶实训',
  instructor VARCHAR(64) NOT NULL,
  base_id BIGINT,
  base_name VARCHAR(128),
  cover_url VARCHAR(255),
  schedule_time DATETIME NOT NULL,
  lesson_hours INT DEFAULT 8,
  max_students INT DEFAULT 40,
  current_students INT DEFAULT 0,
  summary TEXT,
  status INT DEFAULT 1,
  deleted INT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_course_signup (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  course_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_score_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  tournament_id BIGINT,
  tournament_title VARCHAR(128) DEFAULT '日常官方定级赛',
  change_points INT NOT NULL,
  after_points INT NOT NULL,
  before_dan VARCHAR(32),
  after_dan VARCHAR(32),
  reason VARCHAR(255),
  operator_name VARCHAR(64) DEFAULT 'system',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_banner (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(128) NOT NULL,
  subtitle VARCHAR(200),
  image_url VARCHAR(255) NOT NULL,
  target_type VARCHAR(32) DEFAULT 'TOURNAMENT',
  target_id BIGINT,
  sort_order INT DEFAULT 0,
  status INT DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_coupon (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  coupon_code VARCHAR(64) NOT NULL UNIQUE,
  coupon_name VARCHAR(100) NOT NULL,
  coupon_type VARCHAR(32) DEFAULT 'INVITE_FREE',
  user_id BIGINT NOT NULL,
  user_nickname VARCHAR(64) NOT NULL,
  applicable_base VARCHAR(128) DEFAULT '全国官方合作基地通用',
  status INT DEFAULT 0,
  expire_time DATETIME NOT NULL,
  used_time DATETIME,
  source_desc VARCHAR(128),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS gd_invite_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  inviter_id BIGINT NOT NULL,
  inviter_name VARCHAR(64) NOT NULL,
  invitee_id BIGINT NOT NULL,
  invitee_name VARCHAR(64) NOT NULL,
  invite_code VARCHAR(32) NOT NULL,
  reward_status INT DEFAULT 1,
  inviter_coupon_code VARCHAR(64),
  invitee_coupon_code VARCHAR(64),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);
