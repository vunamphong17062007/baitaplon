## Phân chia công việc
📄 **Chi tiết phân công:** [Nhấn vào đây để xem hoặc tải file PDF Phân Chia Nhiệm Vụ](PhanChiaNhiemVu.pdf)

# Sơ đồ Kiến trúc Hệ thống Đấu giá (BIDDINGXXX)

Dưới đây là sơ đồ lớp (Class Diagram) thực tế của hệ thống, được thiết kế theo mô hình Client - Server và Data Access Object (DAO):

```mermaid
classDiagram
    direction TB

    namespace Model {
        class User {
            -int id
            -String username
            -String password
            -String email
            -String role
            -long balance
        }
        class Product {
            -int id
            -String name
            -long startPrice
            -long currentPrice
            -String endTime
            -String sellerUsername
            -String imagePath
            -String highestBidder
            -String status
        }
    }

    namespace DAO {
        class UserDAO {
            +login(username, password) User
            +register(username, pass, role) boolean
            +getAllUsers() String
            +getBalance(username) long
            +requestDeposit(user, amount) boolean
            +requestWithdraw(user, amount) String
            +processDeposit(reqId, isApproved) boolean
            +processWithdraw(reqId, isApproved) boolean
            +settleExpiredAuctions() void
        }
        class ItemDAO {
            +addItem(name, price, hours, seller, image) String
            +getMyItems(username) String
            +getAllActiveItems() String
            +deleteProduct(productId) boolean
            +placeBid(productId, bidAmount, bidder) String
        }
    }

    class ServerMain {
        +main(args)$
    }

    UserDAO ..> User : creates/reads
    ItemDAO ..> Product : creates/reads
    ServerMain --> UserDAO : uses
    ServerMain --> ItemDAO : uses
```
