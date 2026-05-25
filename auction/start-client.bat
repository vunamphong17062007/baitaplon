@echo off
chcp 65001 >nul 2>&1
title BIDDINGXXX - Client
cd /d "%~dp0auction-client"
set "MVN=C:\Users\ADMIN\.m2\wrapper\dists\apache-maven-3.8.5-bin\5i5jha092a3i37g0paqnfr15e0\apache-maven-3.8.5\bin\mvn.cmd"
if not exist "%MVN%" (for /f "delims=" %%X in ('where mvn.cmd 2^>nul') do set "MVN=%%X")
if not exist "%MVN%" (echo [LOI] Khong tim thay Maven!& pause& exit /b 1)
echo.
echo  ==========================================
echo    BIDDINGXXX - Ung dung (Client)
echo  ==========================================
echo  Dang mo giao dien...
echo.
call "%MVN%" exec:java@client -Dfile.encoding=UTF-8
pause >nul
exit /b 0
