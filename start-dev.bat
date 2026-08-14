@echo off
setlocal
cd /d "%~dp0"

echo ========================================
echo   AI English Learning - start
echo ========================================
echo.

set "JAVA_HOME=C:\Program Files\Java\jdk-17.0.2"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist "%JAVA_HOME%\bin\java.exe" (
  echo [ERROR] JDK 17 not found: %JAVA_HOME%
  echo Edit JAVA_HOME in start-dev.bat if needed.
  pause
  exit /b 1
)

where mvn >nul 2>&1
if errorlevel 1 (
  echo [ERROR] mvn not found. Add Maven to PATH.
  pause
  exit /b 1
)

where npm >nul 2>&1
if errorlevel 1 (
  echo [ERROR] npm not found. Install Node.js.
  pause
  exit /b 1
)

if not exist "%~dp0backend\src\main\resources\application-local.yml" (
  echo [WARN] application-local.yml not found - backend may use mock.
  echo        Copy application-local.yml.example and set API key for DeepSeek.
  echo.
)

echo [1/3] Starting backend  http://localhost:8080  (profile: local)
start "AI-Backend" /D "%~dp0backend" cmd /k "set JAVA_HOME=C:\Program Files\Java\jdk-17.0.2&& set PATH=%JAVA_HOME%\bin;%PATH%&& echo Backend starting with profile=local ...&& mvn spring-boot:run "-Dspring-boot.run.profiles=local""

echo [2/3] Starting frontend http://localhost:5173
start "AI-Frontend" /D "%~dp0frontend" cmd /k "echo Frontend starting...&& npm run dev"

echo [3/3] Waiting then opening browser...
timeout /t 15 /nobreak >nul
start "" "http://localhost:5173/"

echo.
echo Opened two windows: AI-Backend and AI-Frontend
echo Backend uses spring.profiles.active=local
echo Wait until backend shows: Started AiWorldEngineApplication
echo Wait until frontend shows: http://localhost:5173/
echo Close those windows to stop, or run stop-dev.bat
echo.
pause