@echo off
setlocal
cd /d "%~dp0"

echo ========================================
echo   AI English Learning - start
echo ========================================
echo.

rem JDK 17: taken from JAVA_HOME, or from the PATH when JAVA_HOME is not set.
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"

for %%T in (java mvn npm) do (
  where %%T >nul 2>&1
  if errorlevel 1 (
    echo [ERROR] %%T not found. Install it or add it to PATH.
    pause
    exit /b 1
  )
)

if not defined SPRING_DATASOURCE_PASSWORD (
  echo [WARN] SPRING_DATASOURCE_PASSWORD is not set. The backend will try MySQL without a password.
  echo.
)

rem The jar is started by a relative path: mvn spring-boot:run fails when the folder name has Chinese characters.
set "OPTIONS="
if exist "backend\src\main\resources\application-local.yml" (
  set "OPTIONS=--spring.profiles.active=local"
) else (
  echo [INFO] application-local.yml not found: AI replies are simulated and mail codes are written to the log.
  echo.
)

echo [1/3] Starting backend  http://localhost:8080
start "AI-Backend" /D "%~dp0backend" cmd /k "mvn -q -DskipTests package && java -jar target\ai-english-learning-backend-0.1.0-SNAPSHOT.jar %OPTIONS%"

echo [2/3] Starting frontend http://localhost:5173
start "AI-Frontend" /D "%~dp0frontend" cmd /k "(if not exist node_modules npm ci) && npm run dev"

echo [3/3] Waiting then opening browser...
timeout /t 25 /nobreak >nul
start "" "http://localhost:5173/"

echo.
echo Wait until the backend window shows: Started AiWorldEngineApplication
echo Close both windows to stop, or run stop-dev.bat
echo.
pause
