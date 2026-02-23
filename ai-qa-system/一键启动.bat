@echo off
chcp 65001 >nul
title AI 智能问答系统 - 一键启动
color 0A

echo ============================================
echo    AI 智能问答系统 - 一键启动
echo ============================================
echo.

:: 设置环境变量
set JAVA_HOME=D:\Java\Java 21
set PATH=%JAVA_HOME%\bin;D:\apache-maven-3.9.12\bin;D:\node;%PATH%

:: 1. 启动 Redis
echo [1/3] 启动 Redis...
start /MIN "Redis" "D:\phpstudy_pro\Extensions\redis3.0.504\redis-server.exe" "D:\phpstudy_pro\Extensions\redis3.0.504\redis.windows.conf"
timeout /t 2 /nobreak >nul
echo       Redis 已启动 (端口 6379)
echo.

:: 2. 启动后端
echo [2/3] 启动后端 (Spring Boot)...
cd /d d:\AI-lianxi\ai-qa-system\backend
start "后端-SpringBoot" cmd /k "set JAVA_HOME=D:\Java\Java 21 && set PATH=%JAVA_HOME%\bin;D:\apache-maven-3.9.12\bin;%PATH% && mvn spring-boot:run"
echo       后端启动中... (端口 8081)
echo.

:: 3. 启动前端
echo [3/3] 启动前端 (React)...
cd /d d:\AI-lianxi\ai-qa-system\frontend
start "前端-React" cmd /k "set PATH=D:\node;%PATH% && npm.cmd start"
echo       前端启动中... (端口 3000)
echo.

echo ============================================
echo    全部服务已启动！
echo    前端地址: http://localhost:3000
echo    后端地址: http://localhost:8081
echo    Redis:   localhost:6379
echo ============================================
echo.
echo    浏览器会自动打开，如未打开请手动访问:
echo    http://localhost:3000
echo.
echo    关闭此窗口不会影响服务运行
echo    要停止所有服务，请运行"一键停止.bat"
echo.
pause
