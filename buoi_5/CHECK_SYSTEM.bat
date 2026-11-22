@echo off
chcp 65001 > nul
title SOA Buổi 5 - Tự động Chạy & Kiểm tra Lỗi Ngầm Reporting Service
cd /d "%~dp0demo"
powershell -NoProfile -ExecutionPolicy Bypass -File "run_buoi5_and_diagnose.ps1"
echo.
pause

