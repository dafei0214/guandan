# 智弈掼蛋竞技平台（PC运营管理后台 + Apple风格移动端H5）

> **另附一套完整实现：[`guandan-v2/`](guandan-v2/README.md)**（Spring Boot 3.3 + Vue 3 + Vant 4 + MySQL 8 + Redis + MinIO，含 PC 管理后台、Apple 风格 H5、35 张表脚本、Docker 部署与中文设计文档）。两套代码相互独立，可分别运行对比。


> 技术栈：**Java 17 + Spring Boot 3.2.5 + MyBatis-Plus 3.5.7 + Vue 3 + TypeScript + Element Plus + Vant 4 + ECharts + MySQL 8 + Redis 7 + MinIO**
>
> 合规承诺：全系统严格遵守微信“棋牌/掼蛋”绿色智力竞技审核要求，内置合规敏感词拦截，**零提现、零筹码、零涉赌字眼**，专注竞技积分、官方段位、线下基地次卡与认证课程运营。

---

## 一、交付物目录结构

```text
e:\WorkBuddy\掼蛋小程序\
├── docs/
│   ├── 01-原型设计.md                 # 系统信息架构、PC端与H5端交互原型及流程时序图
│   ├── 02-UI设计规范.md               # PC企业极简风 + H5 Apple iOS 18风格双主题设计规范
│   ├── 03-功能清单梳理.md             # 完整模块、页面、按钮级权限与预置角色清单
│   ├── 04-数据库设计.md               # ER图、27张表结构说明与索引优化设计
│   ├── 05-系统架构设计.md             # 分层架构、30天认证、RBAC、缓存存储容灾与自愈监控架构
│   └── prototype-preview.html         # 浏览器双击即可预览的交互式高保真双端原型页
├── database/
│   ├── 01_schema_mysql8.sql           # MySQL 8.0+ 完整建表DDL脚本（27张表）
│   └── 02_seed_data.sql               # MySQL 8 预置角色/字典/参数初始化脚本
├── backend/                           # Java Spring Boot 3 后端服务（默认端口 8088）
├── frontend-pc/                       # Vue 3 + Element Plus PC管理后台（默认端口 5173）
├── frontend-h5/                       # Vue 3 + Vant 4 Apple风格移动端H5（默认端口 5174）
├── docker-compose.yml                 # MySQL 8.4 + Redis 7 + MinIO 一键基础设施编排
└── start-all.ps1                      # Windows 一键启动后端 + PC端 + H5端脚本
```

---

## 二、快速启动指南

### 方式 A：本地零依赖即时演示模式（推荐快速体验）
本地模式自动采用兼容 MySQL 8 语法的持久化本地库，首次启动自动初始化全量权限树、111名选手、16家合作基地、28场约局、会员211/985次卡、112条积分流水、三大日志与自愈守护任务：

```powershell
# 1. 启动后端（JDK 17，端口 8088）
cd backend
java -jar target/guandan-backend-1.0.0.jar --spring.profiles.active=local

# 2. 启动 PC 管理后台（端口 5173）
cd frontend-pc
npm run dev

# 3. 启动 Apple 风格移动端 H5（端口 5174）
cd frontend-h5
npm run dev
```

### 方式 B：标准生产架构部署（MySQL 8 + Redis 7 + MinIO）
```bash
# 1. 一键拉起 MySQL 8.4 + Redis 7 + MinIO
docker-compose up -d

# 2. 使用 prod Profile 启动后端
java -jar backend/target/guandan-backend-1.0.0.jar --spring.profiles.active=prod
```

---

## 三、默认演示账号与访问地址

| 入口 | 访问地址 | 角色 | 账号 | 密码 |
| :--- | :--- | :--- | :--- | :--- |
| **PC 运营管理后台** | http://localhost:5173 | 超级管理员 | `admin` | `admin123` |
| **PC 运营管理后台** | http://localhost:5173 | 平台运营专员 | `operator` | `123456` |
| **PC 运营管理后台** | http://localhost:5173 | 合作基地馆长 | `baseowner` | `123456` |
| **Apple 风格移动端 H5** | http://localhost:5174 | 普通竞技会员 | `player01` | `123456` |
| **后端 API 健康探针** | http://localhost:8088/api/health | - | - | - |

---

## 四、核心约束落地自检清单
- [x] **完善系统管理**：用户管理（含模板下载/导入/导出）、角色与页面+按钮级权限树配置、三大日志（登录/操作/异常监控 · 友好展示 · 一键清空 · 导出）、字典管理、预置参数配置、定时任务（启停/立即执行/日志一键清空/定时清理磁盘任务/服务运行监控与自动启动恢复）。
- [x] **完善登录与安全**：密码显示/隐藏、4位纯数字图形验证码、保存密码30天、缓存登录状态30天；右上角用户图标下拉严格包含「修改密码」「退出登录」。
- [x] **PC 端严苛单屏交互**：严格两级左侧菜单（一级不可选中）、单屏工作台、全部列表页单屏零外层滚动条、均匀列宽、长文字 `...` 省略、问号 `?` 点击弹出提示、点击ID/名称弹出加宽详情页、弹窗点击外部区域不关闭、高频操作直显+多余操作收进 `...`、默认每页10条且默认按提交时间降序、详尽分页提供至少10个页码快捷入口、浅色/深色/跟随系统三态切换。
- [x] **移动端 H5 Apple 风格**：4大毛玻璃底部导航栏（首页/约搭子/赛事/我的）、无分页组件、全量下拉刷新 + 上滑触底自动加载下一页、浅色/深色/跟随系统三态切换、覆盖约搭子满员微信订阅通知、985/211按基地剩余次数、邀请裂变双方得免费券及基地入驻申请全流程。
