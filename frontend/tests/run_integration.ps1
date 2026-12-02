# AURORA LEDGER - Automated Integration Test Runner
$ErrorActionPreference = "Continue"

$javaCmd = if (Test-Path "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe") {
    "C:\app\LENOVO\product\26ai\dbhomeFree\jdk\bin\java.exe"
} elseif (Get-Command java -ErrorAction SilentlyContinue) {
    "java"
} else {
    throw "Java binary not found"
}

Write-Host "Starting Java Backend on port 8080 using $javaCmd..."
$java = Start-Process $javaCmd -ArgumentList '-cp', 'backend\bin;backend\lib\ojdbc11.jar', 'com.aurora.ledger.Main' -PassThru

Write-Host "Starting Node.js Frontend on port 3000..."
$node = Start-Process node -ArgumentList 'frontend\server.js' -PassThru

try {
    Write-Host "Waiting 6 seconds for servers to initialize..."
    Start-Sleep -Seconds 6
    
    Write-Host "Executing Task 4 integration suite..."
    node frontend\tests\test_all_scenarios.js
    $testExitCode = $LASTEXITCODE
}
finally {
    Write-Host "Shutting down test servers..."
    if ($java -and -not $java.HasExited) {
        Stop-Process -Id $java.Id -Force -ErrorAction SilentlyContinue
    }
    if ($node -and -not $node.HasExited) {
        Stop-Process -Id $node.Id -Force -ErrorAction SilentlyContinue
    }
}

exit $testExitCode
