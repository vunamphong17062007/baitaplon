@echo off
chcp 65001 >nul
echo ============================================
echo   BIDDINGXXX - Khoi dong Server
echo ============================================
echo.

set "MAVEN_HOME=C:\Users\ThinkPad\tools\maven\apache-maven-3.9.9"
set "PATH=%MAVEN_HOME%\bin;%PATH%"

:: Kiểm tra Maven
mvn -version >nul 2>&1
if %errorLevel% neq 0 (
    echo [LOI] Khong tim thay Maven!
    echo Maven da duoc cai tai: %MAVEN_HOME%
    echo Vui long kiem tra lai.
    pause
    exit /b 1
)

:: Kiểm tra MySQL đang chạy
echo [*] Kiem tra MySQL...
sc query MySQL80 >nul 2>&1
if %errorLevel% neq 0 (
    sc query MySQL >nul 2>&1
    if %errorLevel% neq 0 (
        echo [CANH BAO] MySQL service khong tim thay. Dam bao MySQL dang chay truoc!
        echo Chay: net start MySQL80  (hoac mo MySQL Workbench)
        echo.
    )
) else (
    echo [OK] MySQL dang chay.
)

echo.
echo [*] Dang build va chay Server...
echo [*] Server se lang nghe tai port 8080
echo [*] Nhan Ctrl+C de dung server
echo.

cd /d "%~dp0"
"%MAVEN_HOME%\bin\mvn" compile exec:java -Dexec.mainClass=com.uet.auction.server.ServerMain -q

pause
