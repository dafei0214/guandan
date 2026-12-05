# 掼蛋小程序 · 竞技约局与会员服务平台

一套完整可运行的掼蛋竞技服务系统：**用户端（移动端 H5，后续可平移为微信小程序）** + **PC 管理后台** + **SpringBoot 后端**。
平台定位为纯竞技积分段位服务：约搭子（含约局信用体系、智能推荐、局后战绩与互评、牌友关系）、赛事与认证课程（含现场编排、扫码录分、实时榜单）、段位积分排行、基地会员卡与核销、牌桌时段预约、邀请裂变。**不涉及任何现金提现与赌博内容。**

| 端 | 技术栈 | 访问地址（默认） |
|---|---|---|
| 后端服务 | Java 17 · Spring Boot 3.3 · MyBatis-Plus · MySQL 8 · Redis · MinIO | `http://host:8080/api` |
| PC 管理后台 | Vue 3 · Vite · Element Plus · Pinia · ECharts | `http://host/admin/` |
| 移动端 H5 | Vue 3 · Vite · Vant 4（苹果风格） | `http://host/h5/` |

## 目录结构

```
guandan/
├── server/        后端（SpringBoot），入口 com.guandan.GuandanApplication
├── admin-web/     PC 管理后台（Vue3 + Element Plus）
├── h5/            移动端 H5 用户端（Vue3 + Vant）
├── sql/           数据库脚本 guandan.sql（建表 + 字典 + 菜单权限 + 演示数据）
├── deploy/        Docker Compose / Nginx / systemd / 构建脚本
└── docs/          设计文档（功能清单、架构、数据库、原型、UI 规范、假设说明）与界面截图
```

## 演示账号

| 端 | 账号 | 密码 | 说明 |
|---|---|---|---|
| PC 后台 | admin | admin123 | 超级管理员（全部权限） |
| PC 后台 | yunying | Gd123456 | 运营人员（业务模块） |
| PC 后台 | kefu | Gd123456 | 客服审核（入驻审核、核销等） |
| PC 后台 | baseowner | Gd123456 | 基地馆长（绑定“基地1”，只能看到并核销本基地的持卡、订单、核销记录、约局、牌桌与牌桌预约） |
| H5 用户端 | 13800000001 | Gd123456 | 演示会员「掼蛋王老张」，同时是“南京新街口掼蛋竞技馆”负责人（可体验老板核销） |
| H5 用户端 | 13800000002 ~ 13800000030 | Gd123456 | 其他演示会员 |

登录均需输入 4 位数字图形验证码。

**P0 新功能体验路径**（演示数据已就绪）：
- 赛事编排计分：后台“赛事课程 → 编排计分”选“太湖杯团体邀请赛”（第 1 轮进行中，4 桌分别为已确认/待确认/待录分）；H5 用 13800000001（鼓楼队）打开赛事详情 → 实时榜单 → 录入本桌成绩，再换 4 号桌对方账号确认。
- 约局信用：H5“我的 → 约局信用分”；13800000024（信用 55）发起或报名约局会被拦截；后台“约搭子 → 信用记录”可处理申诉中的记录。
- 牌桌预约：H5 基地详情 → 预约牌桌；满员约局详情页发起人可一键锁桌；老板端核销时可看到今日预约并签到。

**P1 新功能体验路径**（13800000001）：
- 局后战绩与互评：打开约局“昨晚复盘局”，登记战绩、评价牌友；“我的”头像进入个人主页查看战绩和评价。
- 智能推荐：约搭子页点“为你”，或在首页看“附近即将开局”；“明晚牌友局”里可邀请牌友。
- 牌友关系：“我的 → 我的牌友”；赛事“苏州观前双人搭档赛”中有一条待确认的组队邀请。
- 段位联动：赛事积分或约局积分达到门槛即自动晋级，可在“段位积分”和后台“段位记录”查看。后台登录页标题旁的 ? 图标可查看并一键填入演示账号。

