-- ============================================================
-- BIDDINGXXX - Database Schema
-- Chạy file này trong MySQL để tạo toàn bộ database
-- ============================================================

CREATE DATABASE IF NOT EXISTS auction_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE auction_db;

-- Bảng người dùng
CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(100) NOT NULL UNIQUE,
    password      VARCHAR(255) NOT NULL,
    email         VARCHAR(200) DEFAULT '',
    role          ENUM('ADMIN','SELLER','BIDDER') NOT NULL DEFAULT 'BIDDER',
    balance       BIGINT       NOT NULL DEFAULT 0,
    full_name     VARCHAR(200) DEFAULT '',
    phone         VARCHAR(20)  DEFAULT '',
    city          VARCHAR(100) DEFAULT '',
    avatar_path   VARCHAR(500) DEFAULT ''
);

-- Bảng sản phẩm
CREATE TABLE IF NOT EXISTS products (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(255) NOT NULL,
    start_price      BIGINT       NOT NULL DEFAULT 0,
    current_price    BIGINT       NOT NULL DEFAULT 0,
    end_time         DATETIME,
    seller_username  VARCHAR(100),
    image_path       VARCHAR(500) DEFAULT '',
    highest_bidder   VARCHAR(100) DEFAULT 'CHƯA CÓ',
    category         VARCHAR(50)  DEFAULT 'GENERAL',
    specific_details TEXT         DEFAULT '',
    status           ENUM('PENDING','ACTIVE','ENDING_REQUESTED','COMPLETED') NOT NULL DEFAULT 'PENDING'
);

-- Bảng lịch sử đặt giá
CREATE TABLE IF NOT EXISTS bid_history (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    product_id       INT          NOT NULL,
    bidder_username  VARCHAR(100) NOT NULL,
    bid_amount       BIGINT       NOT NULL,
    bid_time         TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

-- Bảng yêu cầu nạp tiền
CREATE TABLE IF NOT EXISTS deposit_requests (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    username  VARCHAR(100) NOT NULL,
    amount    BIGINT       NOT NULL,
    status    ENUM('PENDING','APPROVED','REJECTED') DEFAULT 'PENDING',
    created_at TIMESTAMP   DEFAULT CURRENT_TIMESTAMP
);

-- Bảng yêu cầu rút tiền
CREATE TABLE IF NOT EXISTS withdraw_requests (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    username  VARCHAR(100) NOT NULL,
    amount    BIGINT       NOT NULL,
    status    ENUM('PENDING','APPROVED','REJECTED') DEFAULT 'PENDING',
    created_at TIMESTAMP   DEFAULT CURRENT_TIMESTAMP
);

-- Bảng tin nhắn chat
CREATE TABLE IF NOT EXISTS chat_messages (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    sender     VARCHAR(100) NOT NULL,
    receiver   VARCHAR(100) NOT NULL,
    message    TEXT         NOT NULL,
    sent_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- Tài khoản mặc định (đăng nhập lần đầu sẽ tự hash password)
-- admin / admin123
-- seller1 / 123456
-- bidder1 / 123456
-- ============================================================
INSERT IGNORE INTO users (username, password, email, role, balance, full_name) VALUES
    ('admin',   'admin123', 'admin@auction.com',   'ADMIN',  0,      'Quản Trị Viên'),
    ('seller1', '123456',   'seller1@auction.com', 'SELLER', 0,      'Người Bán 1'),
    ('bidder1', '123456',   'bidder1@auction.com', 'BIDDER', 5000000,'Người Mua 1');

SELECT 'Database auction_db đã được tạo thành công!' AS result;
