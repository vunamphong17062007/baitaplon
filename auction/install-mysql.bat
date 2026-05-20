@echo off
:: Cài đặt MySQL - cần chạy với quyền Administrator
echo ============================================
echo  CAI DAT MySQL Server cho BIDDINGXXX
echo ============================================
echo.

:: Kiểm tra quyền Admin
net session >nul 2>&1
if %errorLevel% neq 0 (
    echo [LOI] Vui long chay file nay voi quyen Administrator!
    echo Click phai vao file -> "Run as administrator"
    pause
    exit /b 1
)

echo [1/2] Dang cai MySQL Server 8.4...
winget install Oracle.MySQL --accept-package-agreements --accept-source-agreements
if %errorLevel% neq 0 (
    echo [LOI] Cai MySQL that bai. Vui long cai thu cong tai:
    echo https://dev.mysql.com/downloads/mysql/
    pause
    exit /b 1
)

echo.
echo [2/2] MySQL da cai xong!
echo.
echo BUOC TIEP THEO:
echo 1. Mo MySQL Command Line Client (trong Start Menu)
echo 2. Nhap mat khau root (ban dat luc cai)
echo 3. Chay lenh: source "C:\Users\ThinkPad\IdeaProjects\baitaplon10\auction\schema.sql"
echo.
echo Hoac chay lenh sau trong terminal:
echo mysql -u root -p auction_db ^< schema.sql
echo.
pause
