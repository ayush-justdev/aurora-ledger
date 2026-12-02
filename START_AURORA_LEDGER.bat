@echo off
setlocal enabledelayedexpansion

REM ====================================================================
REM  AURORA LEDGER - One-Click Automated System Launcher
REM  Automated Right to Be Forgotten Compliance Engine
REM ====================================================================

title AURORA LEDGER - System Launcher
cls

echo ====================================================================
echo   AURORA LEDGER - ONE-CLICK SYSTEM STARTUP
echo   Privacy Compliance ^& Data Governance Platform
echo ====================================================================
echo.

set "ROOT_DIR=%~dp0"
if "%ROOT_DIR:~-1%"=="\" set "ROOT_DIR=%ROOT_DIR:~0,-1%"

set "TEMP_DIR=%TEMP%\aurora_launcher"
if not exist "%TEMP_DIR%" mkdir "%TEMP_DIR%" >nul 2>&1

REM --------------------------------------------------------------------
REM 1. Verify Java 11 Availability
REM --------------------------------------------------------------------
echo [1/8] Verifying Java 11 runtime environment...
set "JAVA_CMD="

if exist "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe" (
    set "JAVA_CMD=C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe"
    goto :found_java
)

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" (
        set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
        goto :found_java
    )
)

where java >nul 2>&1
if %ERRORLEVEL% equ 0 (
    set "JAVA_CMD=java"
    goto :found_java
)

echo.
echo [ERROR] No suitable Java 11 runtime found.
echo Please install JDK 11 LTS or set the JAVA_HOME environment variable.
echo.
pause
exit /b 1

:found_java
echo       Using Java runtime: "%JAVA_CMD%"
"%JAVA_CMD%" -version 2>&1 | findstr /i "version"
echo       [OK] Java runtime available.
echo.

REM --------------------------------------------------------------------
REM 2. Verify Node.js Availability
REM --------------------------------------------------------------------
echo [2/8] Verifying Node.js environment...
where node >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] Node.js runtime - node.exe - not found on PATH.
    echo Please install Node.js v18+ to host the frontend static server.
    echo.
    pause
    exit /b 1
)

for /f "tokens=*" %%v in ('node -v 2^>nul') do set "NODE_VER=%%v"
echo       Using Node.js version: %NODE_VER%
echo       [OK] Node.js available.
echo.

REM --------------------------------------------------------------------
REM 3. Verify Backend Configurations & JDBC Driver
REM --------------------------------------------------------------------
echo [3/8] Verifying backend configuration and dependencies...

if not exist "%ROOT_DIR%\backend\lib\ojdbc11.jar" (
    echo.
    echo [ERROR] Required Oracle JDBC driver not found:
    echo "%ROOT_DIR%\backend\lib\ojdbc11.jar"
    echo.
    pause
    exit /b 1
)

if not exist "%ROOT_DIR%\backend\.env" (
    if exist "%ROOT_DIR%\.env" (
        copy "%ROOT_DIR%\.env" "%ROOT_DIR%\backend\.env" >nul 2>&1
    ) else (
        echo [WARN] backend\.env not found. Using default environment configuration.
    )
)

if not exist "%ROOT_DIR%\backend\bin\com\aurora\ledger\Main.class" (
    echo       Compiled classes not found. Performing safe initial build...
    call "%ROOT_DIR%\backend\build.bat"
    if !ERRORLEVEL! neq 0 (
        echo.
        echo [ERROR] Backend build failed. Cannot proceed with startup.
        echo.
        pause
        exit /b 1
    )
) else (
    echo       Compiled backend bytecode verified - rebuild skipped.
)
echo       [OK] Backend configuration and dependencies verified.
echo.

REM --------------------------------------------------------------------
REM 4. Check Oracle AI Database 26ai (FREEPDB1) Accessibility
REM --------------------------------------------------------------------
echo [4/8] Probing Oracle AI Database 26ai - FREEPDB1 connectivity...
"%JAVA_CMD%" -cp "%ROOT_DIR%\backend\bin;%ROOT_DIR%\backend\lib\ojdbc11.jar" com.aurora.ledger.LiveJdbcTest > "%TEMP_DIR%\jdbc_probe.log" 2>&1
if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] Oracle Database FREEPDB1 is NOT accessible on localhost:1521.
    echo.
    echo Diagnostic Output:
    type "%TEMP_DIR%\jdbc_probe.log"
    echo.
    echo Action Required:
    echo 1. Ensure the Oracle AI Database 26ai service is started.
    echo 2. Ensure the TNS listener service is active on port 1521.
    echo 3. Verify container FREEPDB1 is open.
    echo.
    pause
    exit /b 1
)
echo       [OK] Oracle Database 26ai FREEPDB1 verified CONNECTED.
echo.

REM --------------------------------------------------------------------
REM 5. Inspect Port 8080 & Backend Status
REM --------------------------------------------------------------------
echo [5/8] Checking Java REST Backend status on port 8080...
set "BACKEND_ALREADY_RUNNING=0"

