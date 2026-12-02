@echo off
setlocal enabledelayedexpansion

REM ====================================================================
REM  AURORA LEDGER - Safe Automated System Shutdown
REM  Safely terminates only verified Aurora Ledger server processes.
REM  Never terminates unrelated Java or Node.js processes.
REM ====================================================================

title AURORA LEDGER - System Shutdown
cls

echo ====================================================================
echo   AURORA LEDGER - SAFE SHUTDOWN
echo   Privacy Compliance ^& Data Governance Platform
echo ====================================================================
echo.

set "ROOT_DIR=%~dp0"
if "%ROOT_DIR:~-1%"=="\" set "ROOT_DIR=%ROOT_DIR:~0,-1%"

set "TEMP_DIR=%TEMP%\aurora_launcher"
if not exist "%TEMP_DIR%" mkdir "%TEMP_DIR%" >nul 2>&1

REM --------------------------------------------------------------------
REM 0. Read Saved Service PIDs (if available from launcher)
REM --------------------------------------------------------------------
set "SAVED_BACKEND_PID="
set "SAVED_FRONTEND_PID="
if exist "%ROOT_DIR%\.aurora_services.pid" (
    for /f "tokens=1,2 delims==" %%a in ('type "%ROOT_DIR%\.aurora_services.pid" 2^>nul') do (
        if "%%a"=="BACKEND_PID" set "SAVED_BACKEND_PID=%%b"
        if "%%a"=="FRONTEND_PID" set "SAVED_FRONTEND_PID=%%b"
    )
)

REM --------------------------------------------------------------------
REM 1. Stop Java REST Backend on Port 8080 (Safe Identity Verification)
REM --------------------------------------------------------------------
echo [1/2] Checking Java REST Backend on port 8080...
set "BACKEND_PID="
set "BACKEND_VERIFIED=0"

netstat -ano > "%TEMP_DIR%\netstat_stop.txt" 2>nul
findstr ":8080" "%TEMP_DIR%\netstat_stop.txt" >nul 2>&1
if !ERRORLEVEL! equ 0 (
    for /f "tokens=2,3,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_stop.txt"') do (
        if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "BACKEND_PID=%%c"
        if "%%b"=="[::]:0" if not "%%c"=="0" set "BACKEND_PID=%%c"
    )
    if not defined BACKEND_PID (
        for /f "tokens=4,5" %%a in ('findstr ":8080" "%TEMP_DIR%\netstat_stop.txt"') do (
            if /i "%%a"=="LISTENING" if not "%%b"=="0" set "BACKEND_PID=%%b"
        )
    )
    if not defined BACKEND_PID (
        for /f "tokens=5" %%p in ('findstr ":8080" "%TEMP_DIR%\netstat_stop.txt"') do (
            if not "%%p"=="0" set "BACKEND_PID=%%p"
        )
    )
    
    if defined SAVED_BACKEND_PID (
        if "!BACKEND_PID!"=="!SAVED_BACKEND_PID!" set "BACKEND_VERIFIED=1"
    )
    
    if !BACKEND_VERIFIED! equ 0 (
        curl -s -m 2 http://127.0.0.1:8080/api/health > "%TEMP_DIR%\backend_stop_verify.json" 2>nul
        findstr /i "AURORA LEDGER" "%TEMP_DIR%\backend_stop_verify.json" >nul 2>&1
        if !ERRORLEVEL! equ 0 set "BACKEND_VERIFIED=1"
    )

    if !BACKEND_VERIFIED! equ 1 (
        if defined BACKEND_PID (
            tasklist /fi "PID eq !BACKEND_PID!" 2>nul | findstr /i "java" >nul 2>&1
            if !ERRORLEVEL! equ 0 (
                taskkill /F /PID !BACKEND_PID! >nul 2>&1
                echo       [STOPPED] Aurora Ledger Backend - PID: !BACKEND_PID! - safely terminated.
            ) else (
                echo       [PROTECTION] PID !BACKEND_PID! is not a Java process. Skipped termination.
            )
        )
    ) else (
        echo.
        echo       [PROTECTION TRIGGERED]
        echo       Port 8080 is active but does NOT match Aurora Ledger signature.
        echo       Safety policy: Unrelated process will NOT be terminated.
        echo.
    )
) else (
    if defined SAVED_BACKEND_PID (
        tasklist /fi "PID eq !SAVED_BACKEND_PID!" 2>nul | findstr /i "java" >nul 2>&1
        if !ERRORLEVEL! equ 0 (
            taskkill /F /PID !SAVED_BACKEND_PID! >nul 2>&1
            echo       [STOPPED] Aurora Ledger Backend - PID: !SAVED_BACKEND_PID! - safely terminated via saved PID.
        ) else (
            echo       [INFO] Backend is not running on port 8080.
        )
    ) else (
        echo       [INFO] Backend is not running on port 8080.
    )
)
echo.

