@echo off
cd /d "%~dp0.."
if exist data rmdir /s /q data
xcopy data_seed data /E /I /Y >nul
if exist data\.gitkeep del data\.gitkeep
echo data\ reset from data_seed\.
