@echo off
rem Builds everything and starts it in Docker. See README.md.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0deploy\deploy.ps1"
if errorlevel 1 echo.
pause
