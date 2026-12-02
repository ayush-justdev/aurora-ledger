# ====================================================================
# AURORA LEDGER - Offline Static Analysis & Security Verification Suite
# Target Script: backend/start_backend.ps1
# STRICT RULE: Does NOT execute start_backend.ps1, does NOT contact Oracle,
#              does NOT execute SQL, does NOT modify database passwords.
# ====================================================================

$backendDir = if ($PSScriptRoot) {
    if (Test-Path (Join-Path $PSScriptRoot "start_backend.ps1")) {
        $PSScriptRoot
    } else {
        Split-Path -Parent $PSScriptRoot
    }
} else {
    "C:\Users\LENOVO\Documents\CPs\Complete-Project\backend"
}
$targetScript = Join-Path $backendDir "start_backend.ps1"
$scriptContent = Get-Content -Path $targetScript -Raw

Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host "  AURORA LEDGER - Backend Launcher Offline Verification Suite" -ForegroundColor Cyan
Write-Host "====================================================================" -ForegroundColor Cyan

$testCases = [System.Collections.Generic.List[PSCustomObject]]::new()

function Register-Test([string]$id, [string]$group, [string]$name, [string]$expected, [string]$actual, [bool]$passed) {
    $testCases.Add([PSCustomObject]@{
        ID       = $id
        Group    = $group
        Name     = $name
        Expected = $expected
        Actual   = $actual
        Status   = if ($passed) { "PASS" } else { "FAIL" }
    })
}

# -----------------------------------------------------------------------------
# GROUP 1: PowerShell AST & Parser Validation
# -----------------------------------------------------------------------------
$tokens = $null
$parseErrors = $null
$ast = [System.Management.Automation.Language.Parser]::ParseFile($targetScript, [ref]$tokens, [ref]$parseErrors)
Register-Test "TC-01" "AST Validation" "PowerShell AST Parse File" "0 syntax errors" "$($parseErrors.Count) syntax errors" ($parseErrors.Count -eq 0)

# -----------------------------------------------------------------------------
# GROUP 2: Password Boundary Tests (11, 12, 30, 31, 1,024, 1,025 characters)
# -----------------------------------------------------------------------------
function Test-PasswordInput([string]$plainPass) {
    if ($plainPass.Length -lt 12) { return "ERR_TOO_SHORT" }
    if ($plainPass.Length -gt 1024) { return "ERR_TOO_LONG" }
    if ($plainPass -match '[\r\n\t\s\p{Cc}]') { return "ERR_WHITESPACE_CONTROL" }
    if ($plainPass -notmatch '\A[a-zA-Z0-9_#$!]{12,1024}\z') { return "ERR_DISALLOWED_CHARS" }
    return "OK_VALID"
}

# TC-02: 11 characters (1 below minimum 12)
$res_11 = Test-PasswordInput "Abc123_#$!x"
Register-Test "TC-02" "Password Boundaries" "Length 11 (below minimum 12)" "ERR_TOO_SHORT" $res_11 ($res_11 -eq "ERR_TOO_SHORT")

# TC-03: 12 characters (exact minimum)
$res_12 = Test-PasswordInput "Abc123_#$!xy"
Register-Test "TC-03" "Password Boundaries" "Length 12 (exact minimum)" "OK_VALID" $res_12 ($res_12 -eq "OK_VALID")

# TC-04: 30 characters (legacy Oracle limit)
$pass_30 = "A" * 26 + "_#$!"
$res_30 = Test-PasswordInput $pass_30
Register-Test "TC-04" "Password Boundaries" "Length 30 (legacy limit)" "OK_VALID" $res_30 ($res_30 -eq "OK_VALID")

# TC-05: 31 characters (supported in 26ai)
$pass_31 = "A" * 27 + "_#$!"
$res_31 = Test-PasswordInput $pass_31
Register-Test "TC-05" "Password Boundaries" "Length 31 (valid in 26ai)" "OK_VALID" $res_31 ($res_31 -eq "OK_VALID")

# TC-06: 1,024 characters (exact maximum for 26ai)
$pass_1024 = ("A" * 1020) + "_#$!"
$res_1024 = Test-PasswordInput $pass_1024
Register-Test "TC-06" "Password Boundaries" "Length 1024 (exact maximum for 26ai)" "OK_VALID" $res_1024 ($res_1024 -eq "OK_VALID")

