# BIDDINGXXX — Hệ thống Đấu giá Trực tuyến

## 1. Mô tả bài toán

**BIDDINGXXX** là ứng dụng đấu giá trực tuyến theo mô hình **Client–Server** đa luồng, cho phép nhiều người dùng đồng thời tham gia đấu giá các mặt hàng theo thời gian thực thông qua giao thức TCP Socket.

**Phạm vi hệ thống:**
- **Người bán (Seller):** Đăng bán sản phẩm (xe cộ, đồ điện tử, tác phẩm nghệ thuật, đồ cổ, hàng tổng hợp), theo dõi lịch sử bán hàng.
- **Người mua (Bidder):** Xem danh sách phiên đấu giá, đặt giá thầu, theo dõi trạng thái đấu giá, chat thời gian thực.
- **Quản trị viên (Admin):** Duyệt sản phẩm, quản lý người dùng, xem thống kê hệ thống.

---

## 2. Công nghệ sử dụng

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ | Java 21 |
| Giao diện | JavaFX 21 + FXML + CSS |
| Giao tiếp mạng | TCP Socket (đa luồng) |
| Cơ sở dữ liệu | MySQL 8 |
| Connection Pool | HikariCP 5.1.0 |
| Build tool | Apache Maven 3 |
| Test | JUnit 5 |

**Yêu cầu môi trường:**
- JDK 21+
- MySQL Server 8.0+
- Maven 3.8+

---

## 3. Cấu trúc thư mục

```
baitaplon12/
├── README.md
└── auction/                          # Module Maven chính
    ├── pom.xml
    ├── server.properties             # Cấu hình IP/port server
    └── src/
        └── main/
            ├── java/com/uet/auction/
            │   ├── server/
            │   │   ├── ServerMain.java           # Điểm khởi động Server
            │   │   ├── dao/
            │   │   │   ├── UserDAO.java
            │   │   │   ├── ProductDAO.java
            │   │   │   └── ChatDAO.java
            │   │   ├── model/
            │   │   │   ├── User.java / Admin.java / Seller.java / Bidder.java
            │   │   │   └── Product.java / Antique.java / Electronics.java / ...
            │   │   └── util/
            │   │       ├── DatabaseConnection.java
            │   │       └── PasswordUtil.java
            │   └── client/
            │       ├── RunClient.java            # Điểm khởi động Client
            │       ├── ClientApp.java            # Cấu hình JavaFX
            │       ├── Launcher.java
            │       ├── ServerConfig.java
            │       ├── controller/               # Xử lý logic giao diện
            │       │   ├── LoginController.java
            │       │   ├── DashboardController.java
            │       │   ├── HomeController.java
            │       │   ├── SellerController.java
            │       │   ├── ProductController.java
            │       │   ├── AdminController.java
            │       │   ├── ProfileController.java
            │       │   └── SettingsController.java
            │       └── view/                     # Giao diện FXML + CSS
            │           ├── Login.fxml
            │           ├── Dashboard.fxml
            │           ├── Home.fxml
            │           ├── SellerDashboard.fxml
            │           ├── AdminDashboard.fxml
            │           ├── ProductManagement.fxml
            │           └── style.css
            └── resources/
                └── server.properties
```

---

## 4. Vị trí file `.jar`

Sau khi build, các file JAR nằm tại:

```
auction/target/
├── server.jar   ← chạy phía Server
├── client.jar   ← chạy phía Client (giao diện JavaFX)
└── launcher.jar ← launcher dự phòng
```

---

## 5. Hướng dẫn cài đặt và chạy

### Bước 1 — Cài đặt cơ sở dữ liệu

1. Tạo schema MySQL và import file SQL (liên hệ nhóm để lấy script).
2. Mở file `auction/src/main/resources/server.properties` và điền thông tin kết nối:

```properties
# Địa chỉ IP của máy chạy Server (127.0.0.1 nếu chạy cùng máy)
server.ip=127.0.0.1
server.port=8080
```

3. Mở `auction/src/main/java/com/uet/auction/server/util/DatabaseConnection.java` và cập nhật URL, username, password MySQL.

### Bước 2 — Build dự án

```bash
cd auction
mvn package -DskipTests
```

### Bước 3 — Chạy Server (chạy TRƯỚC)

```bash
java -jar target/server.jar
```

> Server lắng nghe tại cổng **8080**. Cần chạy Server trước khi mở Client.

### Bước 4 — Chạy Client (chạy SAU)

```bash
java -jar target/client.jar
```

> Có thể mở nhiều cửa sổ Client để test nhiều người dùng đồng thời.

### Chạy bằng Maven (không cần build JAR)

```bash
# Terminal 1 — Server
mvn exec:java@server

# Terminal 2 — Client
mvn exec:java@client
```

---

## 6. Danh sách chức năng đã hoàn thành

### Xác thực & Phân quyền
- [x] Đăng nhập theo vai trò (Admin / Seller / Bidder)
- [x] Đăng ký tài khoản mới
- [x] Phân quyền giao diện theo vai trò

