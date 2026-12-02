# AURORA LEDGER - Automated Live Server Smoke Test Script
# Tests clean startup, HTTP endpoint reachability, and clean shutdown for Java backend & Node frontend.
$ProgressPreference = 'SilentlyContinue'

Write-Host "===================================================================="
Write-Host "  AURORA LEDGER - Live System Startup & Smoke Test"
Write-Host "===================================================================="

$rootPath = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$backendBin = Join-Path $rootPath "backend\bin"
$backendLib = Join-Path $rootPath "backend\lib\ojdbc11.jar"
$frontendScript = Join-Path $rootPath "frontend\server.js"
$javaExe = "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe"

if (-not (Test-Path $javaExe)) {
    $javaExe = "java"
}

Write-Host "[1/4] Launching Java Backend on Port 8080..."
$backendProcess = Start-Process -FilePath $javaExe `
    -ArgumentList "-cp", "`"$backendBin;$backendLib`"", "com.aurora.ledger.Main" `
    -WorkingDirectory $rootPath `
    -PassThru -WindowStyle Hidden

Write-Host "[2/4] Launching Frontend HTTP Server on Port 3000..."
$frontendProcess = Start-Process -FilePath "node" `
    -ArgumentList "`"$frontendScript`"" `
    -WorkingDirectory $rootPath `
    -PassThru -WindowStyle Hidden

Write-Host "Waiting 3 seconds for TCP sockets to bind..."
Start-Sleep -Seconds 3

$allPassed = $true

try {
    Write-Host "[3/4] Probing HTTP Endpoints..."

    # 1. Backend Health Check
    try {
        $healthUri = "http://127.0.0.1:8080/api/health"
        $healthRes = Invoke-RestMethod -Uri $healthUri -Method Get -TimeoutSec 5
        Write-Host "  -> GET $healthUri"
        Write-Host "     Status:      $($healthRes.status)"
        Write-Host "     Application: $($healthRes.application)"
        Write-Host "     Database:    $($healthRes.database)"
        Write-Host "     Response Ms: $($healthRes.responseTimeMs)"

        if ($healthRes.status -eq "UP" -and $healthRes.database -eq "CONNECTED") {
            Write-Host "  [PASS] Backend is UP and Oracle Database is CONNECTED" -ForegroundColor Green
        } else {
            Write-Host "  [FAIL] Unexpected health payload" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        Write-Host "  [FAIL] Health check failed: $_" -ForegroundColor Red
        $allPassed = $false
    }

    # 2. Frontend Hub Check
    try {
        $hubUri = "http://127.0.0.1:3000/index.html"
        $hubRes = Invoke-WebRequest -Uri $hubUri -Method Get -TimeoutSec 5 -UseBasicParsing
        Write-Host "  -> GET $hubUri -> HTTP $($hubRes.StatusCode) ($($hubRes.Content.Length) bytes)"
        if ($hubRes.StatusCode -eq 200 -and $hubRes.Content -match "AURORA LEDGER") {
            Write-Host "  [PASS] Frontend Portal Hub rendered successfully" -ForegroundColor Green
        } else {
            Write-Host "  [FAIL] Frontend Portal Hub returned invalid response" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        Write-Host "  [FAIL] Frontend Portal Hub check failed: $_" -ForegroundColor Red
        $allPassed = $false
    }

    # 3. User Portal Check
    try {
        $userUri = "http://127.0.0.1:3000/user-portal/index.html"
        $userRes = Invoke-WebRequest -Uri $userUri -Method Get -TimeoutSec 5 -UseBasicParsing
        Write-Host "  -> GET $userUri -> HTTP $($userRes.StatusCode) ($($userRes.Content.Length) bytes)"
        if ($userRes.StatusCode -eq 200) {
            Write-Host "  [PASS] User Privacy Portal rendered successfully" -ForegroundColor Green
        } else {
            Write-Host "  [FAIL] User Privacy Portal returned invalid response" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        Write-Host "  [FAIL] User Privacy Portal check failed: $_" -ForegroundColor Red
        $allPassed = $false
    }

    # 4. Admin Panel Check
    try {
        $adminUri = "http://127.0.0.1:3000/admin-panel/index.html"
        $adminRes = Invoke-WebRequest -Uri $adminUri -Method Get -TimeoutSec 5 -UseBasicParsing
        Write-Host "  -> GET $adminUri -> HTTP $($adminRes.StatusCode) ($($adminRes.Content.Length) bytes)"
        if ($adminRes.StatusCode -eq 200) {
            Write-Host "  [PASS] Admin Compliance Panel rendered successfully" -ForegroundColor Green
        } else {
            Write-Host "  [FAIL] Admin Compliance Panel returned invalid response" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        Write-Host "  [FAIL] Admin Compliance Panel check failed: $_" -ForegroundColor Red
        $allPassed = $false
    }

} finally {
    Write-Host "[4/4] Shutting down background test processes..."
    if ($backendProcess -and -not $backendProcess.HasExited) {
        Stop-Process -Id $backendProcess.Id -Force
        Write-Host "  Backend process $($backendProcess.Id) terminated."
    }
    if ($frontendProcess -and -not $frontendProcess.HasExited) {
        Stop-Process -Id $frontendProcess.Id -Force
        Write-Host "  Frontend process $($frontendProcess.Id) terminated."
    }
}

Write-Host "===================================================================="
if ($allPassed) {
    Write-Host "  SMOKE TEST PASSED: Full application stack verified operational!" -ForegroundColor Green
} else {
    Write-Host "  SMOKE TEST FAILED: One or more checks did not pass." -ForegroundColor Red
    exit 1
}
Write-Host "===================================================================="
