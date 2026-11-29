#!/usr/bin/env bash
# 一键构建：后端 jar + PC 管理端 + H5 用户端
set -e
cd "$(dirname "$0")/.."
(cd server && mvn -q -B -DskipTests package)
(cd admin-web && npm install && npm run build)
(cd h5 && npm install && npm run build)
echo "构建完成：server/target/guandan-server.jar, admin-web/dist, h5/dist"