curl -s -f -m 2 http://127.0.0.1:8080/api/health > "%TEMP_DIR%\backend_probe.json" 2>nul
if !ERRORLEVEL! equ 0 (
    findstr /i "\"status\": \"UP\"" "%TEMP_DIR%\backend_probe.json" >nul 2>&1
    if !ERRORLEVEL! equ 0 (
        findstr /i "\"database\": \"CONNECTED\"" "%TEMP_DIR%\backend_probe.json" >nul 2>&1
        if !ERRORLEVEL! equ 0 set "BACKEND_ALREADY_RUNNING=1"
    )
)

if !BACKEND_ALREADY_RUNNING! equ 1 (
    echo       [OK] Backend is ALREADY running on port 8080 and healthy.
) else (
    netstat -ano > "%TEMP_DIR%\netstat_cache.txt" 2>nul
    set "PORT_8080_OCCUPIED=0"
    for /f "tokens=2,3,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_cache.txt"') do (
        if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "PORT_8080_OCCUPIED=1"
        if "%%b"=="[::]:0" if not "%%c"=="0" set "PORT_8080_OCCUPIED=1"
    )
    if !PORT_8080_OCCUPIED! equ 1 (
        echo.
        echo [CONFLICT] Port 8080 is already occupied by an UNRELATED application.
        echo Aurora Ledger backend cannot bind to port 8080.
        echo.
        echo Active connection on port 8080:
        findstr ":8080" "%TEMP_DIR%\netstat_cache.txt"
        echo.
        echo Action Required:
        echo Please free port 8080 or stop the conflicting application before launching.
        echo.
        pause
        exit /b 1
    )
    echo       Port 8080 is free. Spawning Java REST backend service...
    start "AURORA LEDGER - Backend - Port 8080" /D "%ROOT_DIR%\backend" cmd /k run.bat
    echo       Backend launch command issued in separate persistent window.
)
echo.

REM --------------------------------------------------------------------
REM 6. Inspect Port 3000 & Frontend Status
REM --------------------------------------------------------------------
echo [6/8] Checking Frontend Web Server status on port 3000...
set "FRONTEND_ALREADY_RUNNING=0"

curl -s -f -m 2 http://127.0.0.1:3000/index.html > "%TEMP_DIR%\frontend_probe.html" 2>nul
if !ERRORLEVEL! equ 0 (
    findstr /i "AURORA LEDGER" "%TEMP_DIR%\frontend_probe.html" >nul 2>&1
    if !ERRORLEVEL! equ 0 set "FRONTEND_ALREADY_RUNNING=1"
)

if !FRONTEND_ALREADY_RUNNING! equ 1 (
    echo       [OK] Frontend static server is ALREADY running on port 3000.
) else (
    netstat -ano > "%TEMP_DIR%\netstat_cache.txt" 2>nul
    set "PORT_3000_OCCUPIED=0"
    for /f "tokens=2,3,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_cache.txt"') do (
        if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "PORT_3000_OCCUPIED=1"
        if "%%b"=="[::]:0" if not "%%c"=="0" set "PORT_3000_OCCUPIED=1"
    )
    if !PORT_3000_OCCUPIED! equ 1 (
        echo.
        echo [CONFLICT] Port 3000 is already occupied by an UNRELATED application.
        echo Aurora Ledger frontend cannot bind to port 3000.
        echo.
        echo Active connection on port 3000:
        findstr ":3000" "%TEMP_DIR%\netstat_cache.txt"
        echo.
        echo Action Required:
        echo Please free port 3000 or stop the conflicting application before launching.
        echo.
        pause
        exit /b 1
    )
    echo       Port 3000 is free. Spawning Node.js static frontend server...
    start "AURORA LEDGER - Frontend - Port 3000" /D "%ROOT_DIR%" cmd /k start-frontend.bat
    echo       Frontend launch command issued in separate persistent window.
)
echo.

REM --------------------------------------------------------------------
REM 7. Wait & Verify Live Health Endpoints
REM --------------------------------------------------------------------
echo [7/8] Waiting for services to become available and healthy...

set "BACKEND_READY=0"
set "FRONTEND_READY=0"
set /a ATTEMPTS=0
set /a MAX_ATTEMPTS=25

:poll_loop
set /a ATTEMPTS+=1

REM Probe Backend Health
if !BACKEND_READY! equ 0 (
    if exist "%TEMP_DIR%\health_poll.json" del /f /q "%TEMP_DIR%\health_poll.json" >nul 2>&1
    curl -s -f -m 2 http://127.0.0.1:8080/api/health > "%TEMP_DIR%\health_poll.json" 2>nul
    if !ERRORLEVEL! equ 0 (
        findstr /i "\"status\": \"UP\"" "%TEMP_DIR%\health_poll.json" >nul 2>&1
        if !ERRORLEVEL! equ 0 (
            findstr /i "\"database\": \"CONNECTED\"" "%TEMP_DIR%\health_poll.json" >nul 2>&1
            if !ERRORLEVEL! equ 0 set "BACKEND_READY=1"
        )
    )
)