### Phía Người mua (Bidder)
- [x] Xem danh sách phiên đấu giá đang diễn ra theo danh mục
- [x] Đặt giá thầu theo thời gian thực
- [x] Tự động đặt giá (auto-bid)
- [x] Theo dõi lịch sử tham gia đấu giá
- [x] Chat thời gian thực trong phòng đấu giá
- [x] Nhận thông báo kết quả đấu giá (popup)
- [x] Xem hồ sơ công khai người dùng khác

### Phía Người bán (Seller)
- [x] Đăng sản phẩm đấu giá (xe cộ, điện tử, nghệ thuật, đồ cổ, tổng hợp)
- [x] Upload ảnh sản phẩm
- [x] Quản lý số dư / nạp tiền / rút tiền
- [x] Xem lịch sử bán hàng

### Phía Quản trị viên (Admin)
- [x] Duyệt / từ chối sản phẩm đăng bán
- [x] Quản lý người dùng
- [x] Xem tổng quan hệ thống (thống kê phiên đấu giá, thanh toán)
- [x] Quyết toán phiên đấu giá hết hạn tự động

### Hệ thống
- [x] Kiến trúc đa luồng Server xử lý nhiều Client đồng thời
- [x] Giao tiếp qua TCP Socket với giao thức lệnh tùy chỉnh
- [x] Connection Pool HikariCP cho cơ sở dữ liệu
- [x] Mã hóa mật khẩu

---

## 7. Phân chia công việc

| Thành viên | Vai trò | Phạm vi phụ trách |
|---|---|---|
| Thông | Core Server & Database | `server.dao`, `server.model`, `server.util`, `ServerMain` |
| Thành | Giao diện (Front-end) | Tất cả file `.fxml`, `style.css` |
| Phong | Client Logic A | `HomeController`, `ProductController`, `SellerController`, `LoginController`, `UserSession` |
| Sơn | Client Logic B & Admin | `AdminController`, `DashboardController`, `ClientApp`, `SettingsController` |

---

## 8. Sơ đồ kiến trúc hệ thống

