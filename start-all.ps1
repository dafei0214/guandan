$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$javaExe = "C:\Program Files\Java\jdk-17.0.4\bin\java.exe"
if (!(Test-Path $javaExe)) { $javaExe = "java" }

Write-Host "1/3 启动 Spring Boot 3 后端服务 (http://localhost:8088)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\backend'; & '$javaExe' -jar target\guandan-backend-1.0.0.jar --spring.profiles.active=local"

Write-Host "2/3 启动 PC 管理后台 (http://localhost:5173)..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\frontend-pc'; npm run dev"

Write-Host "3/3 启动 Apple 风格移动端 H5 (http://localhost:5174)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\frontend-h5'; npm run dev"

Write-Host "全部服务已在新窗口启动！默认管理员: admin / admin123" -ForegroundColor Magenta
