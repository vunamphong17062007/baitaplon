# 🏷️ BIDDINGXXX — Hệ thống Đấu giá Trực tuyến

> **Java 21 · JavaFX · MySQL · TCP Socket · Client–Server Architecture**

Ứng dụng đấu giá trực tuyến theo kiến trúc Client–Server hoạt động trên LAN.  
Ba role riêng biệt: **Bidder** (đặt giá) · **Seller** (bán hàng) · **Admin** (quản trị).

---

## 📑 Mục lục

- [Tính năng](#-tính-năng)
- [Kiến trúc hệ thống](#-kiến-trúc-hệ-thống)
- [Class Diagram](#-class-diagram)
- [Vòng đời sản phẩm](#-vòng-đời-sản-phẩm)
- [Luồng tiền](#-luồng-tiền)
- [Sequence: Đặt giá](#-sequence-đặt-giá)
- [Sequence: Đăng nhập](#-sequence-đăng-nhập)
- [Sequence: Đăng & Duyệt sản phẩm](#-sequence-đăng--duyệt-sản-phẩm)
- [Sequence: Kết thúc phiên & Thanh toán](#-sequence-kết-thúc-phiên--thanh-toán)
- [Sequence: Chat hỗ trợ](#-sequence-chat-hỗ-trợ)
- [Cấu hình & Khởi chạy](#-cấu-hình--khởi-chạy)

---

## ✨ Tính năng

| Role | Tính năng chính |
|---|---|
| **Bidder** | Xem sàn đấu giá · Đặt giá real-time · Lưu SP yêu thích · Nạp/rút tiền · Chat hỗ trợ · Trang cá nhân · Xem profile công khai · **Báo cáo SP/user** |
| **Seller** | Đăng SP (5 danh mục) · Quản lý phiên · Yêu cầu kết thúc sớm · Thống kê doanh thu · Chat hỗ trợ · Trang cá nhân · Xem profile công khai · **Báo cáo user** |
| **Admin** | Duyệt SP · Duyệt tài chính · Xóa phiên (hoàn tiền) · Quản lý users · Chat hỗ trợ · Xem full profile · **Nhận báo cáo qua chat** |

---

## 🏗️ Kiến trúc hệ thống

```mermaid
graph TB
    subgraph CLIENT["🖥️ Client Machine (JavaFX)"]
        direction TB
        A[LoginController] --> B[HomeController\nBidder Dashboard]
        A --> C[SellerController\nSeller Dashboard]
        A --> D[AdminController\nAdmin Dashboard]
        SC[ServerConfig\nIP · PORT · TIMEOUT · connect · payload]
        US[UserSession\ncurrentUser · role]
        B & C & D --> SC
        B & C & D --> US
        B --> PREFS[Java Preferences API\nSaved Products]
    end

    subgraph SERVER["⚙️ Server Machine (JVM)"]
        direction TB
        SM[ServerMain\nTCP :8080 · 28 commands\nTimer settle/10s]
        SM --> UD[UserDAO\nAuth · Wallet · Finance]
        SM --> PD[ProductDAO\nCRUD · Bidding · Settlement]
        SM --> CD[ChatDAO\nMessages]
        UD & PD & CD --> DC[DatabaseConnection\nMySQL JDBC]
        UD --> PU[PasswordUtil\nSHA-256 + Pepper]
    end

    subgraph DB["🗄️ MySQL Database"]
        T1[(users)] & T2[(products)] & T3[(bid_history)]
        T4[(deposit_requests)] & T5[(withdraw_requests)] & T6[(chat_messages)]
    end

    subgraph FILES["📁 File System"]
        PROP[server.properties] & UP[uploads/]
    end

    SC -- TCP Socket\nLAN timeout=5s --> SM
    DC --> DB
    PD --> UP
    SC -- reads --> PROP
```

---

## 📐 Class Diagram

```mermaid
classDiagram
    direction TB

    class User {
        <<abstract>>
        #int id
        #String username
        #String password
        #String role
        #long balance
        +getUsername() String
        +getRole() String
    }

    class Admin
    class Seller
    class Bidder

    User <|-- Admin
    User <|-- Seller
    User <|-- Bidder

    class Product {
        <<abstract>>
        #int id
        #String name
        #long startPrice
        #long currentPrice
        #Timestamp endTime
        #String sellerUsername
        #String highestBidder
        #String status
        #String category
        +getSpecificDetails()* String
    }

    class Vehicle {
        -String engineType
        -int mileage
        +getSpecificDetails() String
    }
    class Electronics {
        -String brand
        -int warrantyMonths
        +getSpecificDetails() String
    }
    class FineArt {
        -String artist
        -int creationYear
        +getSpecificDetails() String
    }
    class Antique {
        -String era
        -String material
        +getSpecificDetails() String
    }
    class GeneralProduct {
        -String description
        -String condition
        +getSpecificDetails() String
    }

    Product <|-- Vehicle
    Product <|-- Electronics
    Product <|-- FineArt
    Product <|-- Antique
    Product <|-- GeneralProduct

    class ProductStatus {
        <<enumeration>>
        PENDING
        ACTIVE
        ENDING_REQUESTED
        COMPLETED
    }

    class UserRole {
        <<enumeration>>
        BIDDER
        SELLER
        ADMIN
    }

    Product --> ProductStatus : status
    User --> UserRole : role

    class UserDAO {
        +login(username, password) User
        +register(username, password, role) boolean
        +getBalance(username) long
        +requestDeposit(username, amount) boolean
        +processDeposit(id, approve) boolean
        +requestWithdraw(username, amount) String
        +processWithdraw(id, approve) boolean
        +settleExpiredAuctions() void
        +getSystemRevenue() long
    }

    class ProductDAO {
        +addProduct(product, hours, image) String
        +getAllActiveProducts() String
        +getPendingProducts() String
        +reviewProduct(id, approve) boolean
        +requestEndAuction(id, seller) boolean
        +approveEndAuction(id) boolean
        +rejectEndRequest(id) boolean
        +placeBid(productId, bidder, amount) String
        +deleteProduct(id) boolean
        +getBidHistory(id) String
        +getParticipatedAuctions(user) String
    }

    class ChatDAO {
        +sendMessage(sender, receiver, msg) boolean
        +getMessagesForUser(username) String
        +getChatUserList() String
    }

    class ProfileController {
        -String previousDashboard
        -Runnable onCloseCallback
        -boolean editMode
        +setOnClose(Runnable) void
        +openAs(targetUsername, onClose) void
        +handleBack(ActionEvent) void
        +handleEditToggle(ActionEvent) void
        +handleSaveProfile(ActionEvent) void
        +handleChangeAvatar() void
    }

    class PublicProfileController {
        -String targetUsername
        -String viewerRole
        -Runnable onCloseCallback
        +setTarget(username, role, onClose) void
        +loadPublicProfile() void
        +hideReportButton() void
        +handleBack(ActionEvent) void
        +handleReport(ActionEvent) void
    }

    class ReportUtils {
        +reportProduct(root, productId, name)$ void
        +reportUser(root, username, role)$ void
        -showDialog(root, subject, subtitle, reasons, prefix)$ void
        -sendReport(message, root)$ void
    }

    class DatabaseConnection {
        +getConnection()$ Connection
    }

    class PasswordUtil {
        -PEPPER$ String
        +hash(password)$ String
        +verify(input, hash)$ boolean
        +isHashed(password)$ boolean
    }

    class ServerConfig {
        +IP$ String
        +PORT$ int
        +TIMEOUT$ int
        +connect()$ Socket
        +payload(response)$ String
    }

    class UserSession {
        +currentUser$ String
        +role$ String
    }

    class ServerMain {
        +main(args)$ void
    }

    class HomeController {
        -int selectedProductId
        -String currentScreen
        -Timeline balanceTimer
        -Timeline auctionTimer
        -Timeline chatRefreshTimer
        -Set~Integer~ savedProductIds
        +handlePlaceBid(e) void
        +handleMenuHomeClick(e) void
        +handleMenuHistoryClick(e) void
        +handleMenuSupportClick(e) void
        +handleLogout(e) void
    }

    class SellerController {
        -String selectedCategoryCode
        -Timeline autoUpdateTimeline
        -Timeline chatRefreshTimer
        +handlePostItem(e) void
        +handleOpenChat(e) void
        +handleNavStats(e) void
        +handleLogout(e) void
    }

    class AdminController {
        -String activePanel
        -String currentChatUser
        -Timeline autoRefreshTimer
        -Timeline chatAdminTimer
        +handleNavAuctions(e) void
        +handleNavPayments(e) void
        +handleNavChat(e) void
        +handleLogout(e) void
    }

    ServerMain --> UserDAO
    ServerMain --> ProductDAO
    ServerMain --> ChatDAO
    UserDAO --> DatabaseConnection
    UserDAO --> PasswordUtil
    UserDAO --> User : creates
    ProductDAO --> DatabaseConnection
    ProductDAO --> Product : creates
    ChatDAO --> DatabaseConnection

    HomeController --> ServerConfig
    HomeController --> UserSession
    SellerController --> ServerConfig
    SellerController --> UserSession
    AdminController --> ServerConfig
    AdminController --> UserSession
```

---

## 🔄 Vòng đời sản phẩm

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING : ADD_PRODUCT\n(Seller đăng)

    PENDING --> ACTIVE : REVIEW_PRODUCT; APPROVE\n(Admin duyệt ✔)
    PENDING --> Deleted1 : REVIEW_PRODUCT; REJECT\n(Admin từ chối ✕)
    Deleted1 --> [*]

    ACTIVE --> ACTIVE : PLACE_BID\ncurrent_price↑\nhoàn tiền bidder cũ

    ACTIVE --> ENDING_REQUESTED : REQUEST_END_AUCTION\n(Seller yêu cầu kết thúc)
    ENDING_REQUESTED --> ACTIVE : REJECT_END_REQUEST\n(Admin từ chối)
    ENDING_REQUESTED --> COMPLETED : APPROVE_END_AUCTION\n(Admin duyệt → settlement)

    ACTIVE --> COMPLETED : end_time ≤ NOW()\nTimer 10s tự động

    ACTIVE --> Deleted2 : DELETE_PRODUCT\n(Admin xóa → hoàn tiền bidder)
    Deleted2 --> [*]

    COMPLETED --> [*]

    note right of PENDING : ● Ẩn khỏi sàn\n● Chờ Admin duyệt
    note right of ACTIVE : ● Hiển thị trên sàn\n● Đồng hồ đếm ngược
    note right of ENDING_REQUESTED : ● Ẩn khỏi sàn\n● Seller thấy 🟠 CHỜ KẾT THÚC
    note right of COMPLETED : ● Tiền đã thanh toán\n● Seller +99%, Admin +1%
```

---

## 💰 Luồng tiền

```mermaid
stateDiagram-v2
    direction TB

    state "Ví Bidder" as BW {
        [*] --> B_EMPTY : Đăng ký (balance=0)
        B_EMPTY --> B_FUNDED : Nạp tiền\nAdmin duyệt APPROVED
        B_FUNDED --> B_BIDDING : PLACE_BID\nbalance -= bid_amount
        B_BIDDING --> B_REFUNDED : Bị outbid\nbalance += old_price
        B_REFUNDED --> B_BIDDING : Đặt giá lại
        B_BIDDING --> B_WON : Thắng phiên\n(tiền đã xử lý)
        B_FUNDED --> B_WITHDRAW : REQUEST_WITHDRAW\nbalance -= amount (tạm giữ)
        B_WITHDRAW --> B_FUNDED : Admin REJECT\n(hoàn lại)
    }

    state "Ví Seller" as SW {
        [*] --> S_INIT : Đăng ký (balance=0)
        S_INIT --> S_EARN : Phiên kết thúc\nbalance += 99%×finalPrice
        S_EARN --> S_WITHDRAW : REQUEST_WITHDRAW
    }

    state "Ví Admin\n(Doanh thu hệ thống)" as AW {
        [*] --> A_EARN
        A_EARN --> A_EARN : Mỗi phiên kết thúc\nbalance += 1%×finalPrice
    }

    B_WON --> SW : 99% → Seller
    B_WON --> AW : 1% → Admin (hoa hồng)
```

---

## 🔑 Sequence: Đặt giá

```mermaid
sequenceDiagram
    actor Bidder
    participant HC as HomeController
    participant SC as ServerConfig
    participant SM as ServerMain
    participant PD as ProductDAO
    participant DB as MySQL

    Bidder->>HC: handlePlaceBid(productId=P, amount=X)
    activate HC
    HC->>SC: connect()
    SC-->>HC: Socket (timeout 5s)
    HC->>SM: PLACE_BID;P;username;X
    activate SM
    SM->>PD: placeBid(P, username, X)
    activate PD

    PD->>DB: BEGIN TRANSACTION
    PD->>DB: SELECT current_price, highest_bidder, status FROM products WHERE id=P FOR UPDATE
    DB-->>PD: {price=C, prevBidder=V, status=S}

    alt status != ACTIVE
        PD-->>SM: FAIL;Phiên đã kết thúc!
    else X <= C
        PD-->>SM: FAIL;Đã có người trả giá cao hơn!
    else Hợp lệ
        PD->>DB: SELECT balance FROM users WHERE username=Bidder FOR UPDATE
        DB-->>PD: myBalance=M
        alt M < X
            PD-->>SM: FAIL;Số dư không đủ!
        else Giao dịch thành công
            PD->>DB: UPDATE users SET balance=balance-X WHERE username=Bidder
            Note over PD,DB: Trừ tiền Bidder mới
            opt prevBidder tồn tại AND ≠ Bidder
                PD->>DB: UPDATE users SET balance=balance+C WHERE username=prevBidder
                Note over PD,DB: Hoàn tiền Bidder cũ
            end
            PD->>DB: UPDATE products SET current_price=X, highest_bidder=Bidder WHERE id=P
            PD->>DB: INSERT INTO bid_history(product_id, bidder_username, bid_amount)
            PD->>DB: COMMIT
            PD-->>SM: SUCCESS;Đặt giá thành công!
        end
    end

    SM-->>HC: response
    deactivate SM
    deactivate PD
    HC->>HC: showBidResultPopup(success, message)
    HC->>HC: loadLiveAuctions() · loadBalance() · loadBidHistory(P)
    deactivate HC
```

---

## 🔐 Sequence: Đăng nhập

```mermaid
sequenceDiagram
    actor User
    participant LC as LoginController
    participant SC as ServerConfig
    participant SM as ServerMain
    participant UD as UserDAO
    participant PU as PasswordUtil
    participant DB as MySQL

    User->>LC: handleLogin(username, password)
    activate LC
    LC->>SC: connect()
    SC-->>LC: Socket (timeout 5s)
    LC->>SM: LOGIN;username;password
    activate SM
    SM->>UD: login(username, password)
    activate UD
    UD->>DB: SELECT id,username,password,role FROM users WHERE username=?
    DB-->>UD: {id, stored_pass, role}

    alt stored_pass là hash (64 ký tự hex)
        UD->>PU: verify(password, stored_pass)
        PU-->>UD: true / false
    else stored_pass là plaintext (tài khoản cũ)
        UD->>UD: password.equals(stored_pass)
        Note over UD: Nếu khớp → auto-migrate
        UD->>DB: UPDATE users SET password=hash(password) WHERE username=?
    end

    alt Xác thực thành công
        UD-->>SM: User(role)
        SM-->>LC: SUCCESS;ROLE
        LC->>LC: UserSession.currentUser = username
        LC-->>User: Navigate to Dashboard[ROLE]
    else Xác thực thất bại
        UD-->>SM: null
        SM-->>LC: FAIL;Sai tài khoản hoặc mật khẩu
        LC-->>User: showError(message)
    end

    deactivate UD
    deactivate SM
    deactivate LC
```

---

## 📦 Sequence: Đăng & Duyệt sản phẩm

```mermaid
sequenceDiagram
    actor Seller
    participant SC as SellerController
    participant SM as ServerMain
    participant PD as ProductDAO
    participant DB as MySQL
    actor Admin
    participant AC as AdminController

    Seller->>SC: handlePostItem(form)
    activate SC
    SC->>SM: ADD_PRODUCT;ART;name;price;24;seller;img;artist|2020
    activate SM
    SM->>PD: addProduct(FineArt object, 24h, "img.jpg")
    activate PD
    PD->>DB: INSERT INTO products (..., status='PENDING')
    DB-->>PD: newId=42
    PD-->>SM: SUCCESS;42
    deactivate PD
    SM-->>SC: SUCCESS;42
    SC->>SM: UPLOAD_IMAGE;42;img.jpg;base64data...
    SM->>SM: decode base64 → save uploads/42_img.jpg
    SM->>PD: updateImage(42, "uploads/42_img.jpg")
    SM-->>SC: SUCCESS;Tải lên thành công!
    SC-->>Seller: Popup "Chờ Admin duyệt"
    deactivate SC
    deactivate SM

    Note over Admin: Timer 3s → loadPendingProducts()
    Admin->>AC: bấm ✔ DUYỆT (id=42)
    activate AC
    AC->>SM: REVIEW_PRODUCT;42;APPROVE
    activate SM
    SM->>PD: reviewProduct(42, true)
    activate PD
    PD->>DB: UPDATE products SET status='ACTIVE' WHERE id=42 AND status='PENDING'
    DB-->>PD: 1 row affected
    PD-->>SM: true
    deactivate PD
    SM-->>AC: SUCCESS;Đã duyệt sản phẩm!
    deactivate SM
    AC-->>Admin: Xóa khỏi bảng chờ duyệt
    deactivate AC

    Note over Seller: Timer 2s → Sản phẩm xuất hiện trên sàn
```

---

## ⏰ Sequence: Kết thúc phiên & Thanh toán

```mermaid
sequenceDiagram
    participant TT as Timer Thread\n(every 10s)
    participant UD as UserDAO
    participant DB as MySQL
    participant SellerWallet as Seller Wallet
    participant AdminWallet as Admin Wallet

    loop Mỗi 10 giây
        TT->>UD: settleExpiredAuctions()
        activate UD
        UD->>DB: SELECT id, current_price, seller_username, highest_bidder\nFROM products\nWHERE end_time <= NOW() AND status = 'ACTIVE'
        DB-->>UD: [{id=42, price=5,000,000, seller=s1, winner=b1}]

        UD->>DB: BEGIN TRANSACTION

        alt highest_bidder != 'CHƯA CÓ'
            Note over UD: adminFee = 5,000,000 × 1% = 50,000
            Note over UD: sellerNet = 5,000,000 - 50,000 = 4,950,000
            UD->>DB: UPDATE users SET balance=balance+4,950,000\nWHERE username='s1'
            UD-->>SellerWallet: +4,950,000đ (99%)
            UD->>DB: UPDATE users SET balance=balance+50,000\nWHERE role='ADMIN' LIMIT 1
            UD-->>AdminWallet: +50,000đ (1%)
        else Không có bidder
            Note over UD: Phiên kết thúc, không có người mua
        end

        UD->>DB: UPDATE products SET status='COMPLETED' WHERE id=42
        UD->>DB: COMMIT
        deactivate UD
    end
```

---

## 💬 Sequence: Chat hỗ trợ

```mermaid
sequenceDiagram
    actor User as Bidder / Seller
    participant CTRL as HomeController\nor SellerController
    participant SM as ServerMain
    participant CD as ChatDAO
    participant DB as MySQL
    participant AC as AdminController
    actor Admin

    User->>CTRL: Nhập tin nhắn → bấm GỬI ▶
    activate CTRL
    CTRL->>SM: SEND_MESSAGE;username;nội dung tin nhắn
    activate SM
    SM->>CD: sendMessage(username, "ADMIN", message)
    activate CD
    CD->>DB: INSERT INTO chat_messages\n(sender=username, receiver='ADMIN', message)
    DB-->>CD: OK
    CD-->>SM: true
    deactivate CD
    SM-->>CTRL: SUCCESS;Đã gửi!
    deactivate SM
    CTRL->>CTRL: loadChatMessages() → cập nhật UI
    deactivate CTRL

    Note over AC: Timer 3s → loadChatUserList() + loadAdminMessages()

    Admin->>AC: Click chọn username trong danh sách
    activate AC
    AC->>SM: GET_MESSAGES;username
    activate SM
    SM->>CD: getMessagesForUser(username)
    activate CD
    CD->>DB: SELECT sender, message, sent_at\nFROM chat_messages\nWHERE (sender=? AND receiver='ADMIN')\n   OR (sender='ADMIN' AND receiver=?)\nORDER BY sent_at ASC
    DB-->>CD: danh sách tin nhắn
    CD-->>SM: "sender|message|time;..."
    deactivate CD
    SM-->>AC: data
    deactivate SM
    AC-->>Admin: Hiển thị hội thoại
    deactivate AC

    Admin->>AC: Nhập phản hồi → bấm GỬI ▶
    activate AC
    AC->>SM: SEND_ADMIN_REPLY;username;phản hồi
    SM->>CD: sendMessage("ADMIN", username, reply)
    CD->>DB: INSERT INTO chat_messages\n(sender='ADMIN', receiver=username, message)
    SM-->>AC: SUCCESS;Đã gửi!
    AC->>AC: loadAdminMessages(username)
    deactivate AC
```

---

## ⚙️ Cấu hình & Khởi chạy

### 1. Cấu hình server

Chỉnh sửa file `server.properties` (không cần recompile):

```properties
# IP của máy chạy server
server.ip=192.168.1.13

# Port TCP (mặc định 8080)
server.port=8080

# Timeout kết nối và đọc (ms) — tăng nếu mạng chậm
server.timeout=5000
```

### 2. Khởi động

```bash
# Khởi động Server trước
java -cp auction.jar com.uet.auction.server.ServerMain

# Sau đó khởi động Client
java -cp auction.jar com.uet.auction.client.RunClient
```

### 3. Công nghệ sử dụng

| Thành phần | Phiên bản |
|---|---|
| Java | 21 |
| JavaFX | 21.0.2 |
| MySQL Connector/J | 8.2.0 |
| Build | Apache Maven |
| Giao tiếp | TCP Socket port 8080 |
| Bảo mật | SHA-256 + Pepper |
| Config | Java Properties + Java Preferences API |

---

> 📄 Tài liệu chi tiết: [`BIDDINGXXX_TaiLieuHeThong.md`](BIDDINGXXX_TaiLieuHeThong.md)  
> 🔧 UML đầy đủ (PlantUML): [`UML_BIDDINGXXX_DETAILED.puml`](UML_BIDDINGXXX_DETAILED.puml)
