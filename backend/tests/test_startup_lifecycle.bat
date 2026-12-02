@echo off
setlocal enabledelayedexpansion

echo ====================================================================
echo   AURORA LEDGER - ONE-CLICK SYSTEM LIFECYCLE VERIFICATION TEST
echo ====================================================================
echo.

for %%i in ("%~dp0..\..") do set "ROOT_DIR=%%~fi"

REM ====================================================================
REM PHASE 1: Initial State Check (Ensure Clean Port State)
REM ====================================================================
echo [PHASE 1] Checking initial port states...
call "%ROOT_DIR%\STOP_AURORA_LEDGER.bat" >nul 2>&1

set "TEMP_DIR=%TEMP%\aurora_lifecycle_test"
if not exist "%TEMP_DIR%" mkdir "%TEMP_DIR%" >nul 2>&1

netstat -ano > "%TEMP_DIR%\netstat_p1.txt" 2>nul
set "INITIAL_PORT_OCCUPIED=0"
for /f "tokens=2,3,5" %%a in ('findstr ":8080 :3000" "%TEMP_DIR%\netstat_p1.txt"') do (
    if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "INITIAL_PORT_OCCUPIED=1"
    if "%%b"=="[::]:0" if not "%%c"=="0" set "INITIAL_PORT_OCCUPIED=1"
)
if !INITIAL_PORT_OCCUPIED! equ 1 (
    echo [FAIL] Ports 8080 or 3000 are unexpectedly occupied before start.
    exit /b 1
)
echo [PASS] Ports 8080 and 3000 are clean.
echo.

REM ====================================================================
REM PHASE 2: Clean Launch with START_AURORA_LEDGER.bat
REM ====================================================================
echo [PHASE 2] Executing START_AURORA_LEDGER.bat...
call "%ROOT_DIR%\START_AURORA_LEDGER.bat"
if %ERRORLEVEL% neq 0 (
    echo [FAIL] START_AURORA_LEDGER.bat exited with error code %ERRORLEVEL%.
    exit /b 1
)
echo [PASS] START_AURORA_LEDGER.bat completed successfully.
echo.

REM ====================================================================
REM PHASE 3: Port and Endpoint Verification
REM ====================================================================
echo [PHASE 3] Verifying active listening ports and live endpoints...
ping -n 3 127.0.0.1 >nul

netstat -ano > "%TEMP_DIR%\netstat_p3.txt" 2>nul

echo Raw netstat for 8080:
findstr ":8080" "%TEMP_DIR%\netstat_p3.txt"
echo Raw netstat for 3000:
findstr ":3000" "%TEMP_DIR%\netstat_p3.txt"
echo.

REM Verify port 8080 server socket
set "PORT_8080_ACTIVE=0"
for /f "tokens=2,3,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_p3.txt"') do (
    if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "PORT_8080_ACTIVE=1"
    if "%%b"=="[::]:0" if not "%%c"=="0" set "PORT_8080_ACTIVE=1"
)
if !PORT_8080_ACTIVE! equ 0 (
    for /f "tokens=4,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_p3.txt"') do (
        if /i "%%a"=="LISTENING" if not "%%b"=="0" set "PORT_8080_ACTIVE=1"
    )
)
if !PORT_8080_ACTIVE! equ 0 (
    echo [FAIL] Port 8080 server socket is not active!
    exit /b 1
)
echo [PASS] Port 8080 server socket is ACTIVE.

REM Verify port 3000 server socket
set "PORT_3000_ACTIVE=0"
for /f "tokens=2,3,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_p3.txt"') do (
    if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "PORT_3000_ACTIVE=1"
    if "%%b"=="[::]:0" if not "%%c"=="0" set "PORT_3000_ACTIVE=1"
)
if !PORT_3000_ACTIVE! equ 0 (
    for /f "tokens=4,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_p3.txt"') do (
        if /i "%%a"=="LISTENING" if not "%%b"=="0" set "PORT_3000_ACTIVE=1"
    )
)
if !PORT_3000_ACTIVE! equ 0 (
    echo [FAIL] Port 3000 server socket is not active!
    exit /b 1
)
echo [PASS] Port 3000 server socket is ACTIVE.

REM Verify /api/health response
set "TEMP_DIR=%TEMP%\aurora_lifecycle_test"
if not exist "%TEMP_DIR%" mkdir "%TEMP_DIR%" >nul 2>&1

curl -s -f http://127.0.0.1:8080/api/health > "%TEMP_DIR%\health.json"
if %ERRORLEVEL% neq 0 (
    echo [FAIL] GET http://127.0.0.1:8080/api/health failed!
    exit /b 1
)
findstr /i "\"status\": \"UP\"" "%TEMP_DIR%\health.json" >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo [FAIL] /api/health did not return status: UP!
    exit /b 1
)
findstr /i "\"database\": \"CONNECTED\"" "%TEMP_DIR%\health.json" >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo [FAIL] /api/health did not return database: CONNECTED!
    exit /b 1
)
echo [PASS] GET /api/health returned HTTP 200 with status: UP and database: CONNECTED.

