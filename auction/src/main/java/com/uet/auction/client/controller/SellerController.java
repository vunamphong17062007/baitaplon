package com.uet.auction.client.controller;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.URL;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;

import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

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

    // --- DANH MỤC ---
    @FXML private VBox cardCatVehicle;
    @FXML private VBox cardCatElectronics;
    @FXML private VBox cardCatArt;
    @FXML private VBox cardCatAntique;
    @FXML private VBox cardCatOther;

    // --- LỊCH SỬ ---
    @FXML private VBox paneProductManagement;
    @FXML private VBox paneHistory;
    @FXML private Button btnNavProducts;
    @FXML private Button btnNavHistory;
    @FXML private Label lblTotalSessions;
    @FXML private Label lblSuccessSessions;
    @FXML private Label lblFailedSessions;
    @FXML private Label lblTotalRevenue;
    @FXML private Button btnFilterAll;
    @FXML private Button btnFilterSuccess;
    @FXML private Button btnFilterFailed;
    @FXML private TextField txtSearchHistory;
    @FXML private VBox vboxHistoryItems;

    private final String SERVER_IP = "192.168.1.8"; // Đổi thành IP LAN nếu chạy 2 máy
    private final int SERVER_PORT = 8080;
    private File selectedImageFile = null;
    private String lastBalanceData = "";
    private Timeline autoUpdateTimeline;
    private String lastItemsData = ""; // Biến bộ nhớ đệm để so sánh dữ liệu cũ và mới

    private List<String[]> allHistoryItems = new ArrayList<>();
    private String currentHistoryFilter = "ALL";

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
            showCustomAlert(false, "Thiếu thông tin", "Vui lòng nhập đầy đủ thông tin và chọn Danh mục!");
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
                    showCustomAlert(true, "Đăng thành công", "Sản phẩm đã lên sàn đấu giá!");

                    // Reset Form
                    txtProductName.clear(); txtStartPrice.clear(); txtDuration.clear();
                    txtDetail1.clear(); txtDetail2.clear();
                    cbCategory.getSelectionModel().clearSelection();
                    resetCategoryCards();
                    selectedImageFile = null;
                    paneUploadImage.getChildren().clear();
                    Label lblPrompt = new Label("☁ Kéo Thả Hình Ảnh Tại Đây");
                    lblPrompt.setStyle("-fx-text-fill: #b8b6d0; -fx-font-weight: bold; -fx-font-size: 12px;");
                    paneUploadImage.getChildren().add(lblPrompt);

                    lastItemsData = ""; // Ép làm mới danh sách
                    loadMyItems();
                } else {
                    showCustomAlert(false, "Thất bại", response.split(";")[1]);
                }
            }
        } catch (NumberFormatException e) {
            showCustomAlert(false, "Lỗi định dạng", "Giá tiền và thời lượng phải là số nguyên!");
        } catch (Exception e) {
            showCustomAlert(false, "Lỗi kết nối", "Không thể kết nối tới Server!");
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
        showCustomConfirm("Xác nhận xóa", "Bạn muốn xóa phiên đấu giá:\n\"" + name + "\"?", () -> {
            vboxMyItems.getChildren().remove(rowToRemove);
            new Thread(() -> {
                try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                    out.println("DELETE_PRODUCT;" + id);
                    String response = in.readLine();

                    Platform.runLater(() -> {
                        if (response != null && response.startsWith("SUCCESS")) {
                            lastItemsData = "";
                            showCustomAlert(true, "Đã xóa", "Sản phẩm đã được xóa khỏi hệ thống!");
                        } else {
                            lastItemsData = "";
                            loadMyItems();
                            String msg = (response != null && response.contains(";")) ? response.split(";")[1] : "Không thể xóa sản phẩm này.";
                            showCustomAlert(false, "Lỗi", msg);
                        }
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        lastItemsData = "";
                        loadMyItems();
                        showCustomAlert(false, "Lỗi kết nối", "Không thể kết nối tới Server để xóa sản phẩm.");
                    });
                }
            }).start();
        });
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

    @SuppressWarnings("unused")
    private void showAlert(Alert.AlertType type, String title, String content) {
        boolean ok = (type == Alert.AlertType.INFORMATION);
        showCustomAlert(ok, title, content);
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
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println(command + ";" + UserSession.currentUser + ";" + amount);
                String resp = in.readLine();
                Platform.runLater(() -> {
                    if (resp != null && resp.startsWith("SUCCESS")) {
                        showCustomAlert(true, "Thành công", resp.split(";")[1]);
                        lastBalanceData = "";
                        loadSellerBalance();
                    } else {
                        showCustomAlert(false, "Lỗi giao dịch", resp != null ? resp.split(";")[1] : "Không phản hồi từ Server");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showCustomAlert(false, "Lỗi kết nối", "Không thể kết nối tới Server!"));
            }
        }).start();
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

    // ==========================================
    // DANH MỤC: CHỌN BẰNG CARD
    // ==========================================
    @FXML
    void handleCategorySelect(javafx.scene.input.MouseEvent event) {
        VBox clicked = (VBox) event.getSource();
        String category = (String) clicked.getUserData();
        resetCategoryCards();
        clicked.setStyle("-fx-background-color: #1a0707; -fx-border-color: #D00000; -fx-border-width: 2px; -fx-padding: 10px; -fx-cursor: hand;");
        // Cập nhật label chữ trong card sang màu đỏ
        if (clicked.getChildren().size() > 1) {
            ((javafx.scene.control.Label) clicked.getChildren().get(1))
                .setStyle("-fx-text-fill: #D00000; -fx-font-weight: 900; -fx-font-size: 9px;");
        }
        cbCategory.getSelectionModel().select(category);
    }

    private void resetCategoryCards() {
        String base = "-fx-background-color: #151a32; -fx-border-color: black; -fx-border-width: 2px; -fx-padding: 10px; -fx-cursor: hand;";
        String lbl  = "-fx-text-fill: #b8b6d0; -fx-font-weight: 900; -fx-font-size: 9px;";
        for (VBox card : Arrays.asList(cardCatVehicle, cardCatElectronics, cardCatArt, cardCatAntique, cardCatOther)) {
            card.setStyle(base);
            if (card.getChildren().size() > 1)
                ((javafx.scene.control.Label) card.getChildren().get(1)).setStyle(lbl);
        }
    }

    // ==========================================
    // THÔNG BÁO TUỲ CHỈNH — khớp Neo-Brutalism
    // ==========================================
    private void showCustomAlert(boolean isSuccess, String title, String message) {
        // Màu header và thanh accent — chỉ dùng background, viền luôn là black
        String headerBg  = isSuccess ? "#4ade80" : "#D00000";
        String titleClr  = isSuccess ? "black"   : "white";
        String accentBar = isSuccess ? "#4ade80"  : "#D00000";
        String icon      = isSuccess ? "✔"        : "✘";

        // Popup container
        VBox popup = new VBox(0);
        popup.setMaxWidth(420);
        popup.setMaxHeight(Region.USE_PREF_SIZE);
        popup.setStyle(
            "-fx-background-color: #1a1a2e;" +
            "-fx-border-color: black;" +
            "-fx-border-width: 3px;" +
            "-fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 6, 6);"
        );

        // Header bar
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPrefHeight(70);
        header.setPadding(new javafx.geometry.Insets(0, 25, 0, 25));
        header.setStyle(
            "-fx-background-color: " + headerBg + ";" +
            "-fx-border-color: black;" +
            "-fx-border-width: 0 0 3px 0;"
        );
        Label lblIcon  = new Label(icon);
        lblIcon.setStyle("-fx-font-size: 26px; -fx-font-weight: 900; -fx-text-fill: " + titleClr + ";");
        Label lblTitle = new Label(title.toUpperCase());
        lblTitle.setStyle(
            "-fx-text-fill: " + titleClr + ";" +
            "-fx-font-weight: 900;" +
            "-fx-font-size: 20px;"
        );
        header.getChildren().addAll(lblIcon, lblTitle);

        // Body
        VBox body = new VBox(16);
        body.setPadding(new javafx.geometry.Insets(24));
        body.setStyle("-fx-background-color: #1a1a2e;");

        // Message card — black border, #191e36 nền, đúng palette
        VBox msgCard = new VBox(0);
        msgCard.setStyle(
            "-fx-background-color: #191e36;" +
            "-fx-border-color: black;" +
            "-fx-border-width: 3px;" +
            "-fx-padding: 16px;"
        );
        Label lblMsg = new Label(message);
        lblMsg.setWrapText(true);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        msgCard.getChildren().add(lblMsg);

        // OK button — dùng CSS class sẵn
        Button btnOk = new Button("ĐÓNG");
        btnOk.setMaxWidth(Double.MAX_VALUE);
        btnOk.setPrefHeight(50);
        btnOk.getStyleClass().add("neo-btn-dark");

        body.getChildren().addAll(msgCard, btnOk);

        // Thanh accent dưới cùng
        Region bar = new Region();
        bar.setPrefHeight(8);
        bar.setStyle("-fx-background-color: linear-gradient(to right, black, " + accentBar + ", black);");

        popup.getChildren().addAll(header, body, bar);

        // Overlay mờ
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        overlay.getChildren().add(popup);
        rootStackPane.getChildren().add(overlay);

        btnOk.setOnAction(e -> rootStackPane.getChildren().remove(overlay));
    }

    private void showCustomConfirm(String title, String message, Runnable onConfirm) {
        VBox popup = new VBox(0);
        popup.setMaxWidth(440);
        popup.setMaxHeight(Region.USE_PREF_SIZE);
        popup.setStyle(
            "-fx-background-color: #1a1a2e;" +
            "-fx-border-color: black;" +
            "-fx-border-width: 3px;" +
            "-fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 6, 6);"
        );

        // Header — đỏ + viền đen dưới
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPrefHeight(70);
        header.setPadding(new javafx.geometry.Insets(0, 25, 0, 25));
        header.setStyle(
            "-fx-background-color: #D00000;" +
            "-fx-border-color: black;" +
            "-fx-border-width: 0 0 3px 0;"
        );
        Label lblIcon  = new Label("!");
        lblIcon.setStyle("-fx-font-size: 28px; -fx-font-weight: 900; -fx-text-fill: white;");
        Label lblTitle = new Label(title.toUpperCase());
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 20px;");
        header.getChildren().addAll(lblIcon, lblTitle);

        // Body
        VBox body = new VBox(15);
        body.setPadding(new javafx.geometry.Insets(24));
        body.setStyle("-fx-background-color: #1a1a2e;");

        // Message card
        VBox msgCard = new VBox(0);
        msgCard.setStyle(
            "-fx-background-color: #191e36;" +
            "-fx-border-color: black;" +
            "-fx-border-width: 3px;" +
            "-fx-padding: 16px;"
        );
        Label lblMsg = new Label(message);
        lblMsg.setWrapText(true);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        msgCard.getChildren().add(lblMsg);

        // Cảnh báo nhỏ
        Label lblWarn = new Label("Hành động này không thể hoàn tác!");
        lblWarn.setStyle(
            "-fx-text-fill: #D00000;" +
            "-fx-font-size: 11px;" +
            "-fx-font-weight: 900;" +
            "-fx-font-style: italic;"
        );

        // Hàng nút
        HBox btnRow = new HBox(12);
        Button btnYes = new Button("XÁC NHẬN");
        btnYes.setMaxWidth(Double.MAX_VALUE);
        btnYes.setPrefHeight(50);
        btnYes.getStyleClass().add("neo-btn-red");
        HBox.setHgrow(btnYes, Priority.ALWAYS);

        Button btnNo = new Button("HỦY");
        btnNo.setMaxWidth(Double.MAX_VALUE);
        btnNo.setPrefHeight(50);
        btnNo.getStyleClass().add("neo-btn-dark");
        HBox.setHgrow(btnNo, Priority.ALWAYS);
        btnRow.getChildren().addAll(btnYes, btnNo);

        body.getChildren().addAll(msgCard, lblWarn, btnRow);

        // Thanh accent đỏ dưới cùng
        Region bar = new Region();
        bar.setPrefHeight(8);
        bar.setStyle("-fx-background-color: linear-gradient(to right, black, #D00000, black);");

        popup.getChildren().addAll(header, body, bar);

        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        overlay.getChildren().add(popup);
        rootStackPane.getChildren().add(overlay);

        btnYes.setOnAction(e -> { rootStackPane.getChildren().remove(overlay); onConfirm.run(); });
        btnNo.setOnAction(e  -> rootStackPane.getChildren().remove(overlay));
    }

    // ==========================================
    // ĐIỀU HƯỚNG: QUẢN LÝ SẢN PHẨM / LỊCH SỬ
    // ==========================================
    @FXML
    void handleShowProductManagement(ActionEvent event) {
        paneProductManagement.setVisible(true);
        paneProductManagement.setManaged(true);
        paneHistory.setVisible(false);
        paneHistory.setManaged(false);
        btnNavProducts.getStyleClass().setAll("neo-btn-red");
        btnNavHistory.getStyleClass().setAll("neo-btn-dark");
    }

    @FXML
    void handleShowHistory(ActionEvent event) {
        paneHistory.setVisible(true);
        paneHistory.setManaged(true);
        paneProductManagement.setVisible(false);
        paneProductManagement.setManaged(false);
        btnNavHistory.getStyleClass().setAll("neo-btn-red");
        btnNavProducts.getStyleClass().setAll("neo-btn-dark");
        currentHistoryFilter = "ALL";
        resetFilterButtons();
        loadHistory();
    }

    // ==========================================
    // LỊCH SỬ: TẢI DỮ LIỆU TỪ SERVER
    // ==========================================
    @FXML
    void handleRefreshHistory(ActionEvent event) {
        loadHistory();
    }

    private void loadHistory() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_HISTORY;" + UserSession.currentUser);
                String response = in.readLine();

                Platform.runLater(() -> {
                    allHistoryItems.clear();
                    if (response != null && response.startsWith("SUCCESS;")) {
                        String dataStr = response.length() > 8 ? response.substring(8) : "";
                        if (!dataStr.isEmpty()) {
                            for (String item : dataStr.split(";")) {
                                String[] info = item.split(",");
                                if (info.length >= 7) {
                                    allHistoryItems.add(info);
                                }
                            }
                        }
                    }
                    applyHistoryFilter();
                    updateHistoryStats();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    applyHistoryFilter();
                    updateHistoryStats();
                });
            }
        }).start();
    }

    private void updateHistoryStats() {
        int total = allHistoryItems.size();
        long success = allHistoryItems.stream()
            .filter(i -> "COMPLETED".equalsIgnoreCase(i[6]))
            .count();
        long failed = total - success;
        long revenue = allHistoryItems.stream()
            .filter(i -> "COMPLETED".equalsIgnoreCase(i[6]))
            .mapToLong(i -> { try { return Long.parseLong(i[4]); } catch (Exception e) { return 0; } })
            .sum();

        NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
        lblTotalSessions.setText(String.valueOf(total));
        lblSuccessSessions.setText(String.valueOf(success));
        lblFailedSessions.setText(String.valueOf(failed));
        lblTotalRevenue.setText(fmt.format(revenue) + " VNĐ");
    }

    private void applyHistoryFilter() {
        String keyword = txtSearchHistory != null ? txtSearchHistory.getText().trim().toLowerCase() : "";
        vboxHistoryItems.getChildren().clear();

        for (String[] info : allHistoryItems) {
            boolean matchFilter = currentHistoryFilter.equals("ALL")
                || (currentHistoryFilter.equals("SUCCESS") && "COMPLETED".equalsIgnoreCase(info[6]))
                || (currentHistoryFilter.equals("FAILED") && !"COMPLETED".equalsIgnoreCase(info[6]));
            boolean matchSearch = keyword.isEmpty() || info[1].toLowerCase().contains(keyword);
            if (matchFilter && matchSearch) {
                vboxHistoryItems.getChildren().add(createHistoryRow(info));
            }
        }

        if (vboxHistoryItems.getChildren().isEmpty()) {
            Label lblEmpty = new Label("Không có dữ liệu lịch sử.");
            lblEmpty.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 13px; -fx-padding: 30px;");
            vboxHistoryItems.getChildren().add(lblEmpty);
        }
    }

    private HBox createHistoryRow(String[] info) {
        // info: [0]=id, [1]=name, [2]=endTimeMs, [3]=startPrice, [4]=finalPrice, [5]=winner, [6]=status
        HBox row = new HBox(10.0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: transparent; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 14px 15px;");

        Label lblId = new Label("#" + info[0]);
        lblId.setPrefWidth(70);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        Label lblName = new Label(info[1]);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblDate = new Label(formatTimestamp(info[2]));
        lblDate.setPrefWidth(130);
        lblDate.setAlignment(Pos.CENTER);
        lblDate.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");

        NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

        Label lblStart = new Label(formatPrice(info[3], fmt));
        lblStart.setPrefWidth(110);
        lblStart.setAlignment(Pos.CENTER_RIGHT);
        lblStart.setStyle("-fx-text-fill: #aaa;");

        boolean isSuccess = "COMPLETED".equalsIgnoreCase(info[6]);

        Label lblFinal = new Label(isSuccess ? formatPrice(info[4], fmt) : "---");
        lblFinal.setPrefWidth(110);
        lblFinal.setAlignment(Pos.CENTER_RIGHT);
        lblFinal.setStyle(isSuccess ? "-fx-text-fill: #4ade80; -fx-font-weight: bold;" : "-fx-text-fill: #8c8c8c;");

        Label lblWinner = new Label(isSuccess ? info[5] : "---");
        lblWinner.setPrefWidth(120);
        lblWinner.setAlignment(Pos.CENTER);
        lblWinner.setStyle(isSuccess ? "-fx-text-fill: #ffb4a8; -fx-font-weight: bold;" : "-fx-text-fill: #8c8c8c;");

        Label lblResult = new Label(isSuccess ? "✔ THÀNH CÔNG" : "✘ THẤT BẠI");
        lblResult.setPrefWidth(100);
        lblResult.setAlignment(Pos.CENTER);
        lblResult.setStyle(isSuccess
            ? "-fx-text-fill: #4ade80; -fx-font-weight: 900; -fx-font-size: 10px;"
            : "-fx-text-fill: #D00000; -fx-font-weight: 900; -fx-font-size: 10px;");

        row.getChildren().addAll(lblId, lblName, lblDate, lblStart, lblFinal, lblWinner, lblResult);
        return row;
    }

    // ==========================================
    // LỊCH SỬ: BỘ LỌC VÀ TÌM KIẾM
    // ==========================================
    @FXML
    void handleFilterAll(ActionEvent event) {
        currentHistoryFilter = "ALL";
        btnFilterAll.getStyleClass().setAll("neo-btn-red");
        btnFilterSuccess.getStyleClass().setAll("neo-btn-dark");
        btnFilterFailed.getStyleClass().setAll("neo-btn-dark");
        applyHistoryFilter();
    }

    @FXML
    void handleFilterSuccess(ActionEvent event) {
        currentHistoryFilter = "SUCCESS";
        btnFilterAll.getStyleClass().setAll("neo-btn-dark");
        btnFilterSuccess.getStyleClass().setAll("neo-btn-red");
        btnFilterFailed.getStyleClass().setAll("neo-btn-dark");
        applyHistoryFilter();
    }

    @FXML
    void handleFilterFailed(ActionEvent event) {
        currentHistoryFilter = "FAILED";
        btnFilterAll.getStyleClass().setAll("neo-btn-dark");
        btnFilterSuccess.getStyleClass().setAll("neo-btn-dark");
        btnFilterFailed.getStyleClass().setAll("neo-btn-red");
        applyHistoryFilter();
    }

    @FXML
    void handleSearchHistory(KeyEvent event) {
        applyHistoryFilter();
    }

    private void resetFilterButtons() {
        if (btnFilterAll != null) {
            btnFilterAll.getStyleClass().setAll("neo-btn-red");
            btnFilterSuccess.getStyleClass().setAll("neo-btn-dark");
            btnFilterFailed.getStyleClass().setAll("neo-btn-dark");
        }
    }

    // ==========================================
    // HELPER: ĐỊNH DẠNG GIÁ VÀ THỜI GIAN
    // ==========================================
    private String formatPrice(String raw, NumberFormat fmt) {
        try { return fmt.format(Long.parseLong(raw)) + "đ"; } catch (Exception e) { return raw + "đ"; }
    }

    private String formatTimestamp(String msStr) {
        try {
            long ms = Long.parseLong(msStr);
            return new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date(ms));
        } catch (Exception e) { return msStr; }
    }

    private void openFinancePopup(String type) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/uet/auction/client/view/FinancePopup.fxml"));
            VBox popupContent = loader.load();
            popupContent.setMaxSize(540, 700);

            Label lblTitle      = (Label)     popupContent.lookup("#lblPopupTitle");
            Label lblCurrentBal = (Label)     popupContent.lookup("#lblCurrentBalance");
            TextField txtAmount = (TextField) popupContent.lookup("#txtPopupAmount");
            Button btnConfirm   = (Button)    popupContent.lookup("#btnPopupConfirm");
            Button btnCancel    = (Button)    popupContent.lookup("#btnPopupCancel");
            Label lblSelMethod  = (Label)     popupContent.lookup("#lblSelectedMethod");

            lblTitle.setText(type.equals("DEPOSIT") ? "NẠP TIỀN VÀO VÍ" : "RÚT TIỀN KHỎI VÍ");
            lblCurrentBal.setText(lblSellerBalance != null ? lblSellerBalance.getText() : "0 VNĐ");

            // Gắn sự kiện chọn phương thức thanh toán
            String sel  = "-fx-background-color: #1a0707; -fx-border-color: #D00000; -fx-border-width: 3px; -fx-padding: 16px; -fx-cursor: hand;";
            String norm = "-fx-background-color: #191e36; -fx-border-color: black; -fx-border-width: 3px; -fx-padding: 16px; -fx-cursor: hand;";
            List<VBox> payCards = Arrays.asList(
                (VBox) popupContent.lookup("#cardBank"),
                (VBox) popupContent.lookup("#cardMomo"),
                (VBox) popupContent.lookup("#cardCredit"),
                (VBox) popupContent.lookup("#cardVNPay")
            );
            for (VBox card : payCards) {
                card.setOnMouseClicked(e -> {
                    payCards.forEach(c -> c.setStyle(norm));
                    card.setStyle(sel);
                    Label nameLbl = (Label) card.getChildren().get(1);
                    if (lblSelMethod != null) lblSelMethod.setText(nameLbl.getText());
                });
            }

            StackPane dimmer = new StackPane();
            dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.8);");
            dimmer.getChildren().add(popupContent);
            rootStackPane.getChildren().add(dimmer);

            btnCancel.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));

            btnConfirm.setOnAction(e -> {
                String amountStr = txtAmount.getText().trim();
                if (!amountStr.isEmpty()) {
                    try {
                        Long.parseLong(amountStr);
                        rootStackPane.getChildren().remove(dimmer);
                        sendFinanceRequest(type.equals("DEPOSIT") ? "REQUEST_DEPOSIT" : "REQUEST_WITHDRAW", amountStr);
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