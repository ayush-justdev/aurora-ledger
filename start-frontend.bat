@echo off
echo ====================================================================
echo AURORA LEDGER - Launching Frontend Web Server (Node.js)
echo Binding: 127.0.0.1:3000 (Loopback only)
echo ====================================================================
echo Opening http://127.0.0.1:3000 in your default browser...
start http://127.0.0.1:3000
echo.
echo Starting built-in Node HTTP server on 127.0.0.1:3000...
node frontend\server.js
pause