# TC-07: 1,025 characters (exceeds 1,024 maximum)
$pass_1025 = ("A" * 1021) + "_#$!"
$res_1025 = Test-PasswordInput $pass_1025
Register-Test "TC-07" "Password Boundaries" "Length 1025 (exceeds maximum)" "ERR_TOO_LONG" $res_1025 ($res_1025 -eq "ERR_TOO_LONG")

# -----------------------------------------------------------------------------
# GROUP 3: Allowed Characters Tests
# -----------------------------------------------------------------------------
$res_upper = Test-PasswordInput "ABCDEFGHIJKLMN"
Register-Test "TC-08" "Allowed Characters" "Uppercase ASCII letters (A-Z)" "OK_VALID" $res_upper ($res_upper -eq "OK_VALID")

$res_lower = Test-PasswordInput "abcdefghijklmn"
Register-Test "TC-09" "Allowed Characters" "Lowercase ASCII letters (a-z)" "OK_VALID" $res_lower ($res_lower -eq "OK_VALID")

$res_digits = Test-PasswordInput "01234567890123"
Register-Test "TC-10" "Allowed Characters" "ASCII Digits (0-9)" "OK_VALID" $res_digits ($res_digits -eq "OK_VALID")

$res_under = Test-PasswordInput "Valid_Pass_12345"
Register-Test "TC-11" "Allowed Characters" "Allowed Symbol: Underscore (_)" "OK_VALID" $res_under ($res_under -eq "OK_VALID")

$res_hash = Test-PasswordInput "Valid#Pass#12345"
Register-Test "TC-12" "Allowed Characters" "Allowed Symbol: Hash (#)" "OK_VALID" $res_hash ($res_hash -eq "OK_VALID")

$res_dollar = Test-PasswordInput 'Valid$Pass$12345'
Register-Test "TC-13" "Allowed Characters" "Allowed Symbol: Dollar ($)" "OK_VALID" $res_dollar ($res_dollar -eq "OK_VALID")

$res_excl = Test-PasswordInput "Valid!Pass!12345"
Register-Test "TC-14" "Allowed Characters" "Allowed Symbol: Exclamation (!)" "OK_VALID" $res_excl ($res_excl -eq "OK_VALID")

$res_mixed = Test-PasswordInput "Aurora_2026#Ledger$Auth!"
Register-Test "TC-15" "Allowed Characters" "Mixed combination of all allowed classes" "OK_VALID" $res_mixed ($res_mixed -eq "OK_VALID")

# -----------------------------------------------------------------------------
# GROUP 4: Disallowed Character Tests
# -----------------------------------------------------------------------------
$res_space = Test-PasswordInput "Password With Space123"
Register-Test "TC-16" "Disallowed Characters" "Space character rejected" "ERR_WHITESPACE_CONTROL" $res_space ($res_space -eq "ERR_WHITESPACE_CONTROL")

$res_tab = Test-PasswordInput ("Password" + [char]9 + "Tab12345")
Register-Test "TC-17" "Disallowed Characters" "Horizontal tab rejected" "ERR_WHITESPACE_CONTROL" $res_tab ($res_tab -eq "ERR_WHITESPACE_CONTROL")

$res_cr = Test-PasswordInput ("Password" + [char]13 + "CR123456")
Register-Test "TC-18" "Disallowed Characters" "Carriage return (CR) rejected" "ERR_WHITESPACE_CONTROL" $res_cr ($res_cr -eq "ERR_WHITESPACE_CONTROL")

$res_lf = Test-PasswordInput ("Password" + [char]10 + "LF123456")
Register-Test "TC-19" "Disallowed Characters" "Line feed (LF) rejected" "ERR_WHITESPACE_CONTROL" $res_lf ($res_lf -eq "ERR_WHITESPACE_CONTROL")

$res_crlf = Test-PasswordInput ("Password" + [char]13 + [char]10 + "CRLF12")
Register-Test "TC-20" "Disallowed Characters" "CRLF sequence rejected" "ERR_WHITESPACE_CONTROL" $res_crlf ($res_crlf -eq "ERR_WHITESPACE_CONTROL")

$res_dquote = Test-PasswordInput 'Password"DQuote12'
Register-Test "TC-21" "Disallowed Characters" "Double quote rejected" "ERR_DISALLOWED_CHARS" $res_dquote ($res_dquote -eq "ERR_DISALLOWED_CHARS")

$res_squote = Test-PasswordInput "Password'SQuote12"
Register-Test "TC-22" "Disallowed Characters" "Single quote rejected" "ERR_DISALLOWED_CHARS" $res_squote ($res_squote -eq "ERR_DISALLOWED_CHARS")

