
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
