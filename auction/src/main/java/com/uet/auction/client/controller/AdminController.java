package com.uet.auction.client.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class AdminController implements Initializable {

    @FXML private VBox vboxUserList;
    
    // Các Label ở bảng Chi Tiết bên phải
    @FXML private Label lblDetailId;
    @FXML private Label lblDetailUsername;
    @FXML private Label lblDetailEmail;
    @FXML private Label lblDetailRole;

    private final String SERVER_IP = "192.168.1.13"; // IP máy của bạn
    private final int SERVER_PORT = 8080;
    private String lastUserData = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        System.out.println("Giao diện Quản trị viên (Admin) đã tải thành công!");
        loadAllUsers();
        Timeline autoRefresh = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            loadAllUsers(); 
        }));
        autoRefresh.setCycleCount(Timeline.INDEFINITE);
        autoRefresh.play(); 
    }

    // ==========================================
    // 1. TẢI DANH SÁCH NGƯỜI DÙNG TỪ SERVER
    // ==========================================
    // ==========================================
    // 1. TẢI DANH SÁCH NGƯỜI DÙNG TỪ SERVER (ĐÃ FIX LUỒNG NGẦM)
    // ==========================================
    private void loadAllUsers() {
        // 🔴 BỌC TOÀN BỘ LOGIC MẠNG VÀO MỘT LUỒNG (THREAD) RIÊNG
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_USERS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String dataStr = response.substring(8);

                    if (dataStr.equals(lastUserData)) {
                        return; // Ngừng chạy Thread này nếu dữ liệu không đổi
                    }
                    lastUserData = dataStr;

                    // 🟢 TRẢ KẾT QUẢ VỀ LUỒNG GIAO DIỆN CHÍNH ĐỂ VẼ LÊN MÀN HÌNH
                    Platform.runLater(() -> {
                        if (vboxUserList.getChildren().size() > 1) {
                            vboxUserList.getChildren().remove(1, vboxUserList.getChildren().size());
                        }
                        String[] users = dataStr.split(";");
                        for (String u : users) {
                            String[] info = u.split(",");
                            if (info.length >= 9) { 
                                HBox row = createRow(info[0], info[1], info[2], info[3], info[4], info[5], info[6], info[7], info[8]);
                                vboxUserList.getChildren().add(row);
                            }
                        }
                    });
                } else {
                    System.out.println("Lỗi khi tải danh sách người dùng: " + response);
                }
            } catch (Exception e) {
                // In ra terminal để biết lỗi mạng, không làm đơ giao diện
                System.out.println("❌ Lỗi luồng ngầm Admin: " + e.getMessage());
            }
        }).start(); // 🔴 QUAN TRỌNG: NHỚ GỌI .start()
    }

    // ==========================================
    // 2. VẼ GIAO DIỆN MỘT DÒNG NGƯỜI DÙNG
    // ==========================================
    // ==========================================
    // HÀM TẠO DÒNG DỮ LIỆU ĐÃ CĂN CHỈNH KÍCH THƯỚC
    // ==========================================
    private HBox createRow(String id, String username, String email, String role, String balance, String depAmt, String depId, String witAmt, String witId) {
        HBox row = new HBox(10); // Khoảng cách giữa các cột là 10px
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 15px 20px;");
        row.setAlignment(Pos.CENTER_LEFT);

        // 1. Cột ID (50px)
        Label lblId = new Label("#" + id);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        // 2. Cột Tên (150px)
        Label lblName = new Label(username);
        lblName.setPrefWidth(150);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        // 3. Cột Email (Co giãn tối đa)
        Label lblEmail = new Label(email);
        lblEmail.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblEmail, Priority.ALWAYS); // Chiếc lò xo đẩy các cột bên phải vào sát lề
        lblEmail.setStyle("-fx-text-fill: #aaa;");

        // 4. Cột Trạng thái (100px)
        Label lblRole = new Label(role);
        lblRole.setPrefWidth(100);
        lblRole.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold;");

        // 5. Cột Hành động (280px)
        HBox actionBox = new HBox(8); // Khoảng cách giữa các nút là 8px
        actionBox.setAlignment(Pos.CENTER_RIGHT);
        actionBox.setPrefWidth(350); // Nới rộng đủ chỗ cho 4 nút

        // Khởi tạo các nút cơ bản
        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-padding: 5 10; -fx-cursor: hand;");
        btnView.setOnAction(e -> showUserDetails(username, email, role, balance));

        Button btnDelete = new Button("XÓA");
        btnDelete.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-padding: 5 10; -fx-cursor: hand;");
        btnDelete.setOnAction(e -> handleDeleteUser(username));

        // Nếu có yêu cầu nạp tiền, nhét thêm 2 nút Duyệt/Từ chối vào TRƯỚC nút Xem/Xóa
        if (!depId.equals("0")) {
            Button btnApproveDep = new Button("NẠP(+" + depAmt + ")");
            btnApproveDep.setStyle("-fx-background-color: #4ade80; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnApproveDep.setOnAction(e -> handleProcessFinance("PROCESS_DEPOSIT", depId, "APPROVE", "Cộng " + depAmt + " cho " + username));

            Button btnRejectDep = new Button("HỦY NẠP");
            btnRejectDep.setStyle("-fx-background-color: #ffb703; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnRejectDep.setOnAction(e -> handleProcessFinance("PROCESS_DEPOSIT", depId, "REJECT", "Từ chối nạp tiền cho " + username));
            actionBox.getChildren().addAll(btnApproveDep, btnRejectDep);
        }

        // --- Nếu có YÊU CẦU RÚT TIỀN ---
        if (!witId.equals("0")) {
            Button btnApproveWit = new Button("RÚT(-" + witAmt + ")");
            btnApproveWit.setStyle("-fx-background-color: #00b4d8; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnApproveWit.setOnAction(e -> handleProcessFinance("PROCESS_WITHDRAW", witId, "APPROVE", "Xác nhận chuyển " + witAmt + " ra ngoài cho " + username));

            Button btnRejectWit = new Button("HỦY RÚT");
            btnRejectWit.setStyle("-fx-background-color: #ff4d4d; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnRejectWit.setOnAction(e -> handleProcessFinance("PROCESS_WITHDRAW", witId, "REJECT", "Từ chối rút (hoàn tiền) cho " + username));
            actionBox.getChildren().addAll(btnApproveWit, btnRejectWit);
        }

        // Nhét 2 nút cơ bản vào sau cùng
        actionBox.getChildren().addAll(btnView, btnDelete);

        // Gộp tất cả vào hàng
        row.getChildren().addAll(lblId, lblName, lblEmail, lblRole, actionBox);
        return row;
    }

    // ==========================================
    // 3. HIỂN THỊ CHI TIẾT LÊN BẢNG BÊN PHẢI
    // ==========================================
    private void showUserDetails(String username, String email, String role, String balance) {
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle("Thông tin tài khoản");
        info.setHeaderText("CHI TIẾT TÀI KHOẢN: " + username.toUpperCase());
        info.setContentText(
            "Tên đăng nhập: " + username + "\n" +
            "Email: " + email + "\n" +
            "Vai trò: " + role + "\n" +
            "Số dư ví: " + balance + " VNĐ" // Hiển thị số dư thực từ cột users.balance
        );
        info.showAndWait();
    }

    // ==========================================
    // 4. XÓA NGƯỜI DÙNG (CÓ HỎI XÁC NHẬN)
    // ==========================================
    private void handleDeleteUser(String username) {
        // Không cho phép Admin tự xóa chính mình
        if (username.equals(UserSession.currentUser)) {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Bạn không thể tự xóa tài khoản của chính mình!");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Bạn có chắc chắn muốn xóa tài khoản: " + username + "?");
        confirm.setContentText("Dữ liệu về người dùng này sẽ bị xóa vĩnh viễn khỏi hệ thống!");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("DELETE_USER;" + username);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS")) {
                    showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa tài khoản: " + username);
                    loadAllUsers(); // Làm mới lại danh sách ngay lập tức
                } else {
                    showAlert(Alert.AlertType.ERROR, "Lỗi", "Server từ chối lệnh xóa!");
                }
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Lỗi kết nối", "Không thể liên lạc với máy chủ.");
                e.printStackTrace();
            }
        }
    }

    // ==========================================
    // 5. HÀM ĐĂNG XUẤT CHO ADMIN
    // ==========================================
    @FXML
    void handleLogout(ActionEvent event) {
        try {
            UserSession.currentUser = "";
            UserSession.role = "";
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("BIDDINGXXX - Đăng nhập hệ thống");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    // ==========================================
    // HÀM GỬI LỆNH XỬ LÝ TIỀN LÊN SERVER (ĐÃ VIẾT LẠI)
    // ==========================================
    private boolean handleProcessDeposit(String reqId, String action) {
        try (Socket socket = new Socket("192.168.1.13", 8080); // Đổi thành IP LAN nếu cần
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            // Gửi lệnh: PROCESS_DEPOSIT;id;APPROVE (hoặc REJECT)
            out.println("PROCESS_DEPOSIT;" + reqId + ";" + action);
            String response = in.readLine();
            
            if (response != null && response.startsWith("SUCCESS")) {
                return true; // Server báo duyệt thành công
            } else {
                System.out.println("Lỗi từ server: " + response);
                return false; // Server báo lỗi
            }
        } catch (Exception e) { 
            e.printStackTrace(); 
            return false;
        }
    }

    // ==========================================
    // HÀM BẤM NÚT DUYỆT NHANH TRONG DANH SÁCH USER
    // ==========================================
    private void handleQuickApprove(String reqId, String username, String amount) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận dòng tiền");
        confirm.setHeaderText("Phê duyệt cộng " + amount + " VNĐ vào tài khoản " + username + "?");
        
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            
            // Gọi hàm xử lý và nhận kết quả true/false
            boolean isSuccess = handleProcessDeposit(reqId, "APPROVE");
            
            if (isSuccess) {
                Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                successAlert.setTitle("Thành công");
                successAlert.setHeaderText(null);
                successAlert.setContentText("Đã cộng tiền thành công cho người dùng: " + username);
                successAlert.showAndWait();
                
                // Tải lại danh sách người dùng để nút xanh biến mất
                loadAllUsers(); 
            } else {
                Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                errorAlert.setTitle("Thất bại");
                errorAlert.setHeaderText(null);
                errorAlert.setContentText("Hệ thống từ chối hoặc có lỗi xảy ra!");
                errorAlert.showAndWait();
            }
        }
    }
    // ==========================================
    // HÀM BẤM NÚT TỪ CHỐI NẠP TIỀN
    // ==========================================
    private void handleQuickReject(String reqId, String username, String amount) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận Hủy đơn");
        confirm.setHeaderText("TỪ CHỐI yêu cầu nạp " + amount + " VNĐ của tài khoản " + username + "?");
        confirm.setContentText("Người dùng này sẽ KHÔNG được cộng tiền vào ví.");
        
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            
            // Gửi lệnh REJECT lên Server
            boolean isSuccess = handleProcessDeposit(reqId, "REJECT");
            
            if (isSuccess) {
                Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                successAlert.setTitle("Thành công");
                successAlert.setHeaderText(null);
                successAlert.setContentText("Đã HỦY đơn nạp tiền của: " + username);
                successAlert.showAndWait();
                
                // Tải lại danh sách để các nút nạp/từ chối biến mất
                loadAllUsers(); 
            } else {
                Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                errorAlert.setTitle("Thất bại");
                errorAlert.setHeaderText(null);
                errorAlert.setContentText("Hệ thống không phản hồi hoặc có lỗi xảy ra!");
                errorAlert.showAndWait();
            }
        }
    }
    // ==========================================
    // HÀM TIỆN ÍCH: HIỂN THỊ POPUP THÔNG BÁO
    // ==========================================
    private void showAlert(Alert.AlertType type, String title, String content) {
        // Hàm runLater giúp đảm bảo hộp thoại luôn được mở trên luồng giao diện chính (JavaFX Application Thread)
        // Rất an toàn khi gọi từ các Thread chạy ngầm (như Timeline hay Socket)
        javafx.application.Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle(title);
            alert.setHeaderText(null); // Để null cho giao diện gọn gàng, không bị lặp tiêu đề
            alert.setContentText(content);
            alert.showAndWait();
        });
    }
    private void handleProcessFinance(String endpoint, String reqId, String action, String message) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận Giao dịch");
        confirm.setHeaderText(message + "?");
        
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Socket socket = new Socket("192.168.1.13", 8080);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println(endpoint + ";" + reqId + ";" + action);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    loadAllUsers(); // Cập nhật ngay lại danh sách
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
    }
}