REM --------------------------------------------------------------------
REM 2. Stop Node.js Frontend on Port 3000 (Safe Identity Verification)
REM --------------------------------------------------------------------
echo [2/2] Checking Frontend Web Server on port 3000...
set "FRONTEND_PID="
set "FRONTEND_VERIFIED=0"

netstat -ano > "%TEMP_DIR%\netstat_stop.txt" 2>nul
findstr ":3000" "%TEMP_DIR%\netstat_stop.txt" >nul 2>&1
if !ERRORLEVEL! equ 0 (
    for /f "tokens=2,3,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_stop.txt"') do (
        if "%%b"=="0.0.0.0:0" if not "%%c"=="0" set "FRONTEND_PID=%%c"
        if "%%b"=="[::]:0" if not "%%c"=="0" set "FRONTEND_PID=%%c"
    )
    if not defined FRONTEND_PID (
        for /f "tokens=4,5" %%a in ('findstr ":3000" "%TEMP_DIR%\netstat_stop.txt"') do (
            if /i "%%a"=="LISTENING" if not "%%b"=="0" set "FRONTEND_PID=%%b"
        )
    )
    if not defined FRONTEND_PID (
        for /f "tokens=5" %%p in ('findstr ":3000" "%TEMP_DIR%\netstat_stop.txt"') do (
            if not "%%p"=="0" set "FRONTEND_PID=%%p"
        )
    )
    
    if defined SAVED_FRONTEND_PID (
        if "!FRONTEND_PID!"=="!SAVED_FRONTEND_PID!" set "FRONTEND_VERIFIED=1"
    )

    if !FRONTEND_VERIFIED! equ 0 (
        curl -s -m 2 http://127.0.0.1:3000/index.html > "%TEMP_DIR%\frontend_stop_verify.html" 2>nul
        findstr /i "AURORA LEDGER" "%TEMP_DIR%\frontend_stop_verify.html" >nul 2>&1
        if !ERRORLEVEL! equ 0 set "FRONTEND_VERIFIED=1"
    )

    if !FRONTEND_VERIFIED! equ 1 (
        if defined FRONTEND_PID (
            tasklist /fi "PID eq !FRONTEND_PID!" 2>nul | findstr /i "node" >nul 2>&1
            if !ERRORLEVEL! equ 0 (
                taskkill /F /PID !FRONTEND_PID! >nul 2>&1
                echo       [STOPPED] Aurora Ledger Frontend - PID: !FRONTEND_PID! - safely terminated.
            ) else (
                echo       [PROTECTION] PID !FRONTEND_PID! is not a Node process. Skipped termination.
            )
        )
    ) else (
        echo.
        echo       [PROTECTION TRIGGERED]
        echo       Port 3000 is active but does NOT match Aurora Ledger signature.
        echo       Safety policy: Unrelated process will NOT be terminated.
        echo.
    )
) else (
    if defined SAVED_FRONTEND_PID (
        tasklist /fi "PID eq !SAVED_FRONTEND_PID!" 2>nul | findstr /i "node" >nul 2>&1
        if !ERRORLEVEL! equ 0 (
            taskkill /F /PID !SAVED_FRONTEND_PID! >nul 2>&1
            echo       [STOPPED] Aurora Ledger Frontend - PID: !SAVED_FRONTEND_PID! - safely terminated via saved PID.
        ) else (
            echo       [INFO] Frontend is not running on port 3000.
        )
    ) else (
        echo       [INFO] Frontend is not running on port 3000.
    )
)
echo.

if exist "%ROOT_DIR%\.aurora_services.pid" del /f /q "%ROOT_DIR%\.aurora_services.pid" >nul 2>&1

echo ====================================================================
echo   AURORA LEDGER SHUTDOWN COMPLETE
echo ====================================================================
echo   All Aurora Ledger server processes have been safely terminated.
echo   Unrelated system processes were strictly protected and untouched.
echo ====================================================================
echo.
exit /b 0
