package com.uet.auction.client.controller;

import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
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
import javafx.scene.layout.Region;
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
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class SellerController implements Initializable {

    // --- PANEL SẢN PHẨM ---
    @FXML private Button btnCatVehicle;
    @FXML private Button btnCatElec;
    @FXML private Button btnCatArt;
    @FXML private Button btnCatAntique;
    @FXML private Button btnCatGeneral;
    @FXML private Label lblSelectedCategory;
    @FXML private StackPane rootStackPane;
    private String selectedCategoryCode = null;
    private String selectedCategoryName = null;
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

    // --- ĐIỀU HƯỚNG PANEL ---
    @FXML private VBox mainContentPane;
    @FXML private VBox historyPane;
    @FXML private VBox statsPane;
    @FXML private VBox sellerChatPane;
    @FXML private Button btnNavProducts;
    @FXML private Button btnNavHistory;
    @FXML private Button btnNavStats;
    @FXML private Button btnNavChat;
    @FXML private VBox vboxSellerChatMessages;
    @FXML private javafx.scene.control.ScrollPane sellerChatScrollPane;
    @FXML private javafx.scene.control.TextField txtSellerChatInput;

    // --- PANEL THỐNG KÊ DOANH THU ---
    @FXML private Label lblStatTotalRevenue;
    @FXML private Label lblStatSoldCount;
    @FXML private Label lblStatSuccessRate;
    @FXML private Label lblStatRateDetail;
    @FXML private Label lblStatAvgPrice;
    @FXML private VBox vboxTopItems;
    @FXML private VBox vboxRevenueChart;
    @FXML private VBox vboxPriceRange;

    // --- PANEL LỊCH SỬ ---
    @FXML private Label lblSuccessCount;
    @FXML private Label lblFailCount;
    @FXML private Label lblTotalRevenue;
    @FXML private VBox vboxHistory;
    @FXML private Button btnFilterAll;
    @FXML private Button btnFilterSuccess;
    @FXML private Button btnFilterFail;

    private String cachedHistoryData = "";

    private final String SERVER_IP = com.uet.auction.client.ServerConfig.IP;
    private final int SERVER_PORT = com.uet.auction.client.ServerConfig.PORT;
    private File selectedImageFile = null;
    private String lastBalanceData = "";
    private Timeline autoUpdateTimeline;
    private Timeline chatRefreshTimer;
    private String lastItemsData = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Ẩn các panel phụ khi khởi động (phải set bằng code, không phải FXML)
        historyPane.setVisible(false);
        historyPane.setManaged(false);
        statsPane.setVisible(false);
        statsPane.setManaged(false);

        if (UserSession.currentUser != null && !UserSession.currentUser.isEmpty()) {
            lblSellerName.setText(UserSession.currentUser.toUpperCase());
        }
        // Tự động tải danh sách sản phẩm khi vừa vào trang
        loadMyItems();
        autoUpdateTimeline = new Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2), e -> {
                    loadMyItems();
                    loadSellerBalance();
                }));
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
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"));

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

        if (name.isEmpty() || price.isEmpty() || duration.isEmpty() || selectedCategoryCode == null) {
            showToast("Vui lòng nhập đủ thông tin và chọn Danh mục!", true);
            return;
        }

        try {
            long startPrice = Long.parseLong(price);
            if (startPrice <= 0) { showToast("Giá khởi điểm phải lớn hơn 0!", true); return; }
            int hours = Integer.parseInt(duration);
            if (hours <= 0) { showToast("Thời gian đấu giá phải lớn hơn 0 giờ!", true); return; }
            String imageName = (selectedImageFile != null) ? selectedImageFile.getName() : "NONE";

            String categoryCode = selectedCategoryCode;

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
                out.println("ADD_PRODUCT;" + categoryCode + ";" + name + ";" + startPrice + ";" + hours + ";"
                        + UserSession.currentUser + ";" + imageName + ";" + specificDetails);

                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    // Lấy ID sản phẩm vừa được Server tạo
                    int newProductId = Integer.parseInt(response.split(";")[1]);

                    // NẾU CÓ CHỌN ẢNH -> MỞ MỘT KẾT NỐI MỚI TOANH ĐỂ UPLOAD
                    if (selectedImageFile != null) {
                        try (Socket imgSocket = new Socket(SERVER_IP, SERVER_PORT); // 🔴 TẠO SOCKET MỚI
                                PrintWriter imgOut = new PrintWriter(imgSocket.getOutputStream(), true);
                                BufferedReader imgIn = new BufferedReader(
                                        new InputStreamReader(imgSocket.getInputStream()))) {

                            // Đọc và mã hóa ảnh
                            byte[] fileBytes = java.nio.file.Files.readAllBytes(selectedImageFile.toPath());
                            String base64Image = java.util.Base64.getEncoder().encodeToString(fileBytes);

                            // Gửi lệnh lên Server qua Socket mới
                            imgOut.println("UPLOAD_IMAGE;" + newProductId + ";" + selectedImageFile.getName() + ";"
                                    + base64Image);
                            String uploadResponse = imgIn.readLine();

                            if (uploadResponse == null || !uploadResponse.startsWith("SUCCESS")) {
                                System.out.println("⚠ Server báo lỗi khi lưu ảnh: " + uploadResponse);
                            }
                        } catch (Exception ex) {
                            System.out.println("⚠ Lỗi mạng khi gửi file ảnh: " + ex.getMessage());
                        }
                    }

                    // Hiển thị popup kết quả
                    showPostResult(true, name);

                    // Reset Form
                    txtProductName.clear();
                    txtStartPrice.clear();
                    txtDuration.clear();
                    txtDetail1.clear();
                    txtDetail2.clear();
                    selectedCategoryCode = null;
                    selectedCategoryName = null;
                    if (lblSelectedCategory != null) lblSelectedCategory.setText("❗ Chưa chọn danh mục");
                    resetCatButtons();
                    selectedImageFile = null;
                    paneUploadImage.getChildren().clear();
                    Label lblPrompt = new Label("☁ Kéo Thả Hình Ảnh Tại Đây");
                    lblPrompt.setStyle("-fx-text-fill: #b8b6d0; -fx-font-weight: bold; -fx-font-size: 12px;");
                    paneUploadImage.getChildren().add(lblPrompt);

                    lastItemsData = ""; // Ép làm mới danh sách
                    loadMyItems();
                } else {
                    String errMsg = (response != null && response.contains(";")) ? response.split(";")[1] : "Lỗi không xác định";
                    showToast("Đăng thất bại: " + errMsg, true);
                }
            }
        } catch (NumberFormatException e) {
            showToast("Giá tiền và thời gian phải là số nguyên dương!", true);
        } catch (Exception e) {
            showToast("Không thể kết nối Server!", true);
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
                            // Do thanh tiêu đề (Header) đã được chuyển ra ngoài file FXML nên không cần
                            // chừa lại index 0 nữa.
                            vboxMyItems.getChildren().clear();

                            if (dataStr.isEmpty())
                                return;

                            String[] items = dataStr.split(";");
                            for (String item : items) {
                                String[] info = item.split(",");
                                if (info.length >= 7) {
                                    // 🔴 ĐÃ SỬA: Gọi thẳng hàm, không truyền HBox ảo vào nữa
                                    HBox row = createItemRow(info[0], info[1], info[2], info[3], info[4], info[5],
                                            info[6]);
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
    private HBox createItemRow(String id, String name, String endTimeMsStr, String startPrice, String currentPrice,
            String bidder, String status) {

        HBox row = new HBox(10.0);
        row.setStyle(
                "-fx-background-color: transparent; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 15px;");
        row.setAlignment(Pos.CENTER_LEFT);

        // ... (Các đoạn code tạo Label CỘT MÃ, CỘT TÊN, CÒN LẠI, GIÁ... bạn giữ nguyên
        // nhé) ...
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

        if (status.equals("PENDING")) {
            lblTime.setText("⏳ CHỜ");
            lblTime.setStyle("-fx-text-fill: #ffd700; -fx-font-weight: bold; -fx-font-size: 11px;");
            lblStatus.setText("🟡 CHỜ DUYỆT");
            lblStatus.setStyle("-fx-text-fill: #ffd700; -fx-font-weight: bold; -fx-font-size: 10px;");
        } else if (status.equals("ENDING_REQUESTED")) {
            lblStatus.setText("🟠 CHỜ KẾT THÚC");
            lblStatus.setStyle("-fx-text-fill: #fb923c; -fx-font-weight: bold; -fx-font-size: 10px;");
            try {
                long endTimeMs = Long.parseLong(endTimeMsStr);
                Timeline countdown = new Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                    long rem = endTimeMs - System.currentTimeMillis();
                    if (rem <= 0) { lblTime.setText("HẾT GIỜ"); return; }
                    lblTime.setText(String.format("%02d:%02d:%02d", rem/3600000, (rem%3600000)/60000, (rem%60000)/1000));
                }));
                countdown.setCycleCount(Timeline.INDEFINITE);
                countdown.play();
            } catch (Exception ex) { lblTime.setText("--:--:--"); }
        } else {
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
        }

        // 8. CỘT THAO TÁC
        HBox actionBox = new HBox(5);
        actionBox.setAlignment(Pos.CENTER);
        actionBox.setPrefWidth(175);

        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px; -fx-cursor: hand;");
        btnView.setOnAction(e -> showItemDetails(id, name, startPrice, currentPrice, bidder));
        actionBox.getChildren().add(btnView);

        if (status.equals("ACTIVE")) {
            Button btnEnd = new Button("⏹ KẾT THÚC");
            btnEnd.setStyle("-fx-background-color: #fb923c; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px; -fx-cursor: hand;");
            btnEnd.setOnAction(e -> showEndAuctionConfirm(id, name));
            actionBox.getChildren().add(btnEnd);
        }

        row.getChildren().addAll(lblId, lblName, lblTime, lblStart, lblCurrent, lblBidder, lblStatus, actionBox);
        return row;
    }

    // ==========================================
    // 4. XỬ LÝ CHI TIẾT & XÓA SẢN PHẨM
    // ==========================================
    private void showItemDetails(String id, String name, String startPrice, String currentPrice, String bidder) {
        new Thread(() -> {
            String categoryCode = "GENERAL";
            String specificDetails = "";
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_PRODUCT_DETAIL;" + id);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    String data = response.substring(8);
                    String[] fields = data.split("#", -1);
                    if (fields.length >= 6) {
                        categoryCode = fields[2];
                        specificDetails = fields[3];
                    }
                }
            } catch (Exception e) { /* lỗi kết nối ngầm */ }
            final String finalCode = categoryCode;
            final String finalDetails = specificDetails;
            Platform.runLater(() -> buildProductDetailPopup(id, name, finalCode, finalDetails, startPrice, currentPrice));
        }).start();
    }

    private String getCategoryDisplayName(String code) {
        if (code == null) return "Không rõ";
        switch (code.trim()) {
            case "VEHICLE":     return "🚗 Xe cộ";
            case "ELECTRONICS": return "📱 Điện tử";
            case "ART":         return "🎨 Mỹ thuật";
            case "ANTIQUE":     return "🏺 Đồ cổ";
            case "GENERAL":     return "📦 Khác";
            default:            return code;
        }
    }

    private String[] getCategoryDetailLabels(String code) {
        if (code == null) return new String[]{"THÔNG TIN 1", "THÔNG TIN 2"};
        switch (code.trim()) {
            case "VEHICLE":     return new String[]{"ĐỘNG CƠ", "SỐ KM ĐÃ ĐI"};
            case "ELECTRONICS": return new String[]{"HÃNG SẢN XUẤT", "BẢO HÀNH (Tháng)"};
            case "ART":         return new String[]{"TÊN HỌA SĨ / TÁC GIẢ", "NĂM SÁNG TÁC"};
            case "ANTIQUE":     return new String[]{"THỜI KỲ / TRIỀU ĐẠI", "CHẤT LIỆU"};
            default:            return new String[]{"MÔ TẢ NGẮN", "TÌNH TRẠNG"};
        }
    }

    private void buildProductDetailPopup(String id, String name, String categoryCode, String specificDetails,
                                          String startPrice, String currentPrice) {
        String[] detailParts = specificDetails.split("\\|", -1);
        String detail1 = (detailParts.length > 0 && !detailParts[0].isEmpty()) ? detailParts[0] : "---";
        String detail2 = (detailParts.length > 1 && !detailParts[1].isEmpty()) ? detailParts[1] : "---";
        String[] detailLabels = getCategoryDetailLabels(categoryCode);

        String startFormatted = formatPrice(startPrice);
        String currentFormatted = formatPrice(currentPrice);
        String categoryDisplay = getCategoryDisplayName(categoryCode);

        // Root popup — giới hạn kích thước để không bị StackPane kéo căng
        VBox popup = new VBox(0);
        popup.setMaxWidth(520);
        popup.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle(
            "-fx-background-color: #0a1130;" +
            "-fx-border-color: black; -fx-border-width: 3px;" +
            "-fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 8, 8);");

        // Header đỏ
        VBox header = new VBox(6);
        header.setStyle(
            "-fx-background-color: #D00000;" +
            "-fx-border-color: black; -fx-border-width: 0 0 3px 0;" +
            "-fx-padding: 22px 28px;");
        Label lblTag = new Label("THÔNG TIN SẢN PHẨM");
        lblTag.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblId = new Label("MÃ SẢN PHẨM  #" + id);
        lblId.setStyle("-fx-text-fill: white; -fx-font-size: 26px; -fx-font-weight: 900;");
        header.getChildren().addAll(lblTag, lblId);

        // Body — danh sách trường thông tin
        VBox body = new VBox(0);
        body.getChildren().addAll(
            createDetailRow("TÊN SẢN PHẨM",    name,             "#0d1228", "white"),
            createDetailRow("LOẠI SẢN PHẨM",   categoryDisplay,  "#0a1130", "#ffb4a8"),
            createDetailRow(detailLabels[0],    detail1,          "#0d1228", "#b8b6d0"),
            createDetailRow(detailLabels[1],    detail2,          "#0a1130", "#b8b6d0"),
            createDetailRow("GIÁ KHỞI ĐIỂM",   startFormatted,   "#0d1228", "#8c8c8c"),
            createDetailRow("GIÁ HIỆN TẠI",    currentFormatted, "#0a1130", "#4ade80")
        );

        // Footer
        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setStyle(
            "-fx-background-color: #070c24;" +
            "-fx-border-color: black; -fx-border-width: 3px 0 0 0;" +
            "-fx-padding: 18px 28px;");
        Button btnClose = new Button("ĐÓNG");
        btnClose.setStyle(
            "-fx-background-color: #D00000; -fx-text-fill: white;" +
            "-fx-font-weight: 900; -fx-font-size: 12px;" +
            "-fx-border-color: black; -fx-border-width: 3px;" +
            "-fx-padding: 10px 40px; -fx-cursor: hand;" +
            "-fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 3, 3);");
        footer.getChildren().add(btnClose);

        popup.getChildren().addAll(header, body, footer);

        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        btnClose.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));
        dimmer.setOnMouseClicked(e -> { if (e.getTarget() == dimmer) rootStackPane.getChildren().remove(dimmer); });
        rootStackPane.getChildren().add(dimmer);
    }

    private HBox createDetailRow(String label, String value, String bgColor, String valueColor) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle(
            "-fx-background-color: " + bgColor + ";" +
            "-fx-border-color: #1a1a2e; -fx-border-width: 0 0 1px 0;" +
            "-fx-padding: 16px 28px;");

        Label lblKey = new Label(label);
        lblKey.setPrefWidth(155);
        lblKey.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");

        Label lblVal = new Label(value);
        lblVal.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblVal, Priority.ALWAYS);
        lblVal.setWrapText(true);
        lblVal.setStyle("-fx-text-fill: " + valueColor + "; -fx-font-weight: bold; -fx-font-size: 13px;");

        row.getChildren().addAll(lblKey, lblVal);
        return row;
    }

    private String formatPrice(String raw) {
        try {
            long val = Long.parseLong(raw.trim());
            return String.format("%,d đ", val).replace(",", ".");
        } catch (Exception e) {
            return raw + " đ";
        }
    }

    // ==========================================
    // YÊU CẦU KẾT THÚC PHIÊN
    // ==========================================
    private void showEndAuctionConfirm(String id, String name) {
        VBox popup = new VBox(0);
        popup.setMaxSize(440, javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black; -fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: #7c2d12; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 22px;");
        Label lblIcon = new Label("⏹");
        lblIcon.setStyle("-fx-font-size: 40px;");
        Label lblTitle = new Label("YÊU CẦU KẾT THÚC PHIÊN");
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 17px; -fx-font-weight: 900;");
        header.getChildren().addAll(lblIcon, lblTitle);

        VBox body = new VBox(12);
        body.setAlignment(Pos.CENTER);
        body.setStyle("-fx-padding: 25px 28px;");
        Label lblName = new Label("\"" + name + "\"");
        lblName.setStyle("-fx-text-fill: #fb923c; -fx-font-size: 14px; -fx-font-weight: 900;");
        lblName.setWrapText(true); lblName.setAlignment(Pos.CENTER); lblName.setMaxWidth(Double.MAX_VALUE);
        Label lblInfo = new Label("Yêu cầu sẽ gửi đến Admin để phê duyệt.\nBidder cao nhất hiện tại sẽ giành chiến thắng nếu được duyệt.");
        lblInfo.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px; -fx-font-style: italic;");
        lblInfo.setWrapText(true); lblInfo.setAlignment(Pos.CENTER); lblInfo.setMaxWidth(Double.MAX_VALUE);

        HBox btnRow = new HBox(12);
        btnRow.setAlignment(Pos.CENTER);
        Button btnConfirm = new Button("📤  GỬI YÊU CẦU");
        btnConfirm.setStyle("-fx-background-color: #fb923c; -fx-text-fill: white; -fx-font-weight: 900;" +
                            "-fx-font-size: 12px; -fx-border-color: black; -fx-border-width: 3px;" +
                            "-fx-padding: 10 22; -fx-cursor: hand;");
        Button btnCancel = new Button("✕  HỦY");
        btnCancel.setStyle("-fx-background-color: #232941; -fx-text-fill: white; -fx-font-weight: 900;" +
                           "-fx-font-size: 12px; -fx-border-color: black; -fx-border-width: 3px;" +
                           "-fx-padding: 10 22; -fx-cursor: hand;");
        btnRow.getChildren().addAll(btnConfirm, btnCancel);
        body.getChildren().addAll(lblName, lblInfo, btnRow);

        javafx.scene.layout.Region bar = new javafx.scene.layout.Region();
        bar.setPrefHeight(7);
        bar.setStyle("-fx-background-color: linear-gradient(to right, black, #fb923c, black);");
        popup.getChildren().addAll(header, body, bar);

        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        rootStackPane.getChildren().add(dimmer);

        btnCancel.setOnAction(ev -> rootStackPane.getChildren().remove(dimmer));
        dimmer.setOnMouseClicked(ev -> { if (ev.getTarget() == dimmer) rootStackPane.getChildren().remove(dimmer); });
        btnConfirm.setOnAction(ev -> {
            rootStackPane.getChildren().remove(dimmer);
            sendEndAuctionRequest(id, name);
        });
    }

    private void sendEndAuctionRequest(String id, String name) {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("REQUEST_END_AUCTION;" + id + ";" + UserSession.currentUser);
                String response = in.readLine();
                boolean ok = response != null && response.startsWith("SUCCESS");
                String msg = ok ? response.split(";")[1] : "Không thể gửi yêu cầu.";
                Platform.runLater(() -> {
                    showEndRequestResult(ok, msg);
                    if (ok) { lastItemsData = ""; loadMyItems(); }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showEndRequestResult(false, "Không thể kết nối máy chủ."));
            }
        }).start();
    }

    private void showEndRequestResult(boolean success, String message) {
        String accentColor = success ? "#fb923c" : "#D00000";
        String headerBg    = success ? "#431407" : "#2d0505";
        String iconText    = success ? "📤" : "✕";
        String titleText   = success ? "YÊU CẦU ĐÃ GỬI" : "GỬI THẤT BẠI";

        VBox popup = new VBox(0);
        popup.setMaxSize(400, javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black; -fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 8, 8);");

        // Header
        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: " + headerBg + "; -fx-border-color: black;" +
                        "-fx-border-width: 0 0 3px 0; -fx-padding: 22px;");
        Label lblIcon = new Label(iconText);
        lblIcon.setStyle("-fx-font-size: 42px;");
        Label lblTag = new Label(titleText);
        lblTag.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " +
                        (success ? "black" : "white") +
                        "; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 3 14;");
        header.getChildren().addAll(lblIcon, lblTag);

        // Body
        VBox body = new VBox(0);
        body.setAlignment(Pos.CENTER);
        body.setStyle("-fx-padding: 22px 28px;");
        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;");
        lblMsg.setWrapText(true);
        lblMsg.setAlignment(Pos.CENTER);
        lblMsg.setMaxWidth(Double.MAX_VALUE);
        if (success) {
            Label lblSub = new Label("Admin sẽ xem xét và phê duyệt sớm nhất.");
            lblSub.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px; -fx-font-style: italic;");
            lblSub.setAlignment(Pos.CENTER);
            lblSub.setMaxWidth(Double.MAX_VALUE);
            body.getChildren().addAll(lblMsg, lblSub);
        } else {
            body.getChildren().add(lblMsg);
        }

        // Footer
        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black;" +
                        "-fx-border-width: 3px 0 0 0; -fx-padding: 14px;");
        Button btnClose = new Button("✔  ĐÃ HIỂU");
        btnClose.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " +
                          (success ? "black" : "white") +
                          "; -fx-font-weight: 900; -fx-font-size: 13px;" +
                          "-fx-border-color: black; -fx-border-width: 3px;" +
                          "-fx-padding: 10 40; -fx-cursor: hand;");
        footer.getChildren().add(btnClose);

        javafx.scene.layout.Region bar = new javafx.scene.layout.Region();
        bar.setPrefHeight(7);
        bar.setStyle("-fx-background-color: linear-gradient(to right, black, " + accentColor + ", black);");

        popup.getChildren().addAll(header, body, footer, bar);

        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.75);");
        rootStackPane.getChildren().add(dimmer);

        btnClose.setOnAction(ev -> rootStackPane.getChildren().remove(dimmer));

        Timeline autoClose = new Timeline(
            new KeyFrame(javafx.util.Duration.seconds(5),
                ev -> rootStackPane.getChildren().remove(dimmer)));
        autoClose.play();
    }

    // ==========================================
    // CHAT HỖ TRỢ
    // ==========================================
    @FXML
    void handleOpenChat(ActionEvent event) {
        hideAllPanels();
        if (sellerChatPane != null) { sellerChatPane.setVisible(true); sellerChatPane.setManaged(true); }
        setNavActive(btnNavChat, btnNavProducts, btnNavHistory, btnNavStats);
        chatRefreshTimer = new Timeline(new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(3), ev -> loadSellerChatMessages()));
        chatRefreshTimer.setCycleCount(Timeline.INDEFINITE);
        chatRefreshTimer.play();
        loadSellerChatMessages();
    }

    private void loadSellerChatMessages() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_MESSAGES;" + UserSession.currentUser);
                String response = in.readLine();
                Platform.runLater(() -> {
                    if (vboxSellerChatMessages == null) return;
                    vboxSellerChatMessages.getChildren().clear();
                    if (response != null && response.startsWith("SUCCESS;")) {
                        String data = response.substring(8);
                        if (!data.isEmpty()) {
                            for (String entry : data.split(";")) {
                                if (entry.trim().isEmpty()) continue;
                                String[] p = entry.split("\\|", 3);
                                if (p.length < 3) continue;
                                boolean isMe = !p[0].equals("ADMIN");
                                vboxSellerChatMessages.getChildren().add(
                                        buildSellerChatBubble(isMe ? "Bạn" : "ADMIN", p[1], p[2], isMe));
                            }
                        }
                        if (vboxSellerChatMessages.getChildren().isEmpty()) {
                            Label lbl = new Label("Chưa có tin nhắn. Hãy gửi câu hỏi!");
                            lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-font-style: italic;");
                            vboxSellerChatMessages.getChildren().add(lbl);
                        }
                    }
                    if (sellerChatScrollPane != null) sellerChatScrollPane.setVvalue(1.0);
                });
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    @FXML void handleSendSellerMessage(ActionEvent event) {
        if (txtSellerChatInput == null) return;
        String msg = txtSellerChatInput.getText().trim();
        if (msg.isEmpty()) return;
        txtSellerChatInput.clear();
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("SEND_MESSAGE;" + UserSession.currentUser + ";" + msg);
                in.readLine();
                Platform.runLater(this::loadSellerChatMessages);
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    @FXML void handleSellerChatQuick1(ActionEvent e) { if (txtSellerChatInput != null) txtSellerChatInput.setText("Sản phẩm chưa được Admin duyệt"); }
    @FXML void handleSellerChatQuick2(ActionEvent e) { if (txtSellerChatInput != null) txtSellerChatInput.setText("Yêu cầu rút tiền chưa xử lý"); }
    @FXML void handleSellerChatQuick3(ActionEvent e) { if (txtSellerChatInput != null) txtSellerChatInput.setText("Bidder không hợp lệ trong phiên"); }
    @FXML void handleSellerChatQuick4(ActionEvent e) { if (txtSellerChatInput != null) txtSellerChatInput.setText("Cần chỉnh sửa thông tin sản phẩm"); }
    @FXML void handleSellerChatQuick5(ActionEvent e) { if (txtSellerChatInput != null) txtSellerChatInput.setText("Có lỗi kỹ thuật khi đăng sản phẩm"); }

    private void buildSellerChatOverlay(String[] quickMessages) {
        VBox popup = new VBox(0);
        popup.setPrefSize(560, 640);
        popup.setMaxSize(560, 640);
        popup.setStyle("-fx-background-color: #03071E; -fx-border-color: black; -fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        // Header — giống admin
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 14px 20px;");
        Label lblIcon = new Label("👤"); lblIcon.setStyle("-fx-font-size: 20px;");
        VBox titleBox = new VBox(2);
        HBox.setHgrow(titleBox, Priority.ALWAYS);
        Label lblTitle = new Label("HỘI THOẠI VỚI ADMIN");
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: 900;");
        Label lblOnline = new Label("● ADMIN TRỰC TUYẾN");
        lblOnline.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 10px; -fx-font-weight: bold;");
        titleBox.getChildren().addAll(lblTitle, lblOnline);
        Button btnClose = new Button("✕");
        btnClose.setStyle("-fx-background-color: transparent; -fx-text-fill: #8c8c8c;" +
                          "-fx-font-size: 18px; -fx-cursor: hand; -fx-border-color: transparent; -fx-font-weight: 900;");
        header.getChildren().addAll(lblIcon, titleBox, btnClose);

        // Messages area — nền #03071E
        VBox msgBox = new VBox(10);
        msgBox.setStyle("-fx-padding: 15px;");
        javafx.scene.control.ScrollPane scrollPane = new javafx.scene.control.ScrollPane(msgBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #03071E; -fx-background-color: #03071E; -fx-border-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        // Quick chips — giống admin
        javafx.scene.control.ScrollPane quickScroll = new javafx.scene.control.ScrollPane();
        quickScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        quickScroll.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        quickScroll.setFitToHeight(true);
        quickScroll.setStyle("-fx-background: #1a1a2e; -fx-background-color: #1a1a2e;" +
                             "-fx-border-color: black; -fx-border-width: 1px 0 1px 0;");
        HBox quickBox = new HBox(8);
        quickBox.setAlignment(Pos.CENTER_LEFT);
        quickBox.setStyle("-fx-padding: 8px 12px;");
        for (String qm : quickMessages) {
            Button chip = new Button(qm);
            chip.setStyle("-fx-background-color: #232941; -fx-text-fill: #b8b6d0; -fx-font-size: 10px;" +
                          "-fx-border-color: #444; -fx-border-width: 2px; -fx-padding: 5 10;" +
                          "-fx-cursor: hand; -fx-effect: dropshadow(one-pass-box,black,0,0.5,2,2);");
            quickBox.getChildren().add(chip);
        }
        quickScroll.setContent(quickBox);
        quickScroll.setPrefHeight(46);

        // Input row — giống admin
        HBox inputRow = new HBox(10);
        inputRow.setStyle("-fx-background-color: #1a1a2e; -fx-padding: 12px 15px;" +
                          "-fx-border-color: black; -fx-border-width: 3px 0 0 0;");
        inputRow.setAlignment(Pos.CENTER);
        javafx.scene.control.TextField txtInput = new javafx.scene.control.TextField();
        txtInput.setPromptText("Nhập tin nhắn...");
        txtInput.setStyle("-fx-background-color: #03071E; -fx-text-fill: white; -fx-border-color: #444;" +
                          "-fx-border-width: 2px; -fx-padding: 10px; -fx-font-size: 13px;");
        HBox.setHgrow(txtInput, Priority.ALWAYS);
        Button btnSend = new Button("GỬI ▶");
        btnSend.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900;" +
                         "-fx-font-size: 13px; -fx-border-color: black; -fx-border-width: 3px;" +
                         "-fx-padding: 10 22; -fx-cursor: hand;");
        inputRow.getChildren().addAll(txtInput, btnSend);

        for (javafx.scene.Node node : quickBox.getChildren()) {
            Button chip = (Button) node;
            chip.setOnAction(ev -> txtInput.setText(chip.getText()));
        }

        popup.getChildren().addAll(header, scrollPane, quickScroll, inputRow);

        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.75);");
        Runnable closeChat = () -> {
            if (chatRefreshTimer != null) chatRefreshTimer.stop();
            rootStackPane.getChildren().remove(dimmer);
        };
        btnClose.setOnAction(ev -> closeChat.run());
        dimmer.setOnMouseClicked(ev -> { if (ev.getTarget() == dimmer) closeChat.run(); });
        rootStackPane.getChildren().add(dimmer);

        String username = UserSession.currentUser;
        Runnable loadMessages = () -> new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_MESSAGES;" + username);
                String response = in.readLine();
                Platform.runLater(() -> {
                    msgBox.getChildren().clear();
                    if (response != null && response.startsWith("SUCCESS;")) {
                        String data = response.substring(8);
                        if (!data.isEmpty()) {
                            for (String entry : data.split(";")) {
                                if (entry.trim().isEmpty()) continue;
                                String[] p = entry.split("\\|", 3);
                                if (p.length < 3) continue;
                                boolean isMe = !p[0].equals("ADMIN");
                                msgBox.getChildren().add(buildSellerChatBubble(
                                        isMe ? "Bạn" : "ADMIN", p[1], p[2], isMe));
                            }
                        }
                        if (msgBox.getChildren().isEmpty()) {
                            Label lbl = new Label("Chưa có tin nhắn. Hãy gửi câu hỏi!");
                            lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-font-style: italic;");
                            msgBox.getChildren().add(lbl);
                        }
                    }
                    scrollPane.setVvalue(1.0);
                });
            } catch (Exception e) { /* ignore */ }
        }).start();

        Runnable doSend = () -> {
            String msg = txtInput.getText().trim();
            if (msg.isEmpty()) return;
            txtInput.clear();
            new Thread(() -> {
                try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                    out.println("SEND_MESSAGE;" + username + ";" + msg);
                    in.readLine();
                    Platform.runLater(loadMessages::run);
                } catch (Exception e) { /* ignore */ }
            }).start();
        };
        btnSend.setOnAction(ev -> doSend.run());
        txtInput.setOnAction(ev -> doSend.run());

        if (chatRefreshTimer != null) chatRefreshTimer.stop();
        chatRefreshTimer = new Timeline(new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(3), ev -> loadMessages.run()));
        chatRefreshTimer.setCycleCount(Timeline.INDEFINITE);
        chatRefreshTimer.play();
        loadMessages.run();
    }

    private VBox buildSellerChatBubble(String sender, String message, String time, boolean isMe) {
        VBox bubble = new VBox(2);
        bubble.setMaxWidth(420);
        bubble.setStyle("-fx-padding: 8 14; -fx-background-radius: 8;" +
                        (isMe ? "-fx-background-color: #1a1a2e;" : "-fx-background-color: #1a3a1a;"));
        Label lblSender = new Label(sender);
        lblSender.setStyle("-fx-text-fill: " + (isMe ? "#60a5fa" : "#4ade80") +
                           "; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        lblMsg.setWrapText(true); lblMsg.setMaxWidth(380);
        Label lblTime = new Label(time);
        lblTime.setStyle("-fx-text-fill: #555; -fx-font-size: 9px;");
        bubble.getChildren().addAll(lblSender, lblMsg, lblTime);
        HBox wrapper = new HBox(bubble);
        wrapper.setAlignment(isMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return new VBox(wrapper);
    }

    // ==========================================
    // 5. ĐĂNG XUẤT
    // ==========================================
    @FXML
    void handleLogout(MouseEvent event) {
        try {
            if (autoUpdateTimeline != null) autoUpdateTimeline.stop();
            if (chatRefreshTimer != null) chatRefreshTimer.stop();
            UserSession.currentUser = "";
            UserSession.role = "";
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("BIDDINGXXX - Đăng nhập");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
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
            } catch (Exception e) {
                /* Lỗi kết nối ngầm không cần báo ra UI */ }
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
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void handleRequestWithdraw(ActionEvent event) {
        openFinancePopup("WITHDRAW");
    }

    // ==========================================
    // 6. ĐIỀU HƯỚNG PANEL
    // ==========================================
    private void hideAllPanels() {
        mainContentPane.setVisible(false); mainContentPane.setManaged(false);
        historyPane.setVisible(false);     historyPane.setManaged(false);
        statsPane.setVisible(false);       statsPane.setManaged(false);
        if (sellerChatPane != null) { sellerChatPane.setVisible(false); sellerChatPane.setManaged(false); }
        if (chatRefreshTimer != null) chatRefreshTimer.stop();
    }

    @FXML
    void handleGoToProducts(ActionEvent event) {
        hideAllPanels();
        mainContentPane.setVisible(true); mainContentPane.setManaged(true);
        setNavActive(btnNavProducts, btnNavHistory, btnNavStats);
    }

    @FXML
    void handleShowHistory(ActionEvent event) {
        hideAllPanels();
        historyPane.setVisible(true); historyPane.setManaged(true);
        setNavActive(btnNavHistory, btnNavProducts, btnNavStats);
        loadSellerHistory();
    }

    @FXML
    void handleNavStats(ActionEvent event) {
        hideAllPanels();
        statsPane.setVisible(true); statsPane.setManaged(true);
        setNavActive(btnNavStats, btnNavProducts, btnNavHistory);
        loadStatsData();
    }

    @FXML
    void handleRefreshStats(ActionEvent event) {
        loadStatsData();
    }

    private void setNavActive(Button active, Button... inactives) {
        active.getStyleClass().removeAll("neo-btn-dark", "neo-btn-red");
        active.getStyleClass().add("neo-btn-red");
        for (Button b : inactives) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-dark", "neo-btn-red");
            b.getStyleClass().add("neo-btn-dark");
        }
    }

    // ==========================================
    // 7. TẢI & HIỂN THỊ LỊCH SỬ
    // ==========================================
    private void loadSellerHistory() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_SELLER_HISTORY;" + UserSession.currentUser);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    cachedHistoryData = response.length() > 8 ? response.substring(8) : "";
                    Platform.runLater(() -> renderHistory("ALL"));
                }
            } catch (Exception e) {
                /* lỗi kết nối ngầm */
            }
        }).start();
    }

    private void renderHistory(String filter) {
        vboxHistory.getChildren().clear();

        if (cachedHistoryData.isEmpty()) {
            Label lblEmpty = new Label("Chưa có phiên đấu giá nào kết thúc.");
            lblEmpty.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 14px; -fx-padding: 30px;");
            vboxHistory.getChildren().add(lblEmpty);
            lblSuccessCount.setText("0");
            lblFailCount.setText("0");
            lblTotalRevenue.setText("0 VNĐ");
            return;
        }

        String[] items = cachedHistoryData.split(";");
        int successCount = 0, failCount = 0;
        long totalRevenue = 0;
        int stt = 0;

        for (String item : items) {
            if (item.trim().isEmpty()) continue;
            String[] info = item.split("#");  // dùng # để tránh conflict với tên sản phẩm có dấu ,
            if (info.length < 5) continue;

            // info: id(0), name(1), finalPrice(2), winner(3), endTime(4)
            String winner = info[3];
            boolean isSuccess = !winner.equals("Không có");

            // Tính thống kê toàn bộ (không theo filter)
            if (isSuccess) {
                successCount++;
                try {
                    long fullPrice = Long.parseLong(info[2].trim());
                    totalRevenue += (long)(fullPrice * 0.99); // Seller nhận 99%, 1% là phí sàn
                } catch (Exception ignored) {}
            } else {
                failCount++;
            }

            // Lọc trước khi vẽ row
            if (filter.equals("SUCCESS") && !isSuccess) continue;
            if (filter.equals("FAIL") && isSuccess) continue;

            stt++;
            HBox row = createHistoryRow(stt, info, isSuccess);
            vboxHistory.getChildren().add(row);
        }

        lblSuccessCount.setText(String.valueOf(successCount));
        lblFailCount.setText(String.valueOf(failCount));
        lblTotalRevenue.setText(String.format("%,d VNĐ", totalRevenue).replace(",", "."));
    }

    private HBox createHistoryRow(int stt, String[] info, boolean isSuccess) {
        String bgColor = stt % 2 == 0 ? "#0a1130" : "#070c24";
        HBox row = new HBox(10.0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bgColor + "; -fx-border-color: #1a1a2e; -fx-border-width: 0 0 2px 0; -fx-padding: 13px 15px;");

        Label lblStt = new Label(String.valueOf(stt));
        lblStt.setPrefWidth(45);
        lblStt.setStyle("-fx-text-fill: #8c8c8c; -fx-font-weight: bold;");

        Label lblName = new Label(info[1]);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        String priceText;
        try { priceText = String.format("%,d đ", Long.parseLong(info[2].trim())); }
        catch (NumberFormatException ex) { priceText = info[2] + " đ"; }
        Label lblPrice = new Label(priceText);
        lblPrice.setPrefWidth(130);
        lblPrice.setAlignment(Pos.CENTER_RIGHT);
        lblPrice.setStyle("-fx-text-fill: " + (isSuccess ? "#4ade80" : "#8c8c8c") + "; -fx-font-weight: 900;");

        Label lblWinner = new Label(isSuccess ? info[3] : "---");
        lblWinner.setPrefWidth(120);
        lblWinner.setAlignment(Pos.CENTER);
        lblWinner.setStyle("-fx-text-fill: #ffb4a8; -fx-font-weight: bold;");

        Label lblStatus = new Label(isSuccess ? "✅ THÀNH CÔNG" : "❌ THẤT BẠI");
        lblStatus.setPrefWidth(105);
        lblStatus.setAlignment(Pos.CENTER);
        lblStatus.setStyle("-fx-text-fill: " + (isSuccess ? "#4ade80" : "#D00000") + "; -fx-font-weight: 900; -fx-font-size: 10px;");

        Label lblDate = new Label(info.length > 4 ? info[4] : "---");
        lblDate.setPrefWidth(125);
        lblDate.setAlignment(Pos.CENTER);
        lblDate.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");

        Button btnDetail = new Button("XEM LỊCH SỬ");
        btnDetail.setPrefWidth(110);
        btnDetail.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900;" +
                           "-fx-font-size: 9px; -fx-cursor: hand; -fx-padding: 5 8;");
        btnDetail.setOnAction(e -> showBidHistoryPopup(info[0], info[1]));

        row.getChildren().addAll(lblStt, lblName, lblPrice, lblWinner, lblStatus, lblDate, btnDetail);
        return row;
    }

    private void showBidHistoryPopup(String productId, String productName) {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_BID_HISTORY;" + productId);
                String response = in.readLine();

                Platform.runLater(() -> {
                    VBox popup = new VBox(0);
                    popup.setMaxSize(560, 520);
                    popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black; -fx-border-width: 3px;" +
                                   "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

                    // Header
                    VBox header = new VBox(5);
                    header.setStyle("-fx-background-color: #D00000; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 18px 22px;");
                    Label lblTag = new Label("LỊCH SỬ ĐẶT GIÁ");
                    lblTag.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 10px; -fx-font-weight: 900;");
                    Label lblTitle = new Label(productName.toUpperCase());
                    lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: 900;");
                    lblTitle.setWrapText(true);
                    Label lblId = new Label("MÃ SẢN PHẨM: #" + productId);
                    lblId.setStyle("-fx-text-fill: rgba(255,255,255,0.6); -fx-font-size: 10px;");
                    header.getChildren().addAll(lblTag, lblTitle, lblId);

                    // Column headers
                    HBox colHeader = new HBox();
                    colHeader.setStyle("-fx-background-color: #0d1228; -fx-border-color: #333; -fx-border-width: 0 0 2px 0; -fx-padding: 10px 18px;");
                    Label cTime   = new Label("THỜI GIAN");      cTime.setPrefWidth(160);  cTime.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");
                    Label cBidder = new Label("NGƯỜI ĐẶT");      cBidder.setPrefWidth(160); HBox.setHgrow(cBidder, javafx.scene.layout.Priority.ALWAYS); cBidder.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");
                    Label cPrice  = new Label("GIÁ ĐẶT");        cPrice.setPrefWidth(130);  cPrice.setAlignment(javafx.geometry.Pos.CENTER_RIGHT); cPrice.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");
                    colHeader.getChildren().addAll(cTime, cBidder, cPrice);

                    // Bid list
                    VBox bidList = new VBox(0);
                    if (response != null && response.startsWith("SUCCESS;")) {
                        String data = response.length() > 8 ? response.substring(8) : "";
                        if (data.isEmpty()) {
                            Label empty = new Label("Chưa có lượt đặt giá nào.");
                            empty.setStyle("-fx-text-fill: #888; -fx-font-size: 12px; -fx-padding: 20px; -fx-font-style: italic;");
                            bidList.getChildren().add(empty);
                        } else {
                            String[] bids = data.split(";");
                            int idx = 0;
                            for (String bid : bids) {
                                if (bid.trim().isEmpty()) continue;
                                String[] parts = bid.split(",");
                                if (parts.length < 3) continue;
                                String bidder = parts[0];
                                String price  = parts[1];
                                String time   = parts[2]; // "HH:mm:ss dd/MM/yyyy"

                                String rowBg = (idx % 2 == 0) ? "#0a1130" : "#070c24";
                                HBox bidRow = new HBox();
                                bidRow.setStyle("-fx-background-color: " + rowBg +
                                               "; -fx-border-color: #1a1a2e; -fx-border-width: 0 0 1px 0; -fx-padding: 10px 18px;");
                                bidRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                                // Tách giờ và ngày để hiện 2 dòng
                                String[] timeParts = time.split(" ");
                                VBox timeBox = new VBox(1);
                                timeBox.setPrefWidth(160);
                                Label lblTime = new Label(timeParts[0]);
                                lblTime.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 12px; -fx-font-weight: bold;");
                                Label lblDate = new Label(timeParts.length > 1 ? timeParts[1] : "");
                                lblDate.setStyle("-fx-text-fill: #555; -fx-font-size: 10px;");
                                timeBox.getChildren().addAll(lblTime, lblDate);

                                Label lblBidder = new Label(bidder);
                                lblBidder.setPrefWidth(160);
                                HBox.setHgrow(lblBidder, javafx.scene.layout.Priority.ALWAYS);
                                lblBidder.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12px;");

                                String priceFormatted;
                                try { priceFormatted = String.format("%,d đ", Long.parseLong(price)).replace(",", "."); }
                                catch (Exception ex) { priceFormatted = price + " đ"; }
                                Label lblPrice = new Label(priceFormatted);
                                lblPrice.setPrefWidth(130);
                                lblPrice.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
                                lblPrice.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900; -fx-font-size: 13px;");

                                bidRow.getChildren().addAll(timeBox, lblBidder, lblPrice);
                                bidList.getChildren().add(bidRow);
                                idx++;
                            }
                        }
                    }

                    ScrollPane scroll = new ScrollPane(bidList);
                    scroll.setFitToWidth(true);
                    scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
                    VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);

                    // Footer
                    HBox footer = new HBox();
                    footer.setAlignment(javafx.geometry.Pos.CENTER);
                    footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black; -fx-border-width: 3px 0 0 0; -fx-padding: 14px;");
                    Button btnClose = new Button("✔  ĐÓNG");
                    btnClose.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900;" +
                                      "-fx-font-size: 13px; -fx-border-color: black; -fx-border-width: 3px;" +
                                      "-fx-padding: 10 40; -fx-cursor: hand;");
                    footer.getChildren().add(btnClose);

                    popup.getChildren().addAll(header, colHeader, scroll, footer);

                    StackPane dimmer = new StackPane(popup);
                    dimmer.setAlignment(javafx.geometry.Pos.CENTER);
                    dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
                    btnClose.setOnAction(ev -> rootStackPane.getChildren().remove(dimmer));
                    dimmer.setOnMouseClicked(ev -> { if (ev.getTarget() == dimmer) rootStackPane.getChildren().remove(dimmer); });
                    rootStackPane.getChildren().add(dimmer);
                });
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    // ==========================================
    // 8. BỘ LỌC LỊCH SỬ
    // ==========================================
    @FXML
    void handleFilterAll(ActionEvent event) {
        setFilterActive(btnFilterAll, btnFilterSuccess, btnFilterFail);
        renderHistory("ALL");
    }

    @FXML
    void handleFilterSuccess(ActionEvent event) {
        setFilterActive(btnFilterSuccess, btnFilterAll, btnFilterFail);
        renderHistory("SUCCESS");
    }

    @FXML
    void handleFilterFail(ActionEvent event) {
        setFilterActive(btnFilterFail, btnFilterAll, btnFilterSuccess);
        renderHistory("FAIL");
    }

    // ==========================================
    // THỐNG KÊ DOANH THU
    // ==========================================
    private void loadStatsData() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_SELLER_HISTORY;" + UserSession.currentUser);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    cachedHistoryData = response.length() > 8 ? response.substring(8) : "";
                }
                Platform.runLater(this::renderStats);
            } catch (Exception e) {
                Platform.runLater(this::renderStats);
            }
        }).start();
    }

    private void renderStats() {
        if (cachedHistoryData.isEmpty()) {
            showStatsEmpty();
            return;
        }

        String[] items = cachedHistoryData.split(";");
        int successCount = 0, total = 0;
        long totalRevenue = 0;
        List<String[]> successItems = new ArrayList<>();

        for (String item : items) {
            if (item.trim().isEmpty()) continue;
            String[] info = item.split("#");
            if (info.length < 4) continue;
            total++;
            boolean isSuccess = !info[3].equals("Không có");
            if (isSuccess) {
                successCount++;
                try { totalRevenue += (long)(Long.parseLong(info[2].trim()) * 0.99); } catch (Exception ignored) {}
                successItems.add(info);
            }
        }

        // Sắp xếp theo giá giảm dần
        successItems.sort((a, b) -> {
            try { return Long.compare(Long.parseLong(b[2].trim()), Long.parseLong(a[2].trim())); }
            catch (Exception e) { return 0; }
        });

        // Cập nhật KPI cards
        lblStatTotalRevenue.setText(String.format("%,d VNĐ", totalRevenue).replace(",", "."));
        lblStatSoldCount.setText(String.valueOf(successCount));
        int rate = total > 0 ? (int) (successCount * 100.0 / total) : 0;
        lblStatSuccessRate.setText(rate + "%");
        lblStatRateDetail.setText(successCount + "/" + total + " phiên");
        long avg = successCount > 0 ? totalRevenue / successCount : 0;
        lblStatAvgPrice.setText(String.format("%,d VNĐ", avg).replace(",", "."));

        // Bảng top items (toàn bộ, sắp xếp theo giá)
        vboxTopItems.getChildren().clear();
        for (int i = 0; i < successItems.size(); i++) {
            vboxTopItems.getChildren().add(createTopItemRow(i + 1, successItems.get(i)));
        }
        if (successItems.isEmpty()) {
            Label lbl = new Label("Chưa có phiên nào thành công.");
            lbl.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 13px; -fx-padding: 20px;");
            vboxTopItems.getChildren().add(lbl);
        }

        // Biểu đồ bar chart — top 5
        vboxRevenueChart.getChildren().clear();
        int chartLimit = Math.min(5, successItems.size());
        long chartMax = chartLimit > 0 ? parseLongSafe(successItems.get(0)[2]) : 1;
        if (chartMax == 0) chartMax = 1;
        String[] barColors = {"#ffd700", "#D00000", "#4ade80", "#c084fc", "#ffb4a8"};
        for (int i = 0; i < chartLimit; i++) {
            String[] info = successItems.get(i);
            long fullPrice = parseLongSafe(info[2]);
            long sellerReceived = (long)(fullPrice * 0.99);
            double ratio = (double) fullPrice / chartMax;

            VBox entry = new VBox(4);
            Label lblName = new Label("#" + (i + 1) + "  " + truncate(info[1], 28));
            lblName.setStyle("-fx-text-fill: white; -fx-font-size: 10px; -fx-font-weight: bold;");

            HBox barRow = new HBox(8);
            barRow.setAlignment(Pos.CENTER_LEFT);
            HBox bar = new HBox();
            bar.setStyle("-fx-background-color: " + barColors[i] + "; -fx-min-height: 16px; -fx-max-height: 16px;");
            bar.setPrefWidth(Math.max(4, 240 * ratio));
            Label lblVal = new Label(String.format("%,d đ", sellerReceived).replace(",", "."));
            lblVal.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 10px;");
            barRow.getChildren().addAll(bar, lblVal);

            entry.getChildren().addAll(lblName, barRow);
            vboxRevenueChart.getChildren().add(entry);
        }
        if (chartLimit == 0) {
            Label lbl = new Label("Không có dữ liệu.");
            lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px;");
            vboxRevenueChart.getChildren().add(lbl);
        }

        // Phân bổ theo khoảng giá
        vboxPriceRange.getChildren().clear();
        int[] rangeCounts = new int[4];
        for (String[] info : successItems) {
            long p = parseLongSafe(info[2]);
            if (p < 1_000_000)         rangeCounts[0]++;
            else if (p < 10_000_000)   rangeCounts[1]++;
            else if (p < 100_000_000)  rangeCounts[2]++;
            else                        rangeCounts[3]++;
        }
        String[] rangeLabels = {"Dưới 1 triệu", "1 – 10 triệu", "10 – 100 triệu", "Trên 100 triệu"};
        String[] rangeColors = {"#4ade80", "#ffd700", "#ffb4a8", "#D00000"};
        for (int i = 0; i < 4; i++) {
            HBox row = new HBox(8);
            row.setAlignment(Pos.CENTER_LEFT);
            Label dot = new Label("●");
            dot.setStyle("-fx-text-fill: " + rangeColors[i] + "; -fx-font-size: 14px;");
            Label lblRange = new Label(rangeLabels[i]);
            lblRange.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");
            HBox.setHgrow(lblRange, Priority.ALWAYS);
            lblRange.setMaxWidth(Double.MAX_VALUE);
            Label lblCount = new Label(rangeCounts[i] + " phiên");
            lblCount.setStyle("-fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 11px;");
            row.getChildren().addAll(dot, lblRange, lblCount);
            vboxPriceRange.getChildren().add(row);
        }
    }

    private void showStatsEmpty() {
        lblStatTotalRevenue.setText("0 VNĐ");
        lblStatSoldCount.setText("0");
        lblStatSuccessRate.setText("0%");
        lblStatRateDetail.setText("0/0 phiên");
        lblStatAvgPrice.setText("0 VNĐ");
        vboxTopItems.getChildren().clear();
        vboxRevenueChart.getChildren().clear();
        vboxPriceRange.getChildren().clear();
        Label lbl = new Label("Chưa có dữ liệu. Hãy đăng sản phẩm và chờ phiên kết thúc.");
        lbl.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 13px; -fx-padding: 20px;");
        vboxTopItems.getChildren().add(lbl);
    }

    private HBox createTopItemRow(int rank, String[] info) {
        String bg = rank % 2 == 0 ? "#0a1130" : "#070c24";
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bg + "; -fx-border-color: #1a1a2e; -fx-border-width: 0 0 2px 0; -fx-padding: 13px 15px;");

        Label lblRank = new Label(rank <= 3 ? (rank == 1 ? "🥇" : rank == 2 ? "🥈" : "🥉") : "#" + rank);
        lblRank.setPrefWidth(35);
        String rankColor = rank == 1 ? "#ffd700" : rank == 2 ? "#c0c0c0" : rank == 3 ? "#cd7f32" : "#8c8c8c";
        lblRank.setStyle("-fx-text-fill: " + rankColor + "; -fx-font-weight: 900; -fx-font-size: 13px;");

        Label lblName = new Label(info.length > 1 ? info[1] : "---");
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        long price = parseLongSafe(info[2]);
        Label lblPrice = new Label(String.format("%,d đ", price).replace(",", "."));
        lblPrice.setPrefWidth(130);
        lblPrice.setAlignment(Pos.CENTER_RIGHT);
        lblPrice.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900;");

        Label lblWinner = new Label(info.length > 3 ? info[3] : "---");
        lblWinner.setPrefWidth(115);
        lblWinner.setAlignment(Pos.CENTER);
        lblWinner.setStyle("-fx-text-fill: #ffb4a8; -fx-font-weight: bold; -fx-font-size: 11px;");

        row.getChildren().addAll(lblRank, lblName, lblPrice, lblWinner);
        return row;
    }

    private long parseLongSafe(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0; }
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    private void setFilterActive(Button active, Button... inactives) {
        active.getStyleClass().removeAll("neo-btn-dark", "neo-btn-red");
        active.getStyleClass().add("neo-btn-red");
        for (Button b : inactives) {
            b.getStyleClass().removeAll("neo-btn-dark", "neo-btn-red");
            b.getStyleClass().add("neo-btn-dark");
        }
    }

    // ==========================================
    // CHỌN DANH MỤC QUA NÚT ICON
    // ==========================================
    @FXML void handleSelectCatVehicle(ActionEvent event)  { selectCategory("VEHICLE",      "🚗 XE CỘ",     btnCatVehicle);  }
    @FXML void handleSelectCatElec(ActionEvent event)     { selectCategory("ELECTRONICS",  "📱 ĐIỆN TỬ",   btnCatElec);     }
    @FXML void handleSelectCatArt(ActionEvent event)      { selectCategory("ART",          "🎨 MỸ THUẬT",  btnCatArt);      }
    @FXML void handleSelectCatAntique(ActionEvent event)  { selectCategory("ANTIQUE",      "🏺 ĐỒ CỔ",     btnCatAntique);  }
    @FXML void handleSelectCatGeneral(ActionEvent event)  { selectCategory("GENERAL",      "📦 KHÁC",       btnCatGeneral);  }

    private void selectCategory(String code, String displayName, Button activeBtn) {
        selectedCategoryCode = code;
        selectedCategoryName = displayName;
        if (lblSelectedCategory != null) lblSelectedCategory.setText("✔ Đã chọn: " + displayName);
        setActiveCatButton(activeBtn);
        updateCategoryDetailFields(code);
    }

    private void setActiveCatButton(Button active) {
        for (Button b : new Button[]{btnCatVehicle, btnCatElec, btnCatArt, btnCatAntique, btnCatGeneral}) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add(b == active ? "neo-btn-red" : "neo-btn-dark");
        }
    }

    private void resetCatButtons() {
        selectedCategoryCode = null;
        selectedCategoryName = null;
        for (Button b : new Button[]{btnCatVehicle, btnCatElec, btnCatArt, btnCatAntique, btnCatGeneral}) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add("neo-btn-dark");
        }
    }

    private void updateCategoryDetailFields(String code) {
        switch (code) {
            case "VEHICLE":
                lblDetail1.setText("ĐỘNG CƠ (Xăng/Điện)"); txtDetail1.setPromptText("VD: Xăng");
                lblDetail2.setText("SỐ KM ĐÃ ĐI");          txtDetail2.setPromptText("VD: 5000");
                break;
            case "ELECTRONICS":
                lblDetail1.setText("HÃNG SẢN XUẤT");         txtDetail1.setPromptText("VD: Apple");
                lblDetail2.setText("BẢO HÀNH (Tháng)");      txtDetail2.setPromptText("VD: 12");
                break;
            case "ART":
                lblDetail1.setText("TÊN HỌA SĨ/TÁC GIẢ");   txtDetail1.setPromptText("VD: Picasso");
                lblDetail2.setText("NĂM SÁNG TÁC");           txtDetail2.setPromptText("VD: 1990");
                break;
            case "ANTIQUE":
                lblDetail1.setText("THỜI KỲ/TRIỀU ĐẠI");     txtDetail1.setPromptText("VD: Nhà Nguyễn");
                lblDetail2.setText("CHẤT LIỆU");               txtDetail2.setPromptText("VD: Gốm sứ");
                break;
            default:
                lblDetail1.setText("MÔ TẢ NGẮN");             txtDetail1.setPromptText("Nhập mô tả...");
                lblDetail2.setText("TÌNH TRẠNG");              txtDetail2.setPromptText("VD: Mới 99%");
                break;
        }
    }

    // ==========================================
    // TOAST THÔNG BÁO LỖI (NHẸ, TỰ MẤT SAU 3s)
    // ==========================================
    private void showToast(String message, boolean isError) {
        Platform.runLater(() -> {
            HBox toast = new HBox(12);
            toast.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            toast.setMaxWidth(560);
            String bg = isError ? "#D00000" : "#4ade80";
            String fg = isError ? "white" : "#0d1f0d";
            toast.setStyle("-fx-background-color: " + bg + "; -fx-border-color: black; -fx-border-width: 3px;" +
                    " -fx-padding: 14px 22px; -fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 5, 5); -fx-cursor: hand;");
            Label icon = new Label(isError ? "⚠" : "✔");
            icon.setStyle("-fx-text-fill: " + fg + "; -fx-font-size: 18px; -fx-font-weight: 900;");
            Label msg = new Label(message);
            msg.setStyle("-fx-text-fill: " + fg + "; -fx-font-weight: 900; -fx-font-size: 12px;");
            msg.setWrapText(true);
            toast.getChildren().addAll(icon, msg);
            StackPane.setAlignment(toast, javafx.geometry.Pos.BOTTOM_CENTER);
            StackPane.setMargin(toast, new javafx.geometry.Insets(0, 0, 30, 0));
            rootStackPane.getChildren().add(toast);
            Timeline dismiss = new Timeline(new KeyFrame(javafx.util.Duration.seconds(3),
                    e -> rootStackPane.getChildren().remove(toast)));
            dismiss.play();
            toast.setOnMouseClicked(e -> rootStackPane.getChildren().remove(toast));
        });
    }

    // ==========================================
    // POPUP KẾT QUẢ ĐĂNG SẢN PHẨM
    // ==========================================
    private void showPostResult(boolean success, String productName) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/AuctionResultPopup.fxml"));
            VBox popupRoot = loader.load();

            Label lblIcon        = (Label)  popupRoot.lookup("#lblIcon");
            Label lblResultTag   = (Label)  popupRoot.lookup("#lblResultTag");
            Label lblResultTitle = (Label)  popupRoot.lookup("#lblResultTitle");
            Label lblResultSub   = (Label)  popupRoot.lookup("#lblResultSubtitle");
            Label lblResultProd  = (Label)  popupRoot.lookup("#lblResultProduct");
            Label lblResultPrice = (Label)  popupRoot.lookup("#lblResultPrice");
            Label lblResultExtra = (Label)  popupRoot.lookup("#lblResultExtra");
            VBox  headerBar      = (VBox)   popupRoot.lookup("#headerBar");
            Button btnClose      = (Button) popupRoot.lookup("#btnResultClose");
            Region bottomBar     = (Region) popupRoot.lookup("#bottomBar");

            if (success) {
                if (lblIcon != null) lblIcon.setText("✔");
                if (lblResultTag != null) lblResultTag.setText("THÀNH CÔNG");
                if (lblResultTitle != null) lblResultTitle.setText("ĐÃ LÊN SÀN!");
                if (lblResultSub != null) lblResultSub.setText("SẢN PHẨM ĐÃ ĐƯỢC ĐĂNG ĐẤU GIÁ THÀNH CÔNG");
                if (lblResultExtra != null) lblResultExtra.setText("Sản phẩm sẽ xuất hiện trên sàn trong vài giây.");
            } else {
                if (headerBar != null) headerBar.setStyle(
                        "-fx-background-color: #2d0505; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 30px;");
                if (lblIcon != null) lblIcon.setText("❌");
                if (lblResultTag != null) { lblResultTag.setText("THẤT BẠI"); lblResultTag.setStyle(
                        "-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 4px 14px;"); }
                if (lblResultTitle != null) { lblResultTitle.setText("ĐĂNG THẤT BẠI");
                    lblResultTitle.setStyle("-fx-text-fill: #D00000; -fx-font-size: 42px; -fx-font-weight: 900;"); }
                if (lblResultSub != null) lblResultSub.setText("KHÔNG THỂ ĐĂNG SẢN PHẨM NÀY LÊN SÀN");
                if (lblResultExtra != null) lblResultExtra.setText("Kiểm tra kết nối mạng và thử lại.");
                if (bottomBar != null) bottomBar.setStyle(
                        "-fx-background-color: linear-gradient(to right, black, #D00000, black);");
            }

            if (lblResultProd != null) lblResultProd.setText(productName);
            if (lblResultPrice != null) lblResultPrice.setVisible(false);

            popupRoot.setMaxSize(520, Region.USE_PREF_SIZE);
            StackPane dimmer = new StackPane(popupRoot);
            dimmer.setAlignment(Pos.CENTER);
            dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.8);");
            if (btnClose != null) btnClose.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));
            rootStackPane.getChildren().add(dimmer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==========================================
    // THÔNG BÁO KẾT QUẢ ĐẤU GIÁ (OVERLAY POPUP)
    // ==========================================
    public void showAuctionResult(boolean success, String productName, long price, String extra) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/AuctionResultPopup.fxml"));
            javafx.scene.layout.VBox popupRoot = loader.load();

            javafx.scene.control.Label lblIcon        = (javafx.scene.control.Label)  popupRoot.lookup("#lblIcon");
            javafx.scene.control.Label lblResultTag   = (javafx.scene.control.Label)  popupRoot.lookup("#lblResultTag");
            javafx.scene.control.Label lblResultTitle = (javafx.scene.control.Label)  popupRoot.lookup("#lblResultTitle");
            javafx.scene.control.Label lblResultSub   = (javafx.scene.control.Label)  popupRoot.lookup("#lblResultSubtitle");
            javafx.scene.control.Label lblResultProd  = (javafx.scene.control.Label)  popupRoot.lookup("#lblResultProduct");
            javafx.scene.control.Label lblResultPrice = (javafx.scene.control.Label)  popupRoot.lookup("#lblResultPrice");
            javafx.scene.control.Label lblResultExtra = (javafx.scene.control.Label)  popupRoot.lookup("#lblResultExtra");
            javafx.scene.layout.VBox  headerBar       = (javafx.scene.layout.VBox)    popupRoot.lookup("#headerBar");
            javafx.scene.control.Button btnClose      = (javafx.scene.control.Button) popupRoot.lookup("#btnResultClose");
            javafx.scene.layout.Region bottomBar      = (javafx.scene.layout.Region)  popupRoot.lookup("#bottomBar");

            if (success) {
                // Trạng thái thành công (mặc định của FXML) — hiển thị thêm người thắng ở extra
            } else {
                if (headerBar != null) headerBar.setStyle(
                        "-fx-background-color: #2d0505; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 30px;");
                if (lblIcon != null) lblIcon.setText("❌");
                if (lblResultTag != null) {
                    lblResultTag.setText("THẤT BẠI");
                    lblResultTag.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 4px 14px;");
                }
                if (lblResultTitle != null) {
                    lblResultTitle.setText("PHIÊN ĐÃ CHỐT");
                    lblResultTitle.setStyle("-fx-text-fill: #D00000; -fx-font-size: 42px; -fx-font-weight: 900;");
                }
                if (lblResultSub != null) lblResultSub.setText("SẢN PHẨM CỦA BẠN ĐÃ CÓ NGƯỜI MUA THÀNH CÔNG");
                if (bottomBar != null) bottomBar.setStyle(
                        "-fx-background-color: linear-gradient(to right, black, #D00000, black);");
            }

            if (lblResultProd != null) lblResultProd.setText(productName);
            if (lblResultPrice != null) lblResultPrice.setText(String.format("%,d VNĐ", price));
            if (lblResultExtra != null) lblResultExtra.setText(extra);

            popupRoot.setMaxSize(520, Region.USE_PREF_SIZE);
            StackPane dimmer = new StackPane(popupRoot);
            dimmer.setAlignment(Pos.CENTER);
            dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.8);");
            if (btnClose != null) btnClose.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));
            rootStackPane.getChildren().add(dimmer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openFinancePopup(String type) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/FinancePopup.fxml"));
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

            // Wire payment card click handlers
            VBox cardBank = (VBox) popupContent.lookup("#cardPayBank");
            VBox cardMomo = (VBox) popupContent.lookup("#cardPayMomo");
            VBox cardCard = (VBox) popupContent.lookup("#cardPayCard");
            String styleActive = "-fx-background-color: #D00000; -fx-border-color: black; -fx-border-width: 3px; -fx-padding: 15px; -fx-cursor: hand; -fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 3, 3);";
            String styleInactive = "-fx-background-color: #151a32; -fx-border-color: #333; -fx-border-width: 3px; -fx-padding: 15px; -fx-cursor: hand;";
            if (cardBank != null && cardMomo != null && cardCard != null) {
                cardBank.setOnMouseClicked(ev -> {
                    cbMethod.getSelectionModel().select(0);
                    cardBank.setStyle(styleActive); cardMomo.setStyle(styleInactive); cardCard.setStyle(styleInactive);
                });
                cardMomo.setOnMouseClicked(ev -> {
                    cbMethod.getSelectionModel().select(1);
                    cardBank.setStyle(styleInactive); cardMomo.setStyle(styleActive); cardCard.setStyle(styleInactive);
                });
                cardCard.setOnMouseClicked(ev -> {
                    cbMethod.getSelectionModel().select(2);
                    cardBank.setStyle(styleInactive); cardMomo.setStyle(styleInactive); cardCard.setStyle(styleActive);
                });
            }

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