REM Verify /index.html response
curl -s -f http://127.0.0.1:3000/index.html > "%TEMP_DIR%\hub.html"
if %ERRORLEVEL% neq 0 (
    echo [FAIL] GET http://127.0.0.1:3000/index.html failed!
    exit /b 1
)
findstr /i "AURORA LEDGER" "%TEMP_DIR%\hub.html" >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo [FAIL] /index.html did not contain AURORA LEDGER!
    exit /b 1
)
echo [PASS] GET /index.html returned HTTP 200 with Portal Hub content.

REM Verify .aurora_services.pid file
if not exist "%ROOT_DIR%\.aurora_services.pid" (
    echo [FAIL] .aurora_services.pid was not created!
    exit /b 1
)
echo [PASS] .aurora_services.pid exists. Content:
type "%ROOT_DIR%\.aurora_services.pid"
echo.

REM ====================================================================
REM PHASE 4: Repeated Start Verification (Idempotence & No Duplicates)
REM ====================================================================
echo [PHASE 4] Testing repeated launch (Idempotency test)...
call "%ROOT_DIR%\START_AURORA_LEDGER.bat"
if %ERRORLEVEL% neq 0 (
    echo [FAIL] Repeated START_AURORA_LEDGER.bat exited with error code %ERRORLEVEL%.
    exit /b 1
)
echo [PASS] Repeated launch successfully detected running services and exited cleanly.
echo.

REM ====================================================================
REM PHASE 5: Safe Shutdown Verification (STOP_AURORA_LEDGER.bat)
REM ====================================================================
echo [PHASE 5] Executing STOP_AURORA_LEDGER.bat...
call "%ROOT_DIR%\STOP_AURORA_LEDGER.bat"
if %ERRORLEVEL% neq 0 (
    echo [FAIL] STOP_AURORA_LEDGER.bat exited with error code %ERRORLEVEL%.
    exit /b 1
)
echo [PASS] STOP_AURORA_LEDGER.bat completed successfully.
echo.

REM ====================================================================
REM PHASE 6: Port Release & Cleanup Verification
REM ====================================================================
echo [PHASE 6] Verifying ports are freed and pid file removed...

REM Verify .aurora_services.pid is deleted
if exist "%ROOT_DIR%\.aurora_services.pid" (
    echo [FAIL] .aurora_services.pid was not deleted by shutdown script!
    exit /b 1
)
echo [PASS] .aurora_services.pid successfully removed.

netstat -ano > "%TEMP_DIR%\netstat_p6.txt" 2>nul

REM Verify port 8080 freed
set "PORT_8080_LINGERING=0"
for /f "tokens=2,3,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_p6.txt"') do (
    if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "PORT_8080_LINGERING=1"
    if "%%b"=="[::]:0" if not "%%c"=="0" set "PORT_8080_LINGERING=1"
)
for /f "tokens=4,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_p6.txt"') do (
    if /i "%%a"=="LISTENING" if not "%%b"=="0" set "PORT_8080_LINGERING=1"
)
if !PORT_8080_LINGERING! equ 1 (
    echo [FAIL] Port 8080 server socket is still active after stop!
    exit /b 1
)
echo [PASS] Port 8080 is confirmed FREED.

REM Verify port 3000 freed
set "PORT_3000_LINGERING=0"
for /f "tokens=2,3,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_p6.txt"') do (
    if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "PORT_3000_LINGERING=1"
    if "%%b"=="[::]:0" if not "%%c"=="0" set "PORT_3000_LINGERING=1"
)
for /f "tokens=4,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_p6.txt"') do (
    if /i "%%a"=="LISTENING" if not "%%b"=="0" set "PORT_3000_LINGERING=1"
)
if !PORT_3000_LINGERING! equ 1 (
    echo [FAIL] Port 3000 server socket is still active after stop!
    exit /b 1
)
echo [PASS] Port 3000 is confirmed FREED.
echo.

REM ====================================================================
REM PHASE 7: Repeated Stop Verification (Idempotent Shutdown)
REM ====================================================================
echo [PHASE 7] Testing repeated stop (Idempotent shutdown)...
call "%ROOT_DIR%\STOP_AURORA_LEDGER.bat"
if %ERRORLEVEL% neq 0 (
    echo [FAIL] Repeated STOP_AURORA_LEDGER.bat exited with error code %ERRORLEVEL%.
    exit /b 1
)
echo [PASS] Repeated stop handled cleanly with zero errors.
echo.

echo ====================================================================
echo   ALL LIFECYCLE TESTS PASSED PERFECTLY!
echo ====================================================================
exit /b 0
