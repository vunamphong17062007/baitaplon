@echo off
chcp 65001 >nul 2>&1
title BIDDINGXXX - Launcher
cd /d "%~dp0"

echo.
echo  ==========================================
echo    BIDDINGXXX - He thong Dau gia Online
echo  ==========================================
echo.

REM -- Su dung full path Maven (tranh loi errorlevel voi call "mvn") --
set "MVN=C:\Users\ADMIN\.m2\wrapper\dists\apache-maven-3.8.5-bin\5i5jha092a3i37g0paqnfr15e0\apache-maven-3.8.5\bin\mvn.cmd"
if not exist "%MVN%" (
    where mvn.cmd >nul 2>&1
    if %errorlevel%==0 (for /f "delims=" %%X in ('where mvn.cmd') do set "MVN=%%X")
)
if not exist "%MVN%" (
    echo  [LOI] Khong tim thay Maven!
    pause
    exit /b 1
)
echo  [OK] Maven tim thay.
echo.

echo  [1/2] Dang bien dich du an...
call "%MVN%" compile -q
if %errorlevel% neq 0 (
    echo  [LOI] Bien dich that bai!
    pause
    exit /b 1
)
echo  [OK] Bien dich thanh cong!
echo.

echo  [2/2] Dang khoi dong Launcher GUI...
echo.
call "%MVN%" exec:java@launcher -Dfile.encoding=UTF-8

pause
exit /b 0