<#
.SYNOPSIS
    AURORA LEDGER - Secure Oracle Password Reset & Host Backend Startup
.DESCRIPTION
    Prompts for a new AURORA_APP password via hidden input, validates the password
    against strict allowlist and length constraints (12-1024 characters for Oracle 26ai),
    resets the password in FREEPDB1 via local SYSDBA, verifies authentication using an
    exact marker, sets temporary process-scoped environment variables, builds,
    and starts the Java HTTP REST backend. Restores original process environment on exit.
#>

[Console]::ResetColor()
Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host "  AURORA LEDGER - Oracle Credential Recovery & Backend Launcher" -ForegroundColor Cyan
Write-Host "====================================================================" -ForegroundColor Cyan

# 1. Secure hidden password prompt
$secPass = Read-Host -Prompt "Enter new password for AURORA_APP" -AsSecureString
if (-not $secPass -or $secPass.Length -eq 0) {
    Write-Host "[ERROR] Password cannot be empty." -ForegroundColor Red
    exit 1
}

$bstr = [IntPtr]::Zero
$plainPass = $null
$alterScript = $null
$verifyScript = $null
$origEnv = $null

try {
    # 2. Snapshot original process environment before any modifications
    $origEnv = @{
        "ORACLE_HOME"        = [System.Environment]::GetEnvironmentVariable("ORACLE_HOME", [System.EnvironmentVariableTarget]::Process)
        "ORACLE_SID"         = [System.Environment]::GetEnvironmentVariable("ORACLE_SID", [System.EnvironmentVariableTarget]::Process)
        "PATH"               = [System.Environment]::GetEnvironmentVariable("PATH", [System.EnvironmentVariableTarget]::Process)
        "AURORA_DB_URL"      = [System.Environment]::GetEnvironmentVariable("AURORA_DB_URL", [System.EnvironmentVariableTarget]::Process)
        "AURORA_DB_USER"     = [System.Environment]::GetEnvironmentVariable("AURORA_DB_USER", [System.EnvironmentVariableTarget]::Process)
        "AURORA_DB_PASSWORD" = [System.Environment]::GetEnvironmentVariable("AURORA_DB_PASSWORD", [System.EnvironmentVariableTarget]::Process)
        "SERVER_PORT"        = [System.Environment]::GetEnvironmentVariable("SERVER_PORT", [System.EnvironmentVariableTarget]::Process)
    }

    # 3. Extract password string for in-memory validation and configuration
    # Allocates unmanaged BSTR from SecureString, converts using PtrToStringBSTR,
    # and immediately releases and zeroes the unmanaged memory in a dedicated finally block.
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPass)
    try {
        $plainPass = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    }
    finally {
        if ($bstr -ne [IntPtr]::Zero) {
            [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
            $bstr = [IntPtr]::Zero
        }
        # Dispose of SecureString instance immediately after extraction
        if ($secPass -is [System.IDisposable]) {
            $secPass.Dispose()
        }
    }

    # 4. Strict password input validation (executed BEFORE any database operation or environment setup)
    # Requirement 1: Minimum length 12 characters, maximum length 1,024 characters
    # (Oracle AI Database 26ai / 23ai supports passwords up to 1,024 bytes)
    if ($plainPass.Length -lt 12) {
        Write-Host "[ERROR] Password validation failed: password is too short (minimum length is 12 characters)." -ForegroundColor Red
        exit 1
    }

    if ($plainPass.Length -gt 1024) {
        Write-Host "[ERROR] Password validation failed: password exceeds maximum length supported by Oracle Database 26ai (maximum 1,024 characters)." -ForegroundColor Red
        exit 1
    }

    # Reject CR, LF, tabs, whitespace, and all control characters
    if ($plainPass -match '[\r\n\t\s\p{Cc}]') {
        Write-Host "[ERROR] Password validation failed: password contains whitespace, line breaks, tabs, or control characters." -ForegroundColor Red
        exit 1
    }

    # Enforce strict, conservative allowlist
    # Verified compatible with both:
    #   - Oracle SQL DDL: ALTER USER AURORA_APP IDENTIFIED BY "..."
    #   - SQL*Plus:       CONNECT AURORA_APP/"..."@localhost:1521/FREEPDB1
    # Allowlist: ASCII letters (A-Z, a-z), digits (0-9), and safe symbols: _ # $ !
    # Anchors \A and \z enforce that the entire string matches, eliminating trailing newline tolerance.
    # Quotes (", '), semicolons, slashes, dashes, and other command/escape delimiters are rejected.
    # Does not silently modify or sanitize the input; invalid input is rejected immediately.
    if ($plainPass -notmatch '\A[a-zA-Z0-9_#$!]{12,1024}\z') {
        Write-Host "[ERROR] Password validation failed: password contains disallowed characters." -ForegroundColor Red
        Write-Host "[ERROR] Allowed characters: ASCII alphanumeric (A-Z, a-z, 0-9) and safe symbols: _ # $ !" -ForegroundColor Red
        Write-Host "[ERROR] Quotes, spaces, and non-allowlisted symbols are strictly prohibited." -ForegroundColor Red
        exit 1
    }

    # 5. Prerequisite and Path Verification (executed before any database operation)
    $oracleHome = "C:\app\LENOVO\product\26ai\dbhomeFree"
    $sqlplusPath = Join-Path $oracleHome "bin\sqlplus.exe"
    if (-not (Test-Path $sqlplusPath -PathType Leaf)) {
        Write-Host "[ERROR] Oracle SQL*Plus executable not found at: $sqlplusPath" -ForegroundColor Red
        Write-Host "[ERROR] Aborting before any database operation." -ForegroundColor Red
        exit 1
    }

    $backendDir = "C:\Users\LENOVO\Documents\CPs\Complete-Project\backend"
    if (-not (Test-Path $backendDir -PathType Container)) {
        Write-Host "[ERROR] Backend working directory not found at: $backendDir" -ForegroundColor Red
        Write-Host "[ERROR] Aborting before any database operation." -ForegroundColor Red
        exit 1
    }

    $buildBat = Join-Path $backendDir "build.bat"
    if (-not (Test-Path $buildBat -PathType Leaf)) {
        Write-Host "[ERROR] Backend build script not found at: $buildBat" -ForegroundColor Red
        Write-Host "[ERROR] Aborting before any database operation." -ForegroundColor Red
        exit 1
    }

    $runBat = Join-Path $backendDir "run.bat"
    if (-not (Test-Path $runBat -PathType Leaf)) {
        Write-Host "[ERROR] Backend startup script not found at: $runBat" -ForegroundColor Red
        Write-Host "[ERROR] Aborting before any database operation." -ForegroundColor Red
        exit 1
    }

    # Configure Oracle Environment for this process session
    $env:ORACLE_HOME = $oracleHome
    $env:ORACLE_SID = "FREE"
    $env:PATH = "$oracleHome\bin;$env:PATH"

    # 6. Targeted password change in FREEPDB1 via local SYSDBA (input delivered via standard input)
    Write-Host "[INFO] Connecting via local SYSDBA to reset AURORA_APP password in FREEPDB1..." -ForegroundColor Yellow
    $alterScript = @"
WHENEVER SQLERROR EXIT SQL.SQLCODE
WHENEVER OSERROR EXIT FAILURE
SET DEFINE OFF
SET LINESIZE 2500
ALTER SESSION SET CONTAINER = FREEPDB1;
ALTER USER AURORA_APP IDENTIFIED BY "$plainPass";
EXIT;
"@

    $alterOutput = $alterScript | & $sqlplusPath -S / as sysdba
    $alterExit = $LASTEXITCODE
    $alterScript = $null

    if ($alterExit -ne 0) {
        Write-Host "[ERROR] Password reset failed on FREEPDB1 (exit code: $alterExit)." -ForegroundColor Red
        Write-Host "[ERROR] Password change was not confirmed on FREEPDB1. No changes were committed." -ForegroundColor Red
        if ($alterOutput) {
            # Sanitize any diagnostic output to prevent credential exposure
            $sanitizedOutput = $alterOutput -replace [regex]::Escape($plainPass), '***'
            Write-Host $sanitizedOutput -ForegroundColor Red
        }
        exit $alterExit
    }

    # 7. Verify authentication via standard input without exposing password in process arguments
    Write-Host "[INFO] Verifying authentication as AURORA_APP on FREEPDB1 (via standard input)..." -ForegroundColor Yellow
    $verifyScript = @"
WHENEVER SQLERROR EXIT SQL.SQLCODE
WHENEVER OSERROR EXIT FAILURE
SET DEFINE OFF
SET ECHO OFF
SET FEEDBACK OFF
SET HEADING OFF
SET PAGESIZE 0
SET LINESIZE 2500
SET TAB OFF
SET TRIMSPOOL ON
CONNECT AURORA_APP/"$plainPass"@localhost:1521/FREEPDB1
SELECT '###AURORA_AUTH_SUCCESS:' || SYS_CONTEXT('USERENV', 'SESSION_USER') || '###' FROM DUAL;
EXIT;
"@

    # Launch SQL*Plus with /nolog; credentials delivered strictly via standard input
    $verifyOutput = $verifyScript | & $sqlplusPath -S /nolog
    $verifyExit = $LASTEXITCODE
    $verifyScript = $null

    # Parse output for the exact deterministic success marker
    # Note: WHENEVER SQLERROR does NOT trigger on SQL*Plus command errors (such as failed CONNECT).
    # Therefore, we require the exact positive success marker AND reject any output containing Oracle error codes.
    $expectedMarker = "###AURORA_AUTH_SUCCESS:AURORA_APP###"
    $markerFound = $false
    $hasOracleErrors = $false

    if ($verifyOutput) {
        foreach ($line in $verifyOutput) {
            $trimmed = $line.Trim()
            if ($trimmed -eq $expectedMarker) {
                $markerFound = $true
            }
            if ($trimmed -match '(ORA-|SP2-|TNS-)') {
                $hasOracleErrors = $true
            }
        }
    }

    if ($verifyExit -ne 0 -or -not $markerFound -or $hasOracleErrors) {
        Write-Host "[ERROR] Authentication verification failed (exit code: $verifyExit)." -ForegroundColor Red
        Write-Host "[WARNING] Password reset command was issued to FREEPDB1, but subsequent verification failed." -ForegroundColor Yellow
        Write-Host "[WARNING] The password reset may already have succeeded in the database." -ForegroundColor Yellow
        Write-Host "[WARNING] IMPORTANT: Retain the newly entered password for administrative recovery or manual verification." -ForegroundColor Yellow
        if ($verifyOutput) {
            $sanitizedVerify = $verifyOutput -replace [regex]::Escape($plainPass), '***'
            Write-Host $sanitizedVerify -ForegroundColor Red
        }
        exit $(if ($verifyExit -ne 0) { $verifyExit } else { 1 })
    }

    Write-Host "[SUCCESS] AURORA_APP authenticated successfully with verified session marker!" -ForegroundColor Green

    # 8. Set temporary in-memory process environment variables for Java backend process
    $env:AURORA_DB_URL = "jdbc:oracle:thin:@localhost:1521/FREEPDB1"
    $env:AURORA_DB_USER = "AURORA_APP"
    $env:AURORA_DB_PASSWORD = $plainPass
    $env:SERVER_PORT = "8080"

    # Dereference plaintext password from script scope once environment variable is assigned
    $plainPass = $null

    # 9. Change directory, build and run backend
    Set-Location $backendDir
    Write-Host "[INFO] Building backend with build.bat..." -ForegroundColor Cyan
    & $buildBat
    $buildExit = $LASTEXITCODE
    if ($buildExit -ne 0) {
        Write-Host "[ERROR] Backend build failed with exit code: $buildExit." -ForegroundColor Red
        exit $buildExit
    }

    Write-Host "[INFO] Launching Aurora Ledger backend on http://localhost:8080..." -ForegroundColor Green
    Write-Host "[INFO] Press Ctrl+C in this terminal when ready to stop the server." -ForegroundColor Yellow
    & $runBat
}
finally {
    # 10. Complete environment restoration and sensitive variable cleanup
    # In .NET, System.String is an immutable managed type. Assigning $null releases the
    # variable reference to allow garbage collection, but does not guarantee immediate
    # memory overwrite of unmanaged memory pages. Unmanaged BSTR memory, however, is
    # explicitly zeroed and freed via Marshal::ZeroFreeBSTR.

    # Restore original process environment variables. If a variable was originally
    # absent ($null), remove it from the process environment rather than leaving an empty string.
    if ($origEnv) {
        foreach ($entry in $origEnv.GetEnumerator()) {
            $varName = $entry.Key
            $origVal = $entry.Value
            if ($null -eq $origVal) {
                [System.Environment]::SetEnvironmentVariable($varName, $null, [System.EnvironmentVariableTarget]::Process)
            } else {
                [System.Environment]::SetEnvironmentVariable($varName, $origVal, [System.EnvironmentVariableTarget]::Process)
            }
        }
    }

    $plainPass = $null
    $alterScript = $null
    $verifyScript = $null

    if ($bstr -ne [IntPtr]::Zero) {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
        $bstr = [IntPtr]::Zero
    }

    if ($secPass -is [System.IDisposable]) {
        $secPass.Dispose()
    }
}