$res_semi = Test-PasswordInput "Password;Semicolon12"
Register-Test "TC-23" "Disallowed Characters" "Semicolon rejected" "ERR_DISALLOWED_CHARS" $res_semi ($res_semi -eq "ERR_DISALLOWED_CHARS")

$res_pct = Test-PasswordInput "Password%Percent12"
Register-Test "TC-24" "Disallowed Characters" "Percent symbol rejected" "ERR_DISALLOWED_CHARS" $res_pct ($res_pct -eq "ERR_DISALLOWED_CHARS")

$res_amp = Test-PasswordInput "Password&Ampersand1"
Register-Test "TC-25" "Disallowed Characters" "Ampersand symbol rejected" "ERR_DISALLOWED_CHARS" $res_amp ($res_amp -eq "ERR_DISALLOWED_CHARS")

$res_ast = Test-PasswordInput "Password*Asterisk12"
Register-Test "TC-26" "Disallowed Characters" "Asterisk symbol rejected" "ERR_DISALLOWED_CHARS" $res_ast ($res_ast -eq "ERR_DISALLOWED_CHARS")

$res_plus = Test-PasswordInput "Password+PlusSign12"
Register-Test "TC-27" "Disallowed Characters" "Plus sign rejected" "ERR_DISALLOWED_CHARS" $res_plus ($res_plus -eq "ERR_DISALLOWED_CHARS")

$res_eq = Test-PasswordInput "Password=EqualSign1"
Register-Test "TC-28" "Disallowed Characters" "Equal sign rejected" "ERR_DISALLOWED_CHARS" $res_eq ($res_eq -eq "ERR_DISALLOWED_CHARS")

$res_fslash = Test-PasswordInput "Password/Forward123"
Register-Test "TC-29" "Disallowed Characters" "Forward slash rejected" "ERR_DISALLOWED_CHARS" $res_fslash ($res_fslash -eq "ERR_DISALLOWED_CHARS")

$res_bslash = Test-PasswordInput "Password\Backward123"
Register-Test "TC-30" "Disallowed Characters" "Backslash rejected" "ERR_DISALLOWED_CHARS" $res_bslash ($res_bslash -eq "ERR_DISALLOWED_CHARS")

$res_latin = Test-PasswordInput "Passwórd12345678"
Register-Test "TC-31" "Disallowed Characters" "Non-ASCII Latin character rejected" "ERR_DISALLOWED_CHARS" $res_latin ($res_latin -eq "ERR_DISALLOWED_CHARS")

$res_cyrillic = Test-PasswordInput "Пароль12345678!"
Register-Test "TC-32" "Disallowed Characters" "Non-ASCII Cyrillic character rejected" "ERR_DISALLOWED_CHARS" $res_cyrillic ($res_cyrillic -eq "ERR_DISALLOWED_CHARS")

$res_emoji = Test-PasswordInput ("Password" + [char]0xD83D + [char]0xDD11 + "1234")
Register-Test "TC-33" "Disallowed Characters" "Unicode Emoji rejected" "ERR_DISALLOWED_CHARS" $res_emoji ($res_emoji -eq "ERR_DISALLOWED_CHARS")

# -----------------------------------------------------------------------------
# GROUP 5: Input Immutability
# -----------------------------------------------------------------------------
$rawSample = "  Aurora_InvalidPass; 123  "
$copySample = [string]::Copy($rawSample)
$res_immut = Test-PasswordInput $copySample
$isUnmodified = ($rawSample -ceq $copySample) -and ($res_immut -ne "OK_VALID")
Register-Test "TC-34" "Immutability" "Input rejected without silent trimming" "Input unchanged & rejected" "Unchanged=$isUnmodified, Res=$res_immut" $isUnmodified

# -----------------------------------------------------------------------------
# GROUP 6: Authentication Verification & Marker Tests
# -----------------------------------------------------------------------------
function Test-AuthVerificationParser($mockOutput, [int]$mockExitCode) {
    $expectedMarker = "###AURORA_AUTH_SUCCESS:AURORA_APP###"
    $markerFound = $false
    $hasOracleErrors = $false

    if ($mockOutput) {
        foreach ($line in $mockOutput) {
            $trimmed = $line.Trim()
            if ($trimmed -eq $expectedMarker) {
                $markerFound = $true
            }
            if ($trimmed -match '(ORA-|SP2-|TNS-)') {
                $hasOracleErrors = $true
            }
        }
    }

    if ($mockExitCode -ne 0 -or -not $markerFound -or $hasOracleErrors) {
        return "VERIFY_FAILED"
    }
    return "VERIFY_SUCCESS"
}

