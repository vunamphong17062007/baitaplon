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
    └── src/
        ├── main/
        │   ├── java/com/uet/auction/
        │   │   ├── server/
        │   │   │   ├── ServerMain.java           # Điểm khởi động Server
        │   │   │   ├── dao/
        │   │   │   │   ├── UserDAO.java
        │   │   │   │   ├── ProductDAO.java
        │   │   │   │   └── ChatDAO.java
        │   │   │   ├── model/
        │   │   │   │   ├── User.java
        │   │   │   │   ├── Admin.java
        │   │   │   │   ├── Seller.java
        │   │   │   │   ├── Bidder.java
        │   │   │   │   ├── Product.java
        │   │   │   │   ├── Antique.java
        │   │   │   │   ├── Electronics.java
        │   │   │   │   ├── FineArt.java
        │   │   │   │   ├── GeneralProduct.java
        │   │   │   │   └── Vehicle.java
        │   │   │   └── util/
        │   │   │       ├── DatabaseConnection.java
        │   │   │       └── PasswordUtil.java
        │   │   └── client/
        │   │       ├── RunClient.java            # Điểm khởi động Client
        │   │       ├── ClientApp.java            # Cấu hình JavaFX
        │   │       ├── Launcher.java             # Launcher GUI tích hợp
        │   │       ├── ServerConfig.java
        │   │       ├── controller/               # Xử lý logic giao diện
        │   │       │   ├── BaseController.java   # Abstract base cho các controller
        │   │       │   ├── LoginController.java
        │   │       │   ├── DashboardController.java
        │   │       │   ├── HomeController.java
        │   │       │   ├── SellerController.java
        │   │       │   ├── ProductController.java
        │   │       │   ├── AdminController.java
        │   │       │   ├── ProfileController.java
        │   │       │   ├── PublicProfileController.java
        │   │       │   ├── SettingsController.java
        │   │       │   ├── UserSession.java      # Singleton lưu trạng thái đăng nhập
        │   │       │   ├── ServerTask.java       # Async TCP helper
        │   │       │   ├── UIHelper.java         # Tiện ích UI dùng chung
        │   │       │   ├── CategoryUtils.java    # Tiện ích danh mục sản phẩm
        │   │       │   └── ReportUtils.java      # Tiện ích báo cáo vi phạm
        │   │       └── view/                     # Giao diện FXML + CSS
        │   │           ├── Login.fxml
        │   │           ├── Dashboard.fxml
        │   │           ├── Home.fxml
        │   │           ├── SellerDashboard.fxml
        │   │           ├── SellerHistory.fxml
        │   │           ├── AdminDashboard.fxml
        │   │           ├── ProductManagement.fxml
        │   │           ├── ProfilePage.fxml
        │   │           ├── PublicProfilePage.fxml
        │   │           ├── AuctionResultPopup.fxml
        │   │           ├── FinancePopup.fxml
        │   │           ├── Settings.fxml
        │   │           └── style.css
        │   └── resources/
        │       └── server.properties             # Cấu hình IP/port server
        └── test/
            └── java/com/uet/auction/
                ├── client/
                │   └── ServerConfigPayloadTest.java
                └── server/
                    ├── dao/
                    │   ├── PlaceBidLogicTest.java
                    │   └── UserAuthTest.java
                    ├── model/
                    │   └── ProductModelTest.java
                    └── util/
                        └── PasswordUtilTest.java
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
    %% TẦNG KHỞI ĐỘNG (Entry Points)
    %% ==========================================
    class Application {
        <<JavaFX Core>>
        +start(Stage)* void
    }

    class RunClient {
        +main(String[] args)$ void
    }
    class ClientApp {
        +start(Stage primaryStage) void
        +main(String[] args)$ void
    }
    class Launcher {
        -Process serverProcess
        -boolean serverDetectedAlive
        -TextArea logArea
        -Label lblServerStatus
        -Timeline statusChecker
        +start(Stage stage) void
        -startServer() void
        -stopServer() void
        -startClient() void
        -rebuildProject() void
        -pingServer() void
        -isPortOpen(String host, int port) boolean
        -findClientJar() File
        -findMaven() String
        -appendLog(String msg) void
    }
    class ServerConfig {
        <<utility>>
        +String IP$
        +int PORT$
        +int TIMEOUT$
        +payload(String response)$ String
        +connect()$ Socket
    }

    %% ==========================================
    %% TẦNG SESSION & TRẠNG THÁI CLIENT
    %% ==========================================
    class UserSession {
        <<Singleton>>
        +String currentUser$
        +String role$
    }

    %% ==========================================
    %% TẦNG CONTROLLER - BASE
    %% ==========================================
    class BaseController {
        <<abstract>>
        #getRootStackPane()* StackPane
        #stopAllTimers()* void
        #doLogout(Node source) void
        #openPublicProfile(String targetUsername) void
        #showOverlay(Parent overlayRoot) void
        #removeOverlay(Parent overlayRoot) void
        #sendToServer(String command)$ String
    }

    %% ==========================================
    %% TẦNG CONTROLLER - SCREENS
    %% ==========================================
    class LoginController {
        -TextField txtUsername
        -PasswordField txtPassword
        -RadioButton rbBidder, rbSeller
        -Label lblMessage, lblRegMessage
        +handleLogin(ActionEvent) void
        +handleRegister(ActionEvent) void
    }
    class DashboardController {
        -BorderPane mainBorderPane
        +initialize(URL, ResourceBundle) void
        -loadView(String fxmlFileName) void
        ~showHome(ActionEvent) void
        ~showProductManagement(ActionEvent) void
        ~showSettings(ActionEvent) void
        ~handleLogout(ActionEvent) void
    }
    class HomeController {
        -StackPane rootStackPane
        -VBox vboxAuctionList, vboxBidHistory
        -TextField txtBidAmount, txtChatInput
        -Label lblBalance, lblActiveCount, lblEndingSoon, lblSaved
        -int selectedProductId
        -String currentScreen
        -Set~Integer~ savedProductIds
        -Timeline balanceTimer, auctionTimer, chatRefreshTimer
        +initialize(URL, ResourceBundle) void
        +getRootStackPane() StackPane
        +stopAllTimers() void
        +handlePlaceBid(ActionEvent) void
        -loadLiveAuctions() void
        -loadBalance() void
        -loadBidHistory(int productId) void
        -handleAutoBid(ActionEvent) void
        -openAutoBidSetupPopup() void
        -openFinancePopup(String type) void
        -loadParticipatedHistory() void
        -loadChatMessages() void
        -handleSendChatMessage(ActionEvent) void
    }
    class SellerController {
        -StackPane rootStackPane
        -VBox mainContentPane, historyPane, statsPane
        -TextField txtProductName, txtStartPrice, txtDuration
        -Label lblSellerName, lblSellerBalance
        -File selectedImageFile
        -Timeline autoUpdateTimeline, chatRefreshTimer
        +initialize(URL, ResourceBundle) void
        +getRootStackPane() StackPane
        +stopAllTimers() void
        -handlePostItem(ActionEvent) void
        -loadMyItems() void
        -loadSellerHistory() void
        -loadStatsData() void
        -handleRequestWithdraw(ActionEvent) void
        -showEndAuctionConfirm(int productId) void
    }
    class AdminController {
        -StackPane adminRootStackPane
        -VBox panelOverview, panelAuctions, panelPayments
        -HBox panelChat
        -String currentChatUser, activePanel
        -Timeline autoRefreshTimer, chatAdminTimer
        +initialize(URL, ResourceBundle) void
        +getRootStackPane() StackPane
        +stopAllTimers() void
        -loadAllUsers() void
        -loadSystemRevenue() void
        -loadPendingProducts() void
        -loadEndingProducts() void
        -loadPendingRequests() void
        -handleReviewProduct(int id, boolean approve) void
        -handleProcessFinance(String type, int id, boolean ok) void
        -loadChatUserList() void
        -handleSendAdminReply(ActionEvent) void
    }
    class ProductController {
        -TextField txtName, txtStartPrice, txtDuration
        -TextArea txtDescription
        -ComboBox~String~ cbCategory
        -Label lblMessage
        +initialize(URL, ResourceBundle) void
        +handleAddProduct(ActionEvent) void
        -handleUploadImageAction() void
    }
    class ProfileController {
        -StackPane rootStackPane
        -ImageView imgAvatar
        -Label lblDisplayName, lblRoleBadge
        -TextField txtFullName, txtPhone, txtCity
        -VBox vboxActivity
        -boolean editMode
        +initialize(URL, ResourceBundle) void
        +openAs(String targetUsername, Runnable onClose) void
        -loadProfile(String username) void
        -loadStats(String username, String role) void
        -loadAvatar(String username) void
        -loadActivity(String username, String role) void
        -handleEditToggle(ActionEvent) void
        -handleSaveProfile(ActionEvent) void
        -handleChangeAvatar() void
        -showCropPopup(File originalFile, Image original) void
    }
    class PublicProfileController {
        -StackPane rootPane
        -ImageView imgAvatar
        -Label lblDisplayName, lblUsername, lblRoleBadge, lblCity
        -VBox vboxPublicInfo, vboxActivity
        -String targetUsername, viewerRole
        +initialize(URL, ResourceBundle) void
        +setTarget(String targetUsername, String viewerRole, Runnable onClose) void
        -loadPublicProfile() void
        -loadProfileData() void
        -buildActivityPanel(String role, String actData) void
        -handleReport(ActionEvent) void
    }
    class SettingsController {
        <<Controller>>
    }

    %% ==========================================
    %% TẦNG TIỆN ÍCH CLIENT
    %% ==========================================
    class ServerTask {
        <<utility>>
        +run(String command, Consumer~String~ onResult)$ void
        +run(String command)$ void
    }
    class UIHelper {
        <<utility>>
        +createLoadingNode()$ VBox
        +createEmptyState(String message)$ VBox
        +formatPrice(long price)$ String
        +formatVND(long price)$ String
        +createDimmer(Node popup, double opacity)$ StackPane
        +setNavActive(Button active, Button... inactives)$ void
        +buildChatBubble(String sender, String msg, String time, boolean isSelf)$ VBox
        +loadAvatarAsync(String username, ImageView img, Label lbl, Runnable onFail)$ void
        +showNotificationPopup(StackPane root, boolean success, String message)$ void
    }
    class CategoryUtils {
        <<utility>>
        +getDisplayName(String code)$ String
        +getDetailLabels(String code)$ String[]
        +buildDetailText(String category, String d1, String d2)$ String
    }
    class ReportUtils {
        <<utility>>
        +reportProduct(StackPane root, int productId, String name)$ void
        +reportUser(StackPane root, String targetUsername, String role)$ void
        -showDialog(StackPane root, String title, String[] reasons, Consumer~String~ onSend)$ void
        -sendReport(String message, StackPane root)$ void
    }

    %% ==========================================
    %% TẦNG SERVER CORE
    %% ==========================================
    class ServerMain {
        -ExecutorService pool
        -UserDAO userDAO
        -ProductDAO productDAO
        -ChatDAO chatDAO
        +main(String[] args)$ void
    }

    %% ==========================================
    %% TẦNG DAO
    %% ==========================================
    class UserDAO {
        +login(String username, String password) User
        +register(String username, String password, String role) boolean
        +getProfile(String username) String
        +getPublicProfile(String targetUsername, String viewerRole) String
        +updateProfile(String username, String fullName, String phone, String city) boolean
        +saveAvatar(String username, String base64Data) boolean
        +getAvatarBase64(String username) String
        +getUserStats(String username) String
        +getAllUsers() String
        +deleteUser(String username) boolean
        +getBalance(String username) long
        +requestDeposit(String username, long amount) boolean
        +getPendingDeposits() String
        +processDeposit(int requestId, boolean isApproved) boolean
        +requestWithdraw(String username, long amount) String
        +processWithdraw(int requestId, boolean isApproved) boolean
        +getSystemRevenue() long
        +settleExpiredAuctions() void
    }
    class ProductDAO {
        +addProduct(Product product, int durationHours, String imageName) String
        +getMyProducts(String username) String
        +getPublicActivity(String target, String targetRole, String viewerRole) String
        +getPendingProducts() String
        +requestEndAuction(int productId, String seller) boolean
        +getEndingRequestedProducts() String
        +approveEndAuction(int productId) boolean
        +rejectEndRequest(int productId) boolean
        +reviewProduct(int id, boolean approve) boolean
        +getAllActiveProducts() String
        +deleteProduct(int productId) boolean
        +updateImage(int productId, String path) boolean
        +placeBid(int productId, String bidderUsername, long bidAmount) String
        +getProductDetail(int productId) String
        +getBidHistory(int productId) String
        +getSellerHistory(String username) String
        +getParticipatedAuctions(String username) String
        +setAutoBid(int productId, String username, long maxBid, long increment) String
        +cancelAutoBid(int productId, String username) String
        +getAutoBid(int productId, String username) String
        -triggerAutoBids(int productId, long currentPrice, String currentWinner) void
    }
    class ChatDAO {
        +sendMessage(String sender, String receiver, String message) boolean
        +getMessagesForUser(String username) String
        +getChatUserList() String
    }

    %% ==========================================
    %% TẦNG TIỆN ÍCH SERVER
    %% ==========================================
    class DatabaseConnection {
        <<utility>>
        -String URL$
        -String USER$
        -String PASS$
        -HikariDataSource dataSource$
        +getConnection()$ Connection
    }
    class PasswordUtil {
        <<utility>>
        -String PEPPER$
        +hash(String password)$ String
        +verify(String input, String storedHash)$ boolean
        +isHashed(String password)$ boolean
    }

    %% ==========================================
    %% TẦNG MODEL
    %% ==========================================
    class User {
        <<abstract>>
        #int id
        #String username
        #String password
        #String role
        +getId() int
        +getUsername() String
        +getRole() String
        +getPermissions()* String
    }
    class Admin {
        +Admin(int id, String username, String password)
        +getPermissions() String
    }
    class Seller {
        +Seller(int id, String username, String password)
        +getPermissions() String
    }
    class Bidder {
        +Bidder(int id, String username, String password)
        +getPermissions() String
    }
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
        +getName() String
        +getStartPrice() long
        +getSellerUsername() String
        +getCategory() String
        +getSpecificDetails()* String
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
    %% QUAN HỆ - ENTRY POINTS
    %% ==========================================
    Application <|-- ClientApp
    Application <|-- Launcher
    RunClient ..> ClientApp : khởi chạy
    ClientApp ..> LoginController : load màn hình đầu tiên

    %% ==========================================
    %% QUAN HỆ - CONTROLLERS
    %% ==========================================
    BaseController <|-- HomeController
    BaseController <|-- SellerController
    BaseController <|-- AdminController

    DashboardController ..> HomeController : load view
    DashboardController ..> ProductController : load view
    DashboardController ..> SettingsController : load view

    LoginController ..> UserSession : ghi session
    HomeController ..> UserSession : đọc session
    SellerController ..> UserSession : đọc session
    AdminController ..> UserSession : đọc session
    ProductController ..> UserSession : đọc session

    HomeController ..> ProfileController : mở overlay profile cá nhân
    HomeController ..> PublicProfileController : mở overlay profile người khác
    SellerController ..> ProfileController : mở overlay profile cá nhân
    AdminController ..> PublicProfileController : mở overlay profile người khác

    HomeController ..> ReportUtils : báo cáo sản phẩm/user
    PublicProfileController ..> ReportUtils : báo cáo user

    HomeController ..> CategoryUtils : lấy tên/label danh mục
    SellerController ..> CategoryUtils : lấy tên/label danh mục
    AdminController ..> CategoryUtils : lấy tên/label danh mục

    HomeController ..> UIHelper : format, UI components
    SellerController ..> UIHelper : format, UI components
    AdminController ..> UIHelper : format, UI components
    ProfileController ..> UIHelper : load avatar async
    PublicProfileController ..> UIHelper : load avatar async

    %% ==========================================
    %% QUAN HỆ - GIAO TIẾP MẠNG (Client → Server)
    %% ==========================================
    HomeController ..> ServerTask : async TCP call
    SellerController ..> ServerTask : async TCP call
    AdminController ..> ServerTask : async TCP call
    ProfileController ..> ServerTask : async TCP call
    PublicProfileController ..> ServerTask : async TCP call
    ServerTask ..> ServerConfig : lấy IP/PORT, tạo Socket
    LoginController ..> ServerConfig : kết nối trực tiếp

    %% ==========================================
    %% QUAN HỆ - SERVER CORE → DAO
    %% ==========================================
    ServerMain ..> UserDAO : xác thực, quản lý user
    ServerMain ..> ProductDAO : đặt giá, quản lý sản phẩm
    ServerMain ..> ChatDAO : chat real-time

    %% ==========================================
    %% QUAN HỆ - DAO → DB & MODEL
    %% ==========================================
    UserDAO ..> DatabaseConnection : lấy Connection
    ProductDAO ..> DatabaseConnection : lấy Connection
    ChatDAO ..> DatabaseConnection : lấy Connection
    UserDAO ..> PasswordUtil : hash/verify mật khẩu
    UserDAO ..> User : tạo đối tượng từ DB
    ProductDAO ..> Product : tạo đối tượng từ DB

    %% ==========================================
    %% QUAN HỆ - MODEL INHERITANCE
    %% ==========================================
    User <|-- Admin
    User <|-- Seller
    User <|-- Bidder
    Product <|-- Antique
    Product <|-- Electronics
    Product <|-- FineArt
    Product <|-- GeneralProduct
    Product <|-- Vehicle
```

---

## 9. Báo cáo & Demo

- **Báo cáo PDF:** _https://drive.google.com/file/d/1vAQb7QBcGiW53ZGdCMTCOv83MXZW0APQ/view?usp=drive_link_
- **Video demo:** _https://drive.google.com/file/d/1czZ6GpHeqKjj_el-HWkXVUpmreCMp4n0/view?usp=drive_link_
