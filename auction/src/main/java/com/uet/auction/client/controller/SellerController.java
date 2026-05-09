package com.uet.auction.client.controller;

import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.util.Duration;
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
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.collections.FXCollections;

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
    @FXML private ComboBox<String> cbCategory;
    @FXML private StackPane rootStackPane;
    @FXML private Label lblDetail1;
    @FXML private TextField txtDetail1;
    @FXML private Label lblDetail2;
    @FXML private TextField txtDetail2;
    @FXML private VBox vboxMyItems;
    @FXML private Label lblSellerName;
    @FXML private TextField txtProductName;
    @FXML private TextField txtStartPrice;
    @FXML private TextField txtDuration;
    @FXML private VBox paneUploadImage;
    @FXML private Label lblSellerBalance;

    private final String SERVER_IP = "192.168.1.13"; // Đổi thành IP LAN nếu chạy 2 máy
    private final int SERVER_PORT = 8080;
    private File selectedImageFile = null;
    private String lastBalanceData = "";
    private Timeline autoUpdateTimeline;
    private String lastItemsData = ""; // Biến bộ nhớ đệm để so sánh dữ liệu cũ và mới

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (UserSession.currentUser != null && !UserSession.currentUser.isEmpty()) {
            lblSellerName.setText(UserSession.currentUser.toUpperCase());
        }
        // Tự động tải danh sách sản phẩm khi vừa vào trang
        loadMyItems();
        // Khởi tạo danh sách Menu mặt hàng
        cbCategory.setItems(FXCollections.observableArrayList(
            "Xe cộ", "Đồ điện tử", "Đồ mỹ thuật", "Đồ cổ", "Khác"
        ));

        // Lắng nghe sự kiện: Mỗi khi người dùng chọn một mục khác trong ComboBox
        cbCategory.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                switch (newVal) {
                    case "Xe cộ":
                        lblDetail1.setText("ĐỘNG CƠ (Xăng/Điện)"); txtDetail1.setPromptText("VD: Xăng");
                        lblDetail2.setText("SỐ KM ĐÃ ĐI"); txtDetail2.setPromptText("VD: 5000");
                        break;
                    case "Đồ điện tử":
                        lblDetail1.setText("HÃNG SẢN XUẤT"); txtDetail1.setPromptText("VD: Apple");
                        lblDetail2.setText("BẢO HÀNH (Tháng)"); txtDetail2.setPromptText("VD: 12");
                        break;
                    case "Đồ mỹ thuật":
                        lblDetail1.setText("TÊN HỌA SĨ/TÁC GIẢ"); txtDetail1.setPromptText("VD: Picasso");
                        lblDetail2.setText("NĂM SÁNG TÁC"); txtDetail2.setPromptText("VD: 1990");
                        break;
                    case "Đồ cổ":
                        lblDetail1.setText("THỜI KỲ/TRIỀU ĐẠI"); txtDetail1.setPromptText("VD: Nhà Nguyễn");
                        lblDetail2.setText("CHẤT LIỆU"); txtDetail2.setPromptText("VD: Gốm sứ");
                        break;
                    default:
                        lblDetail1.setText("MÔ TẢ NGẮN"); txtDetail1.setPromptText("Nhập mô tả...");
                        lblDetail2.setText("TÌNH TRẠNG"); txtDetail2.setPromptText("VD: Mới 99%");
                        break;
                }
            }
        });
        autoUpdateTimeline = new Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2), e -> {
                loadMyItems();
                loadSellerBalance(); 
            })
        );
        autoUpdateTimeline.setCycleCount(Timeline.INDEFINITE);
        autoUpdateTimeline.play();
        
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
        // 🛡️ LỚP KHIÊN BẢO VỆ 1: Lọc ký tự cấm trong Tên sản phẩm
        name = name.replace(";", ",").replace("|", ",").replace("#", " No.");
        String price = txtStartPrice.getText().trim();
        String duration = txtDuration.getText().trim();
        String categorySelection = cbCategory.getValue(); // Lấy danh mục

        if (name.isEmpty() || price.isEmpty() || duration.isEmpty() || categorySelection == null) {
            showAlert(Alert.AlertType.WARNING, "Lỗi", "Vui lòng nhập đủ thông tin và chọn Danh mục!");
            return;
        }

        try {
            long startPrice = Long.parseLong(price);
            int hours = Integer.parseInt(duration);
            String imageName = (selectedImageFile != null) ? selectedImageFile.getName() : "NONE";

            // --- BƯỚC 1: DỊCH CATEGORY SANG MÃ CODE ---
            String categoryCode = "GENERAL";
            switch (categorySelection) {
                case "Xe cộ": categoryCode = "VEHICLE"; break;
                case "Đồ điện tử": categoryCode = "ELECTRONICS"; break;
                case "Đồ mỹ thuật": categoryCode = "ART"; break;
                case "Đồ cổ": categoryCode = "ANTIQUE"; break;
            }

            // --- BƯỚC 2: GOM THÔNG TIN ĐẶC THÙ LẠI BẰNG DẤU | ---
            String d1 = txtDetail1.getText().trim();
            String d2 = txtDetail2.getText().trim();
            // 🛡️ LỚP KHIÊN BẢO VỆ 2: Lọc ký tự cấm trong Chi tiết sản phẩm
            d1 = d1.replace(";", ",").replace("|", ",").replace("#", " No.");
            d2 = d2.replace(";", ",").replace("|", ",").replace("#", " No.");

            d1 = d1.isEmpty() ? "Trống" : d1;
            d2 = d2.isEmpty() ? "Trống" : d2;
            String specificDetails = d1 + "|" + d2;

            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                // Gửi lệnh MỚI bao gồm 8 thành phần
                out.println("ADD_PRODUCT;" + categoryCode + ";" + name + ";" + startPrice + ";" + hours + ";" + UserSession.currentUser + ";" + imageName + ";" + specificDetails);
                
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    // Lấy ID sản phẩm vừa được Server tạo
                    int newProductId = Integer.parseInt(response.split(";")[1]);

                    // NẾU CÓ CHỌN ẢNH -> MỞ MỘT KẾT NỐI MỚI TOANH ĐỂ UPLOAD
                    if (selectedImageFile != null) {
                        try (Socket imgSocket = new Socket(SERVER_IP, SERVER_PORT); // 🔴 TẠO SOCKET MỚI
                             PrintWriter imgOut = new PrintWriter(imgSocket.getOutputStream(), true);
                             BufferedReader imgIn = new BufferedReader(new InputStreamReader(imgSocket.getInputStream()))) {
                            
                            // Đọc và mã hóa ảnh
                            byte[] fileBytes = java.nio.file.Files.readAllBytes(selectedImageFile.toPath());
                            String base64Image = java.util.Base64.getEncoder().encodeToString(fileBytes);
                            
                            // Gửi lệnh lên Server qua Socket mới
                            imgOut.println("UPLOAD_IMAGE;" + newProductId + ";" + selectedImageFile.getName() + ";" + base64Image);
                            String uploadResponse = imgIn.readLine();
                            
                            if (uploadResponse == null || !uploadResponse.startsWith("SUCCESS")) {
                                System.out.println("⚠ Server báo lỗi khi lưu ảnh: " + uploadResponse);
                            }
                        } catch (Exception ex) {
                            System.out.println("⚠ Lỗi mạng khi gửi file ảnh: " + ex.getMessage());
                        }
                    }

                    // Cập nhật giao diện sau khi xong xuôi mọi thứ
                    showAlert(Alert.AlertType.INFORMATION, "Thành công", "Sản phẩm đã lên sàn đấu giá!");
                    
                    // Reset Form
                    txtProductName.clear(); txtStartPrice.clear(); txtDuration.clear();
                    txtDetail1.clear(); txtDetail2.clear(); cbCategory.getSelectionModel().clearSelection();
                    selectedImageFile = null;
                    paneUploadImage.getChildren().clear();
                    Label lblPrompt = new Label("☁ Kéo Thả Hình Ảnh Tại Đây");
                    lblPrompt.setStyle("-fx-text-fill: #b8b6d0; -fx-font-weight: bold; -fx-font-size: 12px;");
                    paneUploadImage.getChildren().add(lblPrompt);

                    lastItemsData = ""; // Ép làm mới danh sách
                    loadMyItems();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Thất bại", response.split(";")[1]);
                }
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Giá tiền và thời lượng phải là số!");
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

                out.println("GET_MY_PRODUCTS;" + UserSession.currentUser);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String dataStr = response.length() > 8 ? response.substring(8) : "";
                    
                    // Chỉ cập nhật nếu dữ liệu có thay đổi
                    if (!dataStr.equals(lastItemsData)) {
                        lastItemsData = dataStr;
                        
                        Platform.runLater(() -> {
                            // 🔴 ĐÃ SỬA: Xóa sạch toàn bộ các thẻ cũ trong danh sách
                            // Do thanh tiêu đề (Header) đã được chuyển ra ngoài file FXML nên không cần chừa lại index 0 nữa.
                            vboxMyItems.getChildren().clear();

                            if (dataStr.isEmpty()) return;

                            String[] items = dataStr.split(";");
                            for (String item : items) {
                                String[] info = item.split(",");
                                if (info.length >= 7) {
                                    // 🔴 ĐÃ SỬA: Gọi thẳng hàm, không truyền HBox ảo vào nữa
                                    HBox row = createItemRow(info[0], info[1], info[2], info[3], info[4], info[5], info[6]);
                                    vboxMyItems.getChildren().add(row);
                                }
                            }
                        });
                    }
                }
            } catch (Exception e) { 
                // Không in stack trace liên tục để tránh rác terminal nếu mất mạng
            }
        }).start();
    }

    // 🔴 ĐÃ SỬA: Xóa tham số HBox rowToRemove ở cuối
    private HBox createItemRow(String id, String name, String endTimeMsStr, String startPrice, String currentPrice, String bidder, String status) {
        
        HBox row = new HBox(10.0); 
        row.setStyle("-fx-background-color: transparent; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 15px;");
        row.setAlignment(Pos.CENTER_LEFT);

        // ... (Các đoạn code tạo Label CỘT MÃ, CỘT TÊN, CÒN LẠI, GIÁ... bạn giữ nguyên nhé) ...
        Label lblId = new Label("#" + id); 
        lblId.setPrefWidth(50); 
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");
        
        Label lblName = new Label(name); 
        lblName.setMaxWidth(Double.MAX_VALUE); 
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblTime = new Label("--:--:--");
        lblTime.setPrefWidth(80);
        lblTime.setAlignment(Pos.CENTER);
        lblTime.setStyle("-fx-text-fill: #eab308; -fx-font-weight: bold; -fx-font-size: 11px;");

        Label lblStart = new Label(startPrice + "đ"); 
        lblStart.setPrefWidth(100); 
        lblStart.setAlignment(Pos.CENTER_RIGHT);
        lblStart.setStyle("-fx-text-fill: #aaa;");
        
        Label lblCurrent = new Label(currentPrice + "đ"); 
        lblCurrent.setPrefWidth(100); 
        lblCurrent.setAlignment(Pos.CENTER_RIGHT);
        lblCurrent.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold;");

        Label lblBidder = new Label(bidder.equals("CHƯA CÓ") ? "---" : bidder); 
        lblBidder.setPrefWidth(90); 
        lblBidder.setAlignment(Pos.CENTER);
        lblBidder.setStyle("-fx-text-fill: #ffb4a8; -fx-font-weight: bold;");

        Label lblStatus = new Label();
        lblStatus.setPrefWidth(90);
        lblStatus.setAlignment(Pos.CENTER);

        // ... (Khối try-catch đếm ngược thời gian Timeline giữ nguyên) ...
        try {
            long endTimeMs = Long.parseLong(endTimeMsStr);
            Timeline countdown = new Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                long remainingMs = endTimeMs - System.currentTimeMillis();
                if (remainingMs <= 0 || status.equals("COMPLETED")) {
                    lblTime.setText("HẾT GIỜ");
                    lblTime.setStyle("-fx-text-fill: #8c8c8c; -fx-font-weight: bold; -fx-font-size: 11px;");
                    lblStatus.setText("🔴 ĐÃ CHỐT");
                    lblStatus.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px;");
                } else {
                    long h = remainingMs / 3600000;
                    long m = (remainingMs % 3600000) / 60000;
                    long s = (remainingMs % 60000) / 1000;
                    lblTime.setText(String.format("%02d:%02d:%02d", h, m, s));
                    lblStatus.setText("🟢 ĐANG CHẠY");
                    lblStatus.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold; -fx-font-size: 10px;");
                }
            }));
            countdown.setCycleCount(Timeline.INDEFINITE);
            countdown.play();
        } catch (Exception ex) {
            lblTime.setText("Lỗi T/G");
        }

        // 8. CỘT THAO TÁC
        HBox actionBox = new HBox(5); 
        actionBox.setAlignment(Pos.CENTER); 
        actionBox.setPrefWidth(90);
        
        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px; -fx-cursor: hand;");
        btnView.setOnAction(e -> showItemDetails(id, name, startPrice, currentPrice, bidder));

        Button btnDelete = new Button("XÓA");
        btnDelete.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px; -fx-cursor: hand;");
        
        // 🔴 ĐÃ SỬA Ở ĐÂY: Truyền chính biến 'row' của hàm này vào lệnh xóa
        btnDelete.setOnAction(e -> handleDeleteItem(id, name, row));

        actionBox.getChildren().addAll(btnView, btnDelete);

        row.getChildren().addAll(lblId, lblName, lblTime, lblStart, lblCurrent, lblBidder, lblStatus, actionBox);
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

    // 🔴 ĐÃ SỬA Ở ĐÂY: Thêm tham số 'rowToRemove'
    private void handleDeleteItem(String id, String name, HBox rowToRemove) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Bạn muốn xóa phiên đấu giá: " + name + "?");
        confirm.setContentText("Hành động này không thể hoàn tác!");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            
            // 🛡️ CHỐT CHẶN BẢO VỆ: XÓA NGAY LẬP TỨC TRÊN GIAO DIỆN
            // Làm cho thẻ biến mất tức thì để người dùng không thể bấm 2 lần
            vboxMyItems.getChildren().remove(rowToRemove);

            // 1. Chạy ngầm bằng Thread để kết nối Server
            new Thread(() -> {
                try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                    // Gửi lệnh xóa
                    out.println("DELETE_PRODUCT;" + id);
                    String response = in.readLine();

                    // 2. Quay lại luồng giao diện chính để thông báo
                    Platform.runLater(() -> {
                        if (response != null && response.startsWith("SUCCESS")) {
                            lastItemsData = ""; // Xóa bộ nhớ đệm
                            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa sản phẩm khỏi hệ thống!");
                        } else {
                            // Xóa lỗi: Khôi phục lại giao diện và báo lỗi
                            lastItemsData = "";
                            loadMyItems(); 
                            String errorMsg = (response != null && response.contains(";")) ? response.split(";")[1] : "Không thể xóa sản phẩm này.";
                            showAlert(Alert.AlertType.ERROR, "Lỗi", errorMsg);
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                    Platform.runLater(() -> {
                        lastItemsData = "";
                        loadMyItems(); // Khôi phục giao diện nếu mất mạng
                        showAlert(Alert.AlertType.ERROR, "Lỗi kết nối", "Không thể kết nối tới Server để thực hiện lệnh xóa.");
                    });
                }
            }).start();
        }
    }

    // ==========================================
    // 5. ĐĂNG XUẤT
    // ==========================================
    @FXML
    void handleLogout(MouseEvent event) {
        try {
            if (autoUpdateTimeline != null) {
                autoUpdateTimeline.stop(); // Dừng bộ đếm khi đăng xuất
            }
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
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                 
                out.println("GET_BALANCE;" + UserSession.currentUser);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    String balance = response.split(";")[1];
                    
                    // Chỉ cập nhật giao diện nếu số dư có thay đổi
                    if (!balance.equals(lastBalanceData)) {
                        lastBalanceData = balance;
                        Platform.runLater(() -> lblSellerBalance.setText(balance + " VNĐ"));
                    }
                }
            } catch (Exception e) { /* Lỗi kết nối ngầm không cần báo ra UI */ }
        }).start();
    }


    // --- Hàm phụ trợ gửi lệnh lên Server ---
    private void sendFinanceRequest(String command, String amount) {
        try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            
            out.println(command + ";" + UserSession.currentUser + ";" + amount);
            String resp = in.readLine();
            if (resp != null && resp.startsWith("SUCCESS")) {
                showAlert(Alert.AlertType.INFORMATION, "Thành công", resp.split(";")[1]);
                lastBalanceData = ""; // Ép tải lại số dư
                loadSellerBalance(); 
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", resp.split(";")[1]);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // --- ĐIỀU HƯỚNG NẠP/RÚT QUA POPUP MỚI ---
    @FXML
    void handleRequestDeposit(ActionEvent event) {
        openFinancePopup("DEPOSIT");
    }

    @FXML
    void handleRequestWithdraw(ActionEvent event) {
        openFinancePopup("WITHDRAW");
    }

    private void openFinancePopup(String type) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/uet/auction/client/view/FinancePopup.fxml"));
            VBox popupContent = loader.load();
            popupContent.setMaxSize(500, 600);

            Label lblTitle = (Label) popupContent.lookup("#lblPopupTitle");
            Label lblCurrentBal = (Label) popupContent.lookup("#lblCurrentBalance");
            TextField txtAmount = (TextField) popupContent.lookup("#txtPopupAmount");
            ComboBox<String> cbMethod = (ComboBox<String>) popupContent.lookup("#cbPaymentMethod");
            Button btnConfirm = (Button) popupContent.lookup("#btnPopupConfirm");
            Button btnCancel = (Button) popupContent.lookup("#btnPopupCancel");

            lblTitle.setText(type.equals("DEPOSIT") ? "NẠP TIỀN VÀO VÍ" : "RÚT TIỀN KHỎI VÍ");
            lblCurrentBal.setText(lblSellerBalance != null ? lblSellerBalance.getText() : "0 VNĐ");
            
            cbMethod.setItems(FXCollections.observableArrayList("Ngân hàng", "Ví Momo", "Thẻ tín dụng"));
            cbMethod.getSelectionModel().selectFirst();

            // Tạo lớp nền mờ Dimmer
            StackPane dimmer = new StackPane();
            dimmer.setStyle("-fx-background-color: rgba(0, 0, 0, 0.75);");
            dimmer.getChildren().add(popupContent);

            rootStackPane.getChildren().add(dimmer);

            btnCancel.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));

            btnConfirm.setOnAction(e -> {
                String amountStr = txtAmount.getText().trim();
                if (!amountStr.isEmpty()) {
                    try {
                        Long.parseLong(amountStr); // Kiểm tra định dạng số
                        sendFinanceRequest(type.equals("DEPOSIT") ? "REQUEST_DEPOSIT" : "REQUEST_WITHDRAW", amountStr);
                        rootStackPane.getChildren().remove(dimmer);
                    } catch (NumberFormatException ex) {
                        txtAmount.setStyle("-fx-border-color: #ff4d4d; -fx-background-color: #1a0a0a;");
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}