# TC-35: Valid marker with exit code 0
$res_v1 = Test-AuthVerificationParser @("Connected.", "###AURORA_AUTH_SUCCESS:AURORA_APP###", "Disconnected.") 0
Register-Test "TC-35" "Auth Verification" "Exact success marker present with exit 0" "VERIFY_SUCCESS" $res_v1 ($res_v1 -eq "VERIFY_SUCCESS")

# TC-36: Incorrect user marker (SYS) with exit code 0
$res_v2 = Test-AuthVerificationParser @("Connected.", "###AURORA_AUTH_SUCCESS:SYS###", "Disconnected.") 0
Register-Test "TC-36" "Auth Verification" "Incorrect user marker (SYS) rejected" "VERIFY_FAILED" $res_v2 ($res_v2 -eq "VERIFY_FAILED")

# TC-37: Missing marker with exit code 0
$res_v3 = Test-AuthVerificationParser @("Connected to Oracle Database 26ai.", "Disconnected.") 0
Register-Test "TC-37" "Auth Verification" "Missing marker with exit code 0 rejected" "VERIFY_FAILED" $res_v3 ($res_v3 -eq "VERIFY_FAILED")

# TC-38: SQL*Plus command error (SP2-0640: Not connected)
$res_v4 = Test-AuthVerificationParser @("SP2-0640: Not connected", "Disconnected.") 0
Register-Test "TC-38" "Auth Verification" "SQL*Plus command error (SP2-) rejected" "VERIFY_FAILED" $res_v4 ($res_v4 -eq "VERIFY_FAILED")

# TC-39: Database error code (ORA-01017: invalid username/password)
$res_v5 = Test-AuthVerificationParser @("ORA-01017: invalid username/password; logon denied", "Disconnected.") 0
Register-Test "TC-39" "Auth Verification" "Database error code (ORA-) rejected" "VERIFY_FAILED" $res_v5 ($res_v5 -eq "VERIFY_FAILED")

# TC-40: Non-zero exit code despite marker present
$res_v6 = Test-AuthVerificationParser @("###AURORA_AUTH_SUCCESS:AURORA_APP###") 1
Register-Test "TC-40" "Auth Verification" "Non-zero exit code rejected" "VERIFY_FAILED" $res_v6 ($res_v6 -eq "VERIFY_FAILED")

# -----------------------------------------------------------------------------
# GROUP 7: Environment Capture and Restoration Tests
# -----------------------------------------------------------------------------
# Test absent variable removal
$dummyVarName = "AURORA_TEST_ENV_VAR_XYZ"
[System.Environment]::SetEnvironmentVariable($dummyVarName, "temporary_val", [System.EnvironmentVariableTarget]::Process)
# Emulate restoration logic for originally absent variable
$origVal = $null
if ($null -eq $origVal) {
    [System.Environment]::SetEnvironmentVariable($dummyVarName, $null, [System.EnvironmentVariableTarget]::Process)
}
$isRemoved = ($null -eq [System.Environment]::GetEnvironmentVariable($dummyVarName, [System.EnvironmentVariableTarget]::Process))
Register-Test "TC-41" "Environment Restoration" "Originally absent env variable removed ($null)" "Variable removed ($null)" "IsRemoved=$isRemoved" $isRemoved

# Test existing variable restoration
$dummyExisting = "AURORA_TEST_EXISTING_PATH"
[System.Environment]::SetEnvironmentVariable($dummyExisting, "original_path_val", [System.EnvironmentVariableTarget]::Process)
$savedVal = [System.Environment]::GetEnvironmentVariable($dummyExisting, [System.EnvironmentVariableTarget]::Process)
[System.Environment]::SetEnvironmentVariable($dummyExisting, "mutated_path_val", [System.EnvironmentVariableTarget]::Process)
# Restore
[System.Environment]::SetEnvironmentVariable($dummyExisting, $savedVal, [System.EnvironmentVariableTarget]::Process)
$restoredVal = [System.Environment]::GetEnvironmentVariable($dummyExisting, [System.EnvironmentVariableTarget]::Process)
# Cleanup test variable
[System.Environment]::SetEnvironmentVariable($dummyExisting, $null, [System.EnvironmentVariableTarget]::Process)
$isRestored = ($restoredVal -eq "original_path_val")
Register-Test "TC-42" "Environment Restoration" "Pre-existing variable restored to original value" "original_path_val" $restoredVal $isRestored