```mermaid
classDiagram
    %% ==========================================
    %% THƯ VIỆN & KHUÔN MẪU HỆ THỐNG
    %% ==========================================
    class Application {
        <<JavaFX Core>>
        +start(Stage primaryStage)* void
    }
    class Thread {
        <<Java Core>>
        +run()* void
        +start() void
    }

    %% ==========================================
    %% TẦNG GIAO DIỆN & LUỒNG MẠNG PHÍA CLIENT (Presentation)
    %% ==========================================
    class RunClient {
        +main(String[] args)$ void
    }
    
    class ClientApp {
        +start(Stage primaryStage) void
        +main(String[] args)$ void
    }
    
    class UserSession {
        <<Singleton / State Holder>>
        +String currentUser$
        +String role$
    }
    
    class LoginController {
        -RadioButton rbBidder
        -RadioButton rbSeller
        -ToggleGroup roleGroup
        -TextField txtUsername
        -PasswordField txtPassword
        -Button btnLogin
        -Label lblMessage
        -TextField txtRegEmail
        -PasswordField txtRegPassword
        -PasswordField txtRegConfirm
        +handleLogin(ActionEvent event) void
        +handleRegister(ActionEvent event) void
    }

    class DashboardController {
        -BorderPane mainBorderPane
        +initialize(URL location, ResourceBundle resources) void
        -loadView(String fxmlFileName) void
        ~showHome(ActionEvent event) void
        ~showProductManagement(ActionEvent event) void
        ~showSettings(ActionEvent event) void
        ~handleLogout(ActionEvent event) void
    }
    
    class HomeController {
        -Label lblActiveCount
        -Label lblSaved
        -Label lblEndingSoon
        -StackPane rootStackPane
        -VBox vboxAuctionList
        -VBox vboxBidHistory
        -TextField txtBidAmount
        +initialize(URL location, ResourceBundle resources) void
        +handlePlaceBid(ActionEvent event) void
    }

    class SellerController {
        -Button btnCatVehicle
        -Button btnCatElec
        -Button btnCatArt
        -Button btnCatAntique
        -Label lblBalance
        +initialize(URL location, ResourceBundle resources) void
        -sendFinanceRequest(String type, String amount) void
        +handleLogout() void
    }
    
    class ProductController {
        -TextField txtName
        -TextField txtStartPrice
        -TextField txtDuration
        -Label lblMessage
        -VBox paneUploadImage
        -TextArea txtDescription
        +initialize(URL location, ResourceBundle resources) void
        +handleSaveProduct(ActionEvent event) void
        +handleUploadImageClick() void
    }

    class AdminController {
        -StackPane adminRootStackPane
        -VBox panelOverview
        -VBox panelAuctions
        -VBox panelPayments
        +initialize(URL location, ResourceBundle resources) void
        ~handleLogout(ActionEvent event) void
        -showAlert(AlertType type, String title, String content) void
    }

    class SettingsController {
        <<Controller>>
    }

    %% ==========================================
    %% TẦNG MẠNG ĐA LUỒNG & ĐIỀU PHỐI PHÍA SERVER (Core Server)
    %% ==========================================
    class ServerMain {
        +main(String[] args)$ void
    }

    %% ==========================================
    %% TẦNG TIỆN ÍCH & TRUY XUẤT CƠ SỞ DỮ LIỆU (DAO)
    %% ==========================================
    class DatabaseConnection {
        -String URL$
        -String USER$
        -String PASS$
        +getConnection() Connection$
    }

    class UserDAO {
        +login(String username, String password) User
        +settleExpiredAuctions() void
    }

    class ProductDAO {
        +addProduct(Product product, int durationHours, String imageName) String
        +getProductsByCategory(String category) List~Product~
        +getParticipatedAuctions(String username) String
        +getProductDetail(int productId) String
    }

    class ChatDAO {
        <<DAO>>
        +saveMessage(int productId, String sender, String content) boolean
        +getChatHistory(int productId) String
    }

    %% ==========================================
    %% TẦNG MÔ HÌNH DỮ LIỆU (MODELS)
    %% ==========================================
    class User {
        <<abstract>>
        #int id
        #String username
        #String password
        #String role
        #long balance
        +User(int id, String username, String password, String role)
        +getId() int
        +getUsername() String
        +getRole() String
        +getBalance() long
    }
    
    class Admin {
        +Admin(int id, String username, String password)
    }
    
    class Seller {
        +Seller(int id, String username, String password)
    }
    
    class Bidder {
        +Bidder(int id, String username, String password)
    }

    class Product {
        <<abstract>>
        #int id
        #String name
        #long startPrice
        #long currentPrice
        #String sellerUsername
        #String highestBidder
        #String status
        #String category
        +Product(String name, long startPrice, String sellerUsername, String category)
        +getSpecificDetails()* String
        +getId() int
        +getName() String
        +getStartPrice() long
        +getCategory() String
    }
    
    class Antique {
        -String era
        -String material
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
    
    class GeneralProduct {
        -String description
        -String condition
        +getSpecificDetails() String
    }
    
    class Vehicle {
        -String engineType
        -int mileage
        +getSpecificDetails() String
    }

    %% ==========================================
    %% ĐỊNH NGHĨA QUAN HỆ TOÀN HỆ THỐNG
    %% ==========================================
    
    Application <|-- ClientApp : Kế thừa
    
    User <|-- Admin : IS-A
    User <|-- Seller : IS-A
    User <|-- Bidder : IS-A
    
    Product <|-- Antique : IS-A
    Product <|-- Electronics : IS-A
    Product <|-- FineArt : IS-A
    Product <|-- GeneralProduct : IS-A
    Product <|-- Vehicle : IS-A

    RunClient ..> ClientApp : Khởi chạy
    ClientApp ..> LoginController : ĐIỀU HƯỚNG MÀN HÌNH CHÍNH
    
    DashboardController ..> HomeController : Load View Con
    DashboardController ..> ProductController : Load View Con
    DashboardController ..> SettingsController : Load View Con
    
    LoginController ..> UserSession : Ghi nhận User đăng nhập
    HomeController ..> UserSession : Đọc thông tin phiên
    SellerController ..> UserSession : Đọc thông tin phiên
    ProductController ..> UserSession : Đọc thông tin phiên
    AdminController ..> UserSession : Đọc thông tin phiên
    
    %% Mối quan hệ Socket từ Client lên Server
    LoginController ..> ServerMain : Giao tiếp qua mạng TCP
    SellerController ..> ServerMain : Giao tiếp qua mạng TCP
    ProductController ..> ServerMain : Giao tiếp qua mạng TCP
    HomeController ..> ServerMain : Giao tiếp qua mạng TCP
    AdminController ..> ServerMain : Giao tiếp qua mạng TCP
    
    %% Server phụ thuộc vào DAO để điều phối CSDL
    ServerMain ..> DatabaseConnection : Thiết lập cổng kết nối chung
    ServerMain ..> UserDAO : Gọi quyết toán ngầm / Xác thực
    ServerMain ..> ProductDAO : Gọi xử lý đặt giá / Thêm sản phẩm
    ServerMain ..> ChatDAO : Điều phối phòng chat real-time
    
    UserDAO ..> DatabaseConnection : Xin mở Connection vật lý
    ProductDAO ..> DatabaseConnection : Xin mở Connection vật lý
    ChatDAO ..> DatabaseConnection : Xin mở Connection vật lý
    
    UserDAO ..> User : Thực thể hóa từ DB
    ProductDAO ..> Product : Thực thể hóa từ DB
```

---

## 9. Báo cáo & Demo

- **Báo cáo PDF:** _(thêm link vào đây)_
- **Video demo:** _(thêm link vào đây)_
