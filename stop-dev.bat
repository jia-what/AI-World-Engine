@echo off
setlocal
cd /d "%~dp0"

echo Stopping processes on ports 8080 and 5173...
echo.

for /f "tokens=5" %%P in ('netstat -ano ^| findstr ":5173" ^| findstr "LISTENING"') do (
  echo Kill frontend PID %%P
  taskkill /PID %%P /F >nul 2>&1
)

for /f "tokens=5" %%P in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
  echo Kill backend PID %%P
  taskkill /PID %%P /F >nul 2>&1
)

echo.
echo Done. You can also close AI-Backend / AI-Frontend windows manually.
pause