REM Probe Frontend Hub
if !FRONTEND_READY! equ 0 (
    if exist "%TEMP_DIR%\hub_poll.html" del /f /q "%TEMP_DIR%\hub_poll.html" >nul 2>&1
    curl -s -f -m 2 http://127.0.0.1:3000/index.html > "%TEMP_DIR%\hub_poll.html" 2>nul
    if !ERRORLEVEL! equ 0 (
        findstr /i "AURORA LEDGER" "%TEMP_DIR%\hub_poll.html" >nul 2>&1
        if !ERRORLEVEL! equ 0 set "FRONTEND_READY=1"
    )
)

if !BACKEND_READY! equ 1 if !FRONTEND_READY! equ 1 goto :services_ready

if !ATTEMPTS! geq !MAX_ATTEMPTS! goto :timeout_error

<nul set /p =.
ping -n 2 127.0.0.1 >nul
goto :poll_loop

:timeout_error
echo.
echo.
echo [ERROR] Service startup timed out after 25 seconds.
if !BACKEND_READY! equ 0 (
    echo - Backend on port 8080 did not report healthy. Check the Backend terminal window.
)
if !FRONTEND_READY! equ 0 (
    echo - Frontend on port 3000 did not report ready. Check the Frontend terminal window.
)
echo.
echo Cleaning up any unverified or partial processes...
call "%ROOT_DIR%\STOP_AURORA_LEDGER.bat"
echo.
pause
exit /b 1

:services_ready
echo.
echo       [PASS] Backend Service:  HTTP 200 - status: UP, database: CONNECTED
echo       [PASS] Frontend Service: HTTP 200 - Portal Hub ready
echo.

REM --------------------------------------------------------------------
REM 8. Record Active PIDs & Open Browser
REM --------------------------------------------------------------------
echo [8/8] Recording service process IDs and launching browser...
ping -n 3 127.0.0.1 >nul

netstat -ano > "%TEMP_DIR%\netstat_final.txt" 2>nul

set "BACKEND_PID="
for /f "tokens=2,3,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_final.txt"') do (
    if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "BACKEND_PID=%%c"
    if "%%b"=="[::]:0" if not "%%c"=="0" set "BACKEND_PID=%%c"
)
if not defined BACKEND_PID (
    for /f "tokens=4,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_final.txt"') do (
        if /i "%%a"=="LISTENING" if not "%%b"=="0" set "BACKEND_PID=%%b"
    )
)
if not defined BACKEND_PID (
    for /f "tokens=5" %%p in ('findstr ":8080" "%TEMP_DIR%\netstat_final.txt"') do (
        if not "%%p"=="0" set "BACKEND_PID=%%p"
    )
)

set "FRONTEND_PID="
for /f "tokens=2,3,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_final.txt"') do (
    if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "FRONTEND_PID=%%c"
    if "%%b"=="[::]:0" if not "%%c"=="0" set "FRONTEND_PID=%%c"
)
if not defined FRONTEND_PID (
    for /f "tokens=4,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_final.txt"') do (
        if /i "%%a"=="LISTENING" if not "%%b"=="0" set "FRONTEND_PID=%%b"
    )
)
if not defined FRONTEND_PID (
    for /f "tokens=5" %%p in ('findstr ":3000" "%TEMP_DIR%\netstat_final.txt"') do (
        if not "%%p"=="0" set "FRONTEND_PID=%%p"
    )
)

(
    echo BACKEND_PID=!BACKEND_PID!
    echo FRONTEND_PID=!FRONTEND_PID!
    echo LAUNCHED_AT=!DATE! !TIME!
) > "%ROOT_DIR%\.aurora_services.pid"

echo       Backend PID:  !BACKEND_PID!
echo       Frontend PID: !FRONTEND_PID!
echo.
echo ====================================================================
echo   AURORA LEDGER IS LIVE AND OPERATIONAL!
echo ====================================================================
echo   - Portal Hub:      http://127.0.0.1:3000/index.html
echo   - User Portal:     http://127.0.0.1:3000/user-portal/index.html
echo   - Admin Panel:     http://127.0.0.1:3000/admin-panel/index.html
echo   - Backend Health:  http://127.0.0.1:8080/api/health
echo.
echo   Demonstration Accounts:
echo   - User:  abhishek.jadhav@test.local / password123
echo   - Admin: ayush.thakur@aurora.local / Admin@123
echo ====================================================================
echo.
echo Opening Portal Hub in your default browser...
start http://127.0.0.1:3000/index.html
echo.
echo NOTE: Both server windows must remain open while using the application.
echo To safely stop all services, run: STOP_AURORA_LEDGER.bat
echo.
timeout /t 5 >nul 2>&1
exit /b 0
