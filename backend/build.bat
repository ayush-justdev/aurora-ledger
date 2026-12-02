@echo off
setlocal enabledelayedexpansion

echo ====================================================================
echo AURORA LEDGER - Backend Build Script
echo ====================================================================

REM 1. Resolve JDK javac executable
set "JAVAC_CMD="

if exist "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\javac.exe" (
    set "JAVAC_CMD=C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\javac.exe"
    goto :found_javac
)

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JAVAC_CMD=%JAVA_HOME%\bin\javac.exe"
        goto :found_javac
    )
)

where javac >nul 2>&1
if %ERRORLEVEL% equ 0 (
    set "JAVAC_CMD=javac"
    goto :found_javac
)

echo [ERROR] No suitable Java compiler (javac.exe) found.
echo Please install JDK 11 or set JAVA_HOME.
exit /b 1

:found_javac
echo [BUILD] Using Java Compiler: %JAVAC_CMD%
"%JAVAC_CMD%" -version

REM 2. Setup paths relative to backend directory
set "BACKEND_DIR=%~dp0"
if "%BACKEND_DIR:~-1%"=="\" set "BACKEND_DIR=%BACKEND_DIR:~0,-1%"

set "SRC_DIR=%BACKEND_DIR%\src"
set "BIN_DIR=%BACKEND_DIR%\bin"
set "LIB_DIR=%BACKEND_DIR%\lib"
set "CLASSPATH=%LIB_DIR%\ojdbc11.jar"

if not exist "%BIN_DIR%" (
    echo [BUILD] Creating output directory: %BIN_DIR%
    mkdir "%BIN_DIR%"
)

REM 3. Gather source files with normalized forward slashes for javac argument file
set "SOURCES_LIST=%BACKEND_DIR%\sources.txt"
if exist "%SOURCES_LIST%" del "%SOURCES_LIST%"

for /R "%SRC_DIR%" %%F in (*.java) do (
    set "FILEPATH=%%F"
    set "FILEPATH=!FILEPATH:\=/!"
    echo !FILEPATH!>> "%SOURCES_LIST%"
)

if not exist "%SOURCES_LIST%" (
    echo [ERROR] No Java source files found in %SRC_DIR%
    exit /b 1
)

REM 4. Compile sources
echo [BUILD] Compiling Java source files...
"%JAVAC_CMD%" -encoding UTF-8 -cp "%CLASSPATH%" -d "%BIN_DIR%" @"%SOURCES_LIST%"

set "COMPILE_STATUS=%ERRORLEVEL%"
if exist "%SOURCES_LIST%" del "%SOURCES_LIST%"

if %COMPILE_STATUS% neq 0 (
    echo ====================================================================
    echo [ERROR] Build FAILED with exit code %COMPILE_STATUS%.
    echo ====================================================================
    exit /b %COMPILE_STATUS%
)

echo ====================================================================
echo [BUILD] SUCCESS! Classes compiled to: %BIN_DIR%
echo ====================================================================
exit /b 0
