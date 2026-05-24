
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
    %% TẦNG GIAO DIỆN & LUỒNG MẠNG PHÍA CLIENT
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
        +String balance$
    }
    
    class ClientSocketManager {
        <<Singleton>>
        -ClientSocketManager instance$
        -Socket socket
        -BufferedReader in
        -PrintWriter out
        -ClientSocketManager()
        +getInstance() ClientSocketManager$
        +connect(String host, int port) boolean
        +sendRequest(String action, String data) void
        +receiveResponse() String
        +closeConnection() void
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
    }

    %% ==========================================
    %% TẦNG MẠNG ĐA LUỒNG PHÍA SERVER
    %% ==========================================
    class AuctionServer {
        -int PORT$
        +main(String[] args)$ void
    }
    
    class ClientHandler {
        <<Thread-Per-Request>>
        -Socket socket
        -BufferedReader reader
        -PrintWriter writer
        -String authenticatedUser
        +ClientHandler(Socket socket)
        +run() void
        +handleClientRequests() void
        +sendToClient(String message) void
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
        +checkLogin(String user, String pass) String
        +registerUser(String user, String pass, String role) boolean
        +updateBalance(String user, long amount, String type) boolean
    }

    class ProductDAO {
        +addProduct(Product product) boolean
        +getProductsByCategory(String category) List~Product~
        +placeBid(int productId, String bidder, long bidAmount) boolean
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
        +User(int id, String username, String password, String role)
        +getPermissions()* String
        +getId() int
        +getUsername() String
        +getPassword() String
        +getRole() String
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
        +Product(String name, long startPrice, Timestamp endTime, String sellerUsername, String category)
        +getSpecificDetails()* String
        +getId() int
        +getName() String
        +getStartPrice() long
        +getCurrentPrice() long
        +getEndTime() Timestamp
        +getSellerUsername() String
        +getHighestBidder() String
        +getStatus() String
        +getCategory() String
    }
    
    class Antique {
        -String era
        -String material
        +Antique(String name, long startPrice, Timestamp endTime, String sellerUsername, String era, String material)
        +getSpecificDetails() String
        +getEra() String
        +getMaterial() String
    }
    
    class Electronics {
        -String brand
        -int warrantyMonths
        +Electronics(String name, long startPrice, Timestamp endTime, String sellerUsername, String brand, int warrantyMonths)
        +getSpecificDetails() String
        +getBrand() String
        +getWarrantyMonths() int
    }
    
    class FineArt {
        -String artist
        -int creationYear
        +FineArt(String name, long startPrice, Timestamp endTime, String sellerUsername, String artist, int creationYear)
        +getSpecificDetails() String
        +getArtist() String
        +getCreationYear() int
    }
    
    class GeneralProduct {
        -String description
        -String condition
        +GeneralProduct(String name, long startPrice, Timestamp endTime, String sellerUsername, String description, String condition)
        +getSpecificDetails() String
        +getDescription() String
        +getCondition() String
    }
    
    class Vehicle {
        -String engineType
        -int mileage
        +Vehicle(String name, long startPrice, Timestamp endTime, String sellerUsername, String engineType, int mileage)
        +getSpecificDetails() String
        +getEngineType() String
        +getMileage() int
    }

    %% ==========================================
    %% ĐỊNH NGHĨA QUAN HỆ TOÀN HỆ THỐNG
    %% ==========================================
    
    %% 1. Quan hệ Kế thừa
    Application <|-- ClientApp : Kế thừa
    Thread <|-- ClientHandler : Kế thừa
    
    User <|-- Admin : IS-A
    User <|-- Seller : IS-A
    User <|-- Bidder : IS-A
    
    Product <|-- Antique : IS-A
    Product <|-- Electronics : IS-A
    Product <|-- FineArt : IS-A
    Product <|-- GeneralProduct : IS-A
    Product <|-- Vehicle : IS-A

    %% 2. Quan hệ Sở hữu (Aggregation / Composition)
    AuctionServer o-- ClientHandler : Chứa
    ClientHandler o-- Socket : Quản lý

    %% 3. Quan hệ Phụ thuộc (Dependency)
    RunClient ..> ClientApp : Khởi chạy
    ClientApp ..> LoginController : Gọi
    
    LoginController ..> ClientSocketManager : Gửi lệnh
    SellerController ..> ClientSocketManager : Gửi lệnh
    ProductController ..> ClientSocketManager : Gửi lệnh
    
    LoginController ..> UserSession : Ghi log
    SellerController ..> UserSession : Đọc
    ProductController ..> UserSession : Đọc
    
    ClientHandler ..> DatabaseConnection : Yêu cầu kết nối
    ClientHandler ..> UserDAO : Gọi thao tác
    ClientHandler ..> ProductDAO : Gọi thao tác
    
    UserDAO ..> User : Trả về đối tượng
    ProductDAO ..> Product : Trả về đối tượng
```