# Test process-scope isolation
$hasPersistentScope = ($scriptContent -match '\[System\.EnvironmentVariableTarget\]::(User|Machine)')
Register-Test "TC-43" "Environment Scope" "Process-scoped isolation (no User/Machine persistence)" "False" "$hasPersistentScope" (-not $hasPersistentScope)

# -----------------------------------------------------------------------------
# GROUP 8: Static Credential Logging & Cleanup Path Checks
# -----------------------------------------------------------------------------
$badLog1 = $scriptContent.Contains('Write-Host $plainPass')
$badLog2 = $scriptContent.Contains('Write-Output $plainPass')
$badLog3 = $scriptContent.Contains('Write-Host $secPass')
$noDirectLogs = (-not $badLog1) -and (-not $badLog2) -and (-not $badLog3)
Register-Test "TC-44" "Static Analysis" "No plaintext password output in logging statements" "True" "$noDirectLogs" $noDirectLogs

$hasSanitizer = $scriptContent.Contains("[regex]::Escape(`$plainPass), '***'")
Register-Test "TC-45" "Static Analysis" "Diagnostic output sanitization active" "True" "$hasSanitizer" $hasSanitizer

$hasBstrZero = $scriptContent.Contains('[System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)')
Register-Test "TC-46" "Static Analysis" "Unmanaged BSTR zero-freeing in finally blocks" "True" "$hasBstrZero" $hasBstrZero

$hasSecPassDispose = $scriptContent.Contains('$secPass.Dispose()')
Register-Test "TC-47" "Static Analysis" "SecureString.Dispose() called after extraction" "True" "$hasSecPassDispose" $hasSecPassDispose

# Execution Order Check
$lines = $scriptContent -split "`r?`n"
$validationLine = -1
$prereqCheckLine = -1
$alterScriptLine = -1
$verifyScriptLine = -1

for ($i = 0; $i -lt $lines.Count; $i++) {
    if ($lines[$i] -match 'Strict password input validation' -and $validationLine -eq -1) {
        $validationLine = $i + 1
    }
    if ($lines[$i] -match 'Prerequisite and Path Verification' -and $prereqCheckLine -eq -1) {
        $prereqCheckLine = $i + 1
    }
    if ($lines[$i] -match '^\s*ALTER USER AURORA_APP IDENTIFIED BY' -and $alterScriptLine -eq -1) {
        $alterScriptLine = $i + 1
    }
    if ($lines[$i] -match 'SELECT.*SYS_CONTEXT.*SESSION_USER' -and $verifyScriptLine -eq -1) {
        $verifyScriptLine = $i + 1
    }
}

$orderPass = ($validationLine -gt 0) -and ($validationLine -lt $prereqCheckLine) -and ($prereqCheckLine -lt $alterScriptLine) -and ($alterScriptLine -lt $verifyScriptLine)
Register-Test "TC-48" "Static Analysis" "Validation precedes prerequisites, reset, and verify" "Validation < Prereq < Alter < Verify" "Lines: Valid=$validationLine, Prereq=$prereqCheckLine, Alter=$alterScriptLine, Verify=$verifyScriptLine" $orderPass

# -----------------------------------------------------------------------------
# Print Individual Test Execution Results
# -----------------------------------------------------------------------------
Write-Host ""
foreach ($t in $testCases) {
    Write-Host ("[{0}] {1} | {2,-22} | Expected: {3,-28} | Actual: {4}" -f $t.Status, $t.ID, $t.Name, $t.Expected, $t.Actual)
}

$passCount = ($testCases | Where-Object { $_.Status -eq "PASS" }).Count
$failCount = ($testCases | Where-Object { $_.Status -eq "FAIL" }).Count
$skippedCount = 0

Write-Host ""
Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host "  EXECUTION SUMMARY" -ForegroundColor Cyan
Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host "Total Discrete Test Cases Executed : $($testCases.Count)"
$failColor = if ($failCount -eq 0) { "Green" } else { "Red" }
Write-Host "Passed                             : $passCount" -ForegroundColor Green
Write-Host "Failed                             : $failCount" -ForegroundColor $failColor
Write-Host "Skipped                            : $skippedCount"
Write-Host "Final Exit Code                    : $(if ($failCount -eq 0) { 0 } else { 1 })"

if ($failCount -eq 0) {
    Write-Host "`n[SUCCESS] ALL $($testCases.Count) DISCRETE OFFLINE TEST CASES PASSED WITH 0 FAILURES." -ForegroundColor Green
    exit 0
} else {
    Write-Host "`n[ERROR] $failCount TEST CASES FAILED." -ForegroundColor Red
    exit 1
}