**P2 新功能体验路径**（13800000001）：
- 签到与掼豆：“我的 → 每日签到领掼豆”，已连签 4 天，今天签到 +5；读学堂文章、评价牌友等任务得豆，攒够 100 豆可兑换畅玩券。
- 续费提醒：“会员中心”顶部提示 211 卡仅剩 2 次、5 天后到期，点“去续费”自动选好卡种和基地；消息里也有两条提醒。
- 拼团与限时活动：首页“拼团开卡”进入活动专区，“姑苏雅雅的团”还差 1 人，参团支付后立即成团发卡；“双十二限时领券”可领 1 张。后台“营销管理 → 营销活动 / 拼团记录 / 裂变数据”查看。
- 掼蛋学堂：首页“掼蛋学堂”，文章底部可直达配套认证课程；课程详情页也会列出课前预习文章。
- 不做储值余额（合规原因，见 00 文档 A28）。

## 高可用与容灾要点

- **空库自动建表**：应用启动时若检测到数据库为空（无 `sys_user` 表），自动执行内置的 `db/guandan.sql` 完成建表和演示数据初始化；可用环境变量 `DB_AUTO_INIT=false` 关闭。
- **Redis 自动降级**：Redis 不可达时会话、验证码等缓存自动切到本地内存缓存，服务不中断；每 30 秒探测一次，恢复后自动切回。
- **服务守护与自动恢复**：“服务健康检查”任务每分钟对 MySQL、Redis、文件存储、定时任务调度器、磁盘、JVM 逐项探活；异常时按监控项开关执行恢复动作（重建连接池、重置 Redis 连接、重建存储目录、重新注册定时任务、清理磁盘、触发 GC）并复检，结果和恢复次数在“系统监控 → 服务监控”和首页展示，支持手动恢复与故障演练。

## 快速开始（Docker 一键部署，推荐）

```bash
cd deploy
# 1. 构建前端静态资源（需 Node 18+）
(cd ../admin-web && npm install && npm run build)
(cd ../h5 && npm install && npm run build)
# 2. 启动 MySQL / Redis / MinIO / 后端 / Nginx（首次启动自动导入 sql/guandan.sql）
DB_PASSWORD='请设置强密码' MINIO_SECRET_KEY='请设置强密码' docker compose up -d --build
```

启动后访问 `http://服务器IP/admin/`（后台）与 `http://服务器IP/h5/`（用户端）。所有容器均配置 `restart: always`，宕机或服务器重启后自动恢复。

## 本地开发

```bash
# 数据库
mysql -uroot -p < sql/guandan.sql           # 自动创建 guandan 库、全部表与演示数据
# 后端（默认连接 127.0.0.1 的 MySQL/Redis/MinIO，可通过环境变量覆盖）
cd server && mvn spring-boot:run
#   没有 MinIO 时：STORAGE_TYPE=local mvn spring-boot:run   （文件存到 ./data/upload）
# PC 后台（http://localhost:5173/admin/）
cd admin-web && npm install && npm run dev
# H5 用户端（http://localhost:5174/h5/，建议浏览器切换为手机模式）
cd h5 && npm install && npm run dev -- --port 5174
```

后端环境变量：`DB_HOST DB_PORT DB_NAME DB_USER DB_PASSWORD REDIS_HOST REDIS_PORT REDIS_PASSWORD STORAGE_TYPE MINIO_ENDPOINT MINIO_ACCESS_KEY MINIO_SECRET_KEY MINIO_BUCKET LOG_PATH TEMP_PATH`，示例见 `deploy/guandan.env.example`。

非 Docker 部署可用 `deploy/guandan.service`（systemd，`Restart=always`）守护后端，Nginx 配置参考 `deploy/nginx.conf`（将 `proxy_pass` 改为 `http://127.0.0.1:8080`）。

## 文档索引

- [00 需求理解与假设说明](docs/00-需求理解与假设说明.md)
- [01 功能清单](docs/01-功能清单.md)
- [02 架构设计](docs/02-架构设计.md)
- [03 数据库设计](docs/03-数据库设计.md)
- [04 原型设计（页面结构与流程）](docs/04-原型设计.md)
- [05 UI 设计规范与界面截图](docs/05-UI设计规范.md)
- [06 部署与运维手册](docs/06-部署与运维手册.md)
