@echo off
chcp 65001 >nul 2>&1
title BIDDINGXXX - Server (Port 8080)
cd /d "%~dp0auction-server"
set "MVN=C:\Users\ADMIN\.m2\wrapper\dists\apache-maven-3.8.5-bin\5i5jha092a3i37g0paqnfr15e0\apache-maven-3.8.5\bin\mvn.cmd"
if not exist "%MVN%" (for /f "delims=" %%X in ('where mvn.cmd 2^>nul') do set "MVN=%%X")
if not exist "%MVN%" (echo [LOI] Khong tim thay Maven!& pause& exit /b 1)
echo.
echo  ==========================================
echo    BIDDINGXXX - May chu (Server) - Port 8080
echo  ==========================================
echo  Nhan Ctrl+C de dung server.
echo.
call "%MVN%" compile exec:java@server -Dfile.encoding=UTF-8
echo.
echo  Server da dung.
pause >nul
exit /b 0
