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
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class SellerController implements Initializable {

    // --- CÁC BIẾN LIÊN KẾT VỚI GIAO DIỆN ---
    @FXML private VBox vboxMyItems;
    @FXML private Label lblSellerName;
    @FXML private TextField txtProductName;
    @FXML private TextField txtStartPrice;
    @FXML private TextField txtDuration;
    @FXML private VBox paneUploadImage;
    @FXML private Label lblSellerBalance;

    private final String SERVER_IP = "10.11.83.224"; // Đổi thành IP LAN nếu chạy 2 máy
    private final int SERVER_PORT = 8080;
    private File selectedImageFile = null;
    private String lastBalanceData = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (UserSession.currentUser != null && !UserSession.currentUser.isEmpty()) {
            lblSellerName.setText(UserSession.currentUser.toUpperCase());
        }
        // Tự động tải danh sách sản phẩm khi vừa vào trang
        loadMyItems();
        javafx.animation.Timeline balanceSync = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2), e -> loadSellerBalance())
        );
        balanceSync.setCycleCount(javafx.animation.Timeline.INDEFINITE);
        balanceSync.play();
    }

    // ==========================================
    // 1. CHỌN ẢNH SẢN PHẨM
    // ==========================================
    @FXML
    void handleChooseImage(MouseEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn ảnh sản phẩm");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );
        
        File file = fileChooser.showOpenDialog(paneUploadImage.getScene().getWindow());
        if (file != null) {
            selectedImageFile = file;
            paneUploadImage.getChildren().clear();
            Label lblSuccess = new Label("✔ Đã chọn: " + file.getName());
            lblSuccess.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold; -fx-font-size: 12px;");
            paneUploadImage.getChildren().add(lblSuccess);
        }
    }

    // ==========================================
    // 2. ĐĂNG SẢN PHẨM MỚI
    // ==========================================
    @FXML
    void handlePostItem(ActionEvent event) {
        String name = txtProductName.getText().trim();
        String price = txtStartPrice.getText().trim();
        String duration = txtDuration.getText().trim();

        if (name.isEmpty() || price.isEmpty() || duration.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Lỗi", "Vui lòng nhập đủ thông tin!");
            return;
        }

        try {
            long startPrice = Long.parseLong(price);
            int hours = Integer.parseInt(duration);
            String imageName = (selectedImageFile != null) ? selectedImageFile.getName() : "NONE";

            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("ADD_ITEM;" + name + ";" + startPrice + ";" + hours + ";" + UserSession.currentUser + ";" + imageName);
                
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    showAlert(Alert.AlertType.INFORMATION, "Thành công", "Sản phẩm đã lên sàn đấu giá!");
                    
                    // Reset Form
                    txtProductName.clear(); txtStartPrice.clear(); txtDuration.clear();
                    selectedImageFile = null;
                    paneUploadImage.getChildren().clear();
                    Label lblPrompt = new Label("☁ Kéo Thả Hình Ảnh Tại Đây");
                    lblPrompt.setStyle("-fx-text-fill: #b8b6d0; -fx-font-weight: bold; -fx-font-size: 12px;");
                    paneUploadImage.getChildren().add(lblPrompt);

                    // Cập nhật lại bảng danh sách bên dưới
                    loadMyItems();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Thất bại", response);
                }
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể kết nối Server!");
        }
    }

    // ==========================================
    // 3. TẢI DANH SÁCH SẢN PHẨM & VẼ GIAO DIỆN
    // ==========================================
    private void loadMyItems() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_MY_ITEMS;" + UserSession.currentUser);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String dataStr = response.length() > 8 ? response.substring(8) : "";
                    
                    Platform.runLater(() -> {
                        // Giữ lại Header (index 0), xóa các dòng cũ
                        if (vboxMyItems.getChildren().size() > 1) {
                            vboxMyItems.getChildren().remove(1, vboxMyItems.getChildren().size());
                        }

                        if (dataStr.isEmpty()) return;

                        String[] items = dataStr.split(";");
                        for (String item : items) {
                            String[] info = item.split(",");
                            if (info.length >= 5) {
                                // Gắn dữ liệu vào từng hàng
                                HBox row = createItemRow(info[0], info[1], info[2], info[3], info[4]);
                                vboxMyItems.getChildren().add(row);
                            }
                        }
                    });
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private HBox createItemRow(String id, String name, String startPrice, String currentPrice, String bidder) {
        HBox row = new HBox();
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 15px;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + id); lblId.setPrefWidth(80); lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");
        
        Label lblName = new Label(name); lblName.setMaxWidth(Double.MAX_VALUE); HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblStart = new Label(startPrice + "đ"); lblStart.setPrefWidth(120); lblStart.setStyle("-fx-text-fill: #aaa;");
        
        Label lblCurrent = new Label(currentPrice + "đ"); lblCurrent.setPrefWidth(120); 
        lblCurrent.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold;");

        Label lblBidder = new Label(bidder); lblBidder.setPrefWidth(100); 
        lblBidder.setAlignment(Pos.CENTER_RIGHT); lblBidder.setStyle("-fx-text-fill: #ffb4a8; -fx-font-weight: bold;");

        // KHỐI NÚT HÀNH ĐỘNG (XEM / XÓA)
        HBox actionBox = new HBox(5); actionBox.setAlignment(Pos.CENTER_RIGHT); actionBox.setPrefWidth(100);

        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-border-color: black; -fx-font-weight: 900; -fx-font-size: 9px; -fx-padding: 3 8; -fx-cursor: hand;");
        btnView.setOnAction(e -> showItemDetails(id, name, startPrice, currentPrice, bidder));

        Button btnDelete = new Button("XÓA");
        btnDelete.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-border-color: black; -fx-font-weight: 900; -fx-font-size: 9px; -fx-padding: 3 8; -fx-cursor: hand;");
        btnDelete.setOnAction(e -> handleDeleteItem(id, name));

        actionBox.getChildren().addAll(btnView, btnDelete);
        row.getChildren().addAll(lblId, lblName, lblStart, lblCurrent, lblBidder, actionBox);
        
        return row;
    }

    // ==========================================
    // 4. XỬ LÝ CHI TIẾT & XÓA SẢN PHẨM
    // ==========================================
    private void showItemDetails(String id, String name, String start, String current, String bidder) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Chi tiết sản phẩm");
        alert.setHeaderText("MÃ PHIÊN: #" + id);
        alert.setContentText("Tên: " + name + "\nGiá khởi điểm: " + start + "đ\nGiá hiện tại: " + current + "đ\nTop Bidder: " + bidder);
        alert.showAndWait();
    }

    private void handleDeleteItem(String id, String name) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Bạn muốn xóa phiên đấu giá: " + name + "?");
        confirm.setContentText("Hành động này không thể hoàn tác!");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("DELETE_ITEM;" + id);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS")) {
                    showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa sản phẩm!");
                    loadMyItems(); // Tải lại bảng ngay lập tức
                } else {
                    showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể xóa sản phẩm này.");
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    // ==========================================
    // 5. ĐĂNG XUẤT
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
            stage.setTitle("BIDDINGXXX - Đăng nhập");
            stage.centerOnScreen();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    // 1. Hàm cập nhật số dư thời gian thực
    private void loadSellerBalance() {
        new Thread(() -> {
            try (Socket socket = new Socket("10.11.83.224", 8080);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                 
                out.println("GET_BALANCE;" + UserSession.currentUser);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    String balance = response.split(";")[1];
                    
                    // Chỉ cập nhật giao diện nếu số dư có thay đổi (ví dụ: vừa bán được hàng)
                    if (!balance.equals(lastBalanceData)) {
                        lastBalanceData = balance;
                        javafx.application.Platform.runLater(() -> lblSellerBalance.setText(balance + " VNĐ"));
                    }
                }
            } catch (Exception e) { /* Lỗi kết nối ngầm không cần báo ra UI */ }
        }).start();
    }

    // 2. Hàm gửi yêu cầu Nạp tiền
    @FXML
    void handleRequestDeposit(ActionEvent event) {
        String amount = showInputDialog("Nạp tiền", "Nhập số tiền muốn nạp:");
        if (amount != null) sendFinanceRequest("REQUEST_DEPOSIT", amount);
    }

    // 3. Hàm gửi yêu cầu Rút tiền
    @FXML
    void handleRequestWithdraw(ActionEvent event) {
        String amount = showInputDialog("Rút tiền", "Nhập số tiền muốn rút:");
        if (amount != null) sendFinanceRequest("REQUEST_WITHDRAW", amount);
    }

    // --- Hàm phụ trợ gửi lệnh lên Server ---
    private void sendFinanceRequest(String command, String amount) {
        try (Socket socket = new Socket("10.11.83.224", 8080);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            
            out.println(command + ";" + UserSession.currentUser + ";" + amount);
            String resp = in.readLine();
            if (resp != null && resp.startsWith("SUCCESS")) {
                showAlert(Alert.AlertType.INFORMATION, "Thành công", resp.split(";")[1]);
                loadSellerBalance(); // Cập nhật lại ngay sau khi rút (vì rút sẽ bị trừ tiền tạm thời)
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", resp.split(";")[1]);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private String showInputDialog(String title, String header) {
        javafx.scene.control.TextInputDialog dialog = new javafx.scene.control.TextInputDialog("100000");
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        return dialog.showAndWait().orElse(null);
    }
}