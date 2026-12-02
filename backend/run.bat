@echo off
setlocal enabledelayedexpansion

REM 1. Resolve JDK java executable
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

echo [ERROR] No suitable Java runtime (java.exe) found.
echo Please install JDK 11 or set JAVA_HOME.
exit /b 1

:found_java
REM 2. Setup paths relative to backend directory
set "BACKEND_DIR=%~dp0"
if "%BACKEND_DIR:~-1%"=="\" set "BACKEND_DIR=%BACKEND_DIR:~0,-1%"

set "BIN_DIR=%BACKEND_DIR%\bin"
set "LIB_DIR=%BACKEND_DIR%\lib"
set "CLASSPATH=%BIN_DIR%;%LIB_DIR%\ojdbc11.jar"

if not exist "%BIN_DIR%\com\aurora\ledger\Main.class" (
    echo [RUN] Compiled classes not found. Executing build.bat first...
    call "%BACKEND_DIR%\build.bat"
    if %ERRORLEVEL% neq 0 (
        echo [ERROR] Automatic build failed. Cannot start application.
        exit /b 1
    )
)

REM 3. Launch application
echo [RUN] Launching Aurora Ledger with %JAVA_CMD%...
"%JAVA_CMD%" -cp "%CLASSPATH%" com.aurora.ledger.Main %*
exit /b %ERRORLEVEL%
