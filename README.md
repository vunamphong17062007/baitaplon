## Phân chia công việc
📄 **Chi tiết phân công:** [Nhấn vào đây để xem hoặc tải file PDF Phân Chia Nhiệm Vụ](PhanChiaNhiemVu.pdf)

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
