<#
.SYNOPSIS
  智弈掼蛋竞技平台 v2.5 Windows 本地一键启动脚本（MySQL 8.4 + Spring Boot + PC 管理端 + 移动端 H5）
.DESCRIPTION
  - 自动在纯 ASCII 路径 ($env:LOCALAPPDATA\guandan-mysql84) 初始化 MySQL 8.4（规避中文路径导致 mysqld 启动异常）
  - 自动导入 guandan-v2/sql/guandan.sql（56 张数据表 + 完整演示数据）
  - 无本地 Redis 时后端自动降级为内存缓存；无 MinIO 时通过 STORAGE_TYPE=local 使用本地存储
  - 同时拉起后端(:8080)、PC管理端(:5173/admin/)、H5用户端(:5174/h5/)
#>
param(
  [string]$MysqlBin = "C:\Program Files\MySQL\MySQL Server 8.4\bin",
  [string]$JavaHome = "C:\Program Files\Java\jdk-17.0.4",
  [string]$NodeDir  = "D:\openclaw\node-v24.19.0-win-x64",
  [string]$DbPassword = "root123",
  [string]$DataDir = "$env:LOCALAPPDATA\guandan-mysql84"
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path

if (Test-Path $JavaHome) { $env:JAVA_HOME = $JavaHome; $env:PATH = "$JavaHome\bin;" + $env:PATH }
if (Test-Path $NodeDir)  { $env:PATH = "$NodeDir;" + $env:PATH }

# 1. 启动本地 MySQL 8.4（若 3306 尚未监听）
$mysqlUp = Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue
if (-not $mysqlUp) {
  if (-not (Test-Path "$MysqlBin\mysqld.exe")) {
    throw "未找到 MySQL 8.4：$MysqlBin\mysqld.exe，请先安装或传入 -MysqlBin 参数"
  }
  $needInit = -not (Test-Path "$DataDir\mysql")
  if ($needInit) {
    Write-Host "[1/4] 初始化 MySQL 8.4 数据目录 ($DataDir)..." -ForegroundColor Cyan
    New-Item -ItemType Directory -Force -Path $DataDir | Out-Null
    & "$MysqlBin\mysqld.exe" --no-defaults --initialize-insecure "--datadir=$DataDir" --console
  }
  Write-Host "[1/4] 启动 MySQL 8.4 (127.0.0.1:3306)..." -ForegroundColor Cyan
  Start-Process -FilePath "$MysqlBin\mysqld.exe" -WindowStyle Minimized -ArgumentList @(
    "--no-defaults", "--datadir=$DataDir", "--bind-address=127.0.0.1", "--port=3306",
    "--mysqlx=0", "--character-set-server=utf8mb4", "--collation-server=utf8mb4_general_ci",
    "--default-time-zone=+08:00"
  )
  for ($i = 0; $i -lt 20; $i++) {
    Start-Sleep -Seconds 1
    if (Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue) { break }
  }
  if ($needInit) {
    Write-Host "[1/4] 设置账号密码并导入 sql/guandan.sql（56 张表）..." -ForegroundColor Cyan
    & "$MysqlBin\mysql.exe" -h 127.0.0.1 -P 3306 -u root -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '$DbPassword'; CREATE USER IF NOT EXISTS 'root'@'127.0.0.1' IDENTIFIED BY '$DbPassword'; GRANT ALL PRIVILEGES ON *.* TO 'root'@'127.0.0.1' WITH GRANT OPTION; FLUSH PRIVILEGES; CREATE DATABASE IF NOT EXISTS guandan DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
    cmd /c """$MysqlBin\mysql.exe"" -h 127.0.0.1 -P 3306 -u root -p$DbPassword --default-character-set=utf8mb4 guandan < ""$Root\sql\guandan.sql"""
  }
} else {
  Write-Host "[1/4] MySQL 3306 已在运行，跳过启动。" -ForegroundColor Green
}

# 2. 启动 Spring Boot 后端 (:8080)
$jar = "$Root\server\target\guandan-server.jar"
if (-not (Test-Path $jar)) {
  throw "未找到 $jar，请先在 server 目录执行 mvn clean package -DskipTests"
}
if (-not (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue)) {
  Write-Host "[2/4] 启动 Spring Boot 后端 (http://localhost:8080)..." -ForegroundColor Cyan
  $cmd = "`$env:DB_PASSWORD='$DbPassword'; `$env:STORAGE_TYPE='local'; Set-Location '$Root\server'; & '$JavaHome\bin\java.exe' -jar '$jar' --management.health.redis.enabled=false"
  Start-Process powershell -WindowStyle Minimized -ArgumentList @("-NoExit", "-Command", $cmd)
} else {
  Write-Host "[2/4] 后端 8080 已在运行。" -ForegroundColor Green
}

# 3. 启动 PC 管理后台 (:5173/admin/)
if (-not (Get-NetTCPConnection -LocalPort 5173 -State Listen -ErrorAction SilentlyContinue)) {
  Write-Host "[3/4] 启动 PC 管理后台 (http://localhost:5173/admin/)..." -ForegroundColor Cyan
  Start-Process powershell -WindowStyle Minimized -ArgumentList @("-NoExit", "-Command", "`$env:PATH='$NodeDir;'+`$env:PATH; Set-Location '$Root\admin-web'; npm run dev")
}

# 4. 启动移动端 H5 (:5174/h5/)
if (-not (Get-NetTCPConnection -LocalPort 5174 -State Listen -ErrorAction SilentlyContinue)) {
  Write-Host "[4/4] 启动移动端 H5 (http://localhost:5174/h5/)..." -ForegroundColor Cyan
  Start-Process powershell -WindowStyle Minimized -ArgumentList @("-NoExit", "-Command", "`$env:PATH='$NodeDir;'+`$env:PATH; Set-Location '$Root\h5'; npm run dev")
}

Write-Host ""
Write-Host "================ 智弈掼蛋竞技平台 v2.5 已启动 ================" -ForegroundColor Green
Write-Host "PC 管理后台 : http://localhost:5173/admin/   (admin / admin123)"
Write-Host "移动端 H5   : http://localhost:5174/h5/      (13800000001 / Gd123456)"
Write-Host "横屏大屏    : http://localhost:5174/h5/#/screen/5"
Write-Host "后端 API    : http://localhost:8080/actuator/health"
Write-Host "==============================================================" -ForegroundColor Green
