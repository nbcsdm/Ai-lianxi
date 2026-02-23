@echo off
chcp 65001 >nul
title AI 智能问答系统 - 一键停止
color 0C

echo ============================================
echo    AI 智能问答系统 - 停止所有服务
echo ============================================
echo.

:: 停止占用 8081 端口的后端
echo [1/3] 停止后端...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :8081 ^| findstr LISTENING') do (
    taskkill /PID %%a /F >nul 2>&1
)
echo       后端已停止
echo.

:: 停止占用 3000 端口的前端
echo [2/3] 停止前端...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :3000 ^| findstr LISTENING') do (
    taskkill /PID %%a /F >nul 2>&1
)
echo       前端已停止
echo.

:: 停止 Redis
echo [3/3] 停止 Redis...
taskkill /IM redis-server.exe /F >nul 2>&1
echo       Redis 已停止
echo.

echo ============================================
echo    所有服务已停止
echo ============================================
echo.
pause
