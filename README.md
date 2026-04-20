
## Phân chia công việc
Core Server & Database - Thông
●Thư mục phụ trách: server.dao, server.model, server.util.
●Công việc chính:
○Thiết kế DB, viết code kết nối database (DatabaseConnection).
○Tạo các đối tượng dữ liệu (Item, User).
○Viết các hàm truy vấn thêm/xóa/sửa dữ liệu (ItemDAO, UserDAO).
○Thiết lập file chạy chính của server (ServerMain).

Giao diện (Front-end Designer) - Thành
●Thư mục phụ trách: view (các file .fxml và .css).
●Công việc chính:
○Thiết kế toàn bộ giao diện người dùng (Login, Dashboard, Admin, Seller...) bằng Scene Builder.
○Viết file style.css để định dạng màu sắc, font chữ đồng bộ cho app.
○Ðảm bảo các ID (fx:id) trong FXML được đặt tên chuẩn để người làm Controller dễ gắn kết nối.

Phía Người dùng & Seller (Client Logic A)- Phong
●Thư mục phụ trách: Một phần của controller.
●Công việc chính:
○HomeController: Hiển thị danh sách sản phẩm.
○ProductController & SellerController: Xử lý việc đăng bán, xem chi tiết sản phẩm.
○LoginController & UserSession: Xử lý đăng nhập và lưu phiên làm việc của người dùng.

Quản trị & Ðiều hướng (Client Logic B & Admin) - Sơn
●Thư mục phụ trách: Phần còn lại của controller, ClientApp, RunClient.
●Công việc chính:
○AdminController & AdminDashboard: Các tính năng duyệt bài, quản lý người dùng.
○DashboardController: Thống kê hoặc trang tổng quan chung.
○ClientApp: Cấu hình chuyển đổi giữa các màn hình (Scene switching).
○SettingsController: Các cài đặt cá nhân hoặc hệ thống.

# Sơ đồ Kiến trúc Hệ thống Đấu giá (BIDDINGXXX)

Dưới đây là sơ đồ lớp (Class Diagram) thực tế của hệ thống, được thiết kế theo mô hình Client - Server và Data Access Object (DAO):

```mermaid
classDiagram
    direction TB

    %% --- CỤM NGƯỜI DÙNG (KẾ THỪA OOP) ---
    class User {
        <<abstract>>
        #int id
        #String username
        #String password
        #String email
        #String role
        #long balance
        +login(username, password) User
        +register(username, pass, role) boolean
    }

    class Admin {
        +processDeposit(reqId, isApproved) boolean
        +processWithdraw(reqId, isApproved) boolean
        +settleExpiredAuctions() void
        +getAllUsers() String
    }

    class Bidder {
        +placeBid(productId, bidAmount, bidder) String
        +requestDeposit(user, amount) boolean
        +requestWithdraw(user, amount) String
        +getBalance(username) long
    }

    class Seller {
        +addItem(name, price, hours, seller, image) String
        +getMyItems(username) String
        +deleteProduct(productId) boolean
    }

    User <|-- Admin
    User <|-- Bidder
    User <|-- Seller

    %% --- CỤM SẢN PHẨM & LỊCH SỬ ---
    class Product {
        -int id
        -String name
        -long startPrice
        -long currentPrice
        -Timestamp endTime
        -String sellerUsername
        -String imagePath
        -String highestBidder
        -String status
    }

    class BidHistory {
        -long bidAmount
        -String bidTime
        -String bidderUsername
    }

    %% --- CỤM YÊU CẦU TÀI CHÍNH ---
    class FinancialRequest {
        <<abstract>>
        #int reqId
        #String username
        #long amount
        #String status
    }

    class DepositRequest
    class WithdrawRequest

    FinancialRequest <|-- DepositRequest
    FinancialRequest <|-- WithdrawRequest

    %% --- CÁC MỐI QUAN HỆ ---
    Seller "1" --> "*" Product : Tao ban
    Product "1" *-- "*" BidHistory : Chua lich su
    Bidder "1" --> "*" BidHistory : Dat gia
    User "1" --> "*" FinancialRequest : Tao yeu cau
    Admin "1" --> "*" FinancialRequest : Duyet
```
