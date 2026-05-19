package com.uet.auction.client.controller;

import java.io.*;
import java.net.Socket;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.input.MouseEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;

public class HomeController implements Initializable {
    @FXML
    private Label lblActiveCount;
    @FXML
    private Label lblSaved;
    @FXML
    private Label lblEndingSoon;
    @FXML
    private StackPane rootStackPane;
    @FXML
    private VBox vboxAuctionList;
    @FXML
    private VBox vboxBidHistory;
    @FXML
    private TextField txtBidAmount;
    @FXML
    private Label lblBalance;
    @FXML
    private Label lblCategory;
    @FXML
    private Label lblSpecificDetails;
    // Khai báo các biến FXML cho cột phải (Bạn nhớ match với id trong FXML của bạn)
    @FXML
    private VBox vboxRightPanel; // Khối bọc toàn bộ cột phải
    @FXML
    private Label lblRightSessionId; // Dòng chữ hiển thị mã phiên
    @FXML
    private HBox hboxPriceAndTime; // Khối chứa ô Giá và Thời gian
    @FXML
    private Label lblRightPanelTitle; // BẢNG ĐIỀU KHIỂN ĐẶT GIÁ
    @FXML
    private VBox vboxBidActionArea; // Nguyên khu vực chứa nút đặt giá
    @FXML
    private HBox hboxTabs; // Vùng chứa 3 nút: Đang diễn ra, Sắp kết thúc, Đã lưu
    @FXML
    private Label lblMainTitle; // Tiêu đề lớn "SÀN ĐẤU GIÁ TRỰC TUYẾN"
    // --- CÁC BIẾN MỚI CHO BẢNG ĐẶT GIÁ BÊN PHẢI ---
    @FXML
    private Label lblProductName;
    @FXML
    private Label lblCurrentPrice;
    @FXML
    private HBox btnMenuHome;
    @FXML
    private HBox btnMenuHistory;
    @FXML private HBox btnMenuSupport;
    @FXML private HBox btnMenuProfile;
    @FXML private VBox chatPane;
    @FXML private VBox vboxChatMessages;
    @FXML private javafx.scene.control.ScrollPane chatScrollPane;
    @FXML private javafx.scene.control.TextField txtChatInput;
    @FXML private javafx.scene.control.ScrollPane scrollAuctionList;
    @FXML private HBox hboxCatFilters;
    @FXML private Button btnCatFilterAll;
    @FXML private Button btnCatFilterVehicle;
    @FXML private Button btnCatFilterElec;
    @FXML private Button btnCatFilterArt;
    @FXML private Button btnCatFilterAntique;
    @FXML private Button btnCatFilterOther;

    // Biến để nhớ xem người dùng đang chọn sản phẩm nào
    private int selectedProductId = -1;
    private String currentScreen = "HOME"; // "HOME" hoặc "HISTORY"
    private long selectedProductCurrentPrice = 0;
    private String lastBalanceData = "";
    private String lastAuctionData = "";
    private Timeline balanceTimer;
    private Timeline auctionTimer;
    private Timeline chatRefreshTimer;
    private String currentFilter = "ALL";
    private String categoryFilter = "ALL";
    private java.util.Set<Integer> savedProductIds = new java.util.HashSet<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadSavedProductIds();
        loadLiveAuctions();
        loadBalance();
        balanceTimer = new Timeline(new KeyFrame(Duration.seconds(2), event -> {
            loadBalanceRealTime();
        }));
        balanceTimer.setCycleCount(Timeline.INDEFINITE);
        balanceTimer.play();
        auctionTimer = new Timeline(new KeyFrame(Duration.seconds(2), event -> {
            loadLiveAuctions();
        }));
        auctionTimer.setCycleCount(Timeline.INDEFINITE);
        auctionTimer.play();
    }

    private VBox createLoadingNode() {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-padding: 50px;");
        javafx.scene.control.ProgressIndicator pi = new javafx.scene.control.ProgressIndicator(-1.0);
        pi.setPrefSize(34, 34);
        pi.setStyle("-fx-accent: #D00000;");
        Label lbl = new Label("Đang tải dữ liệu...");
        lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 12px; -fx-font-style: italic;");
        box.getChildren().addAll(pi, lbl);
        return box;
    }

    private void loadLiveAuctions() {
        if (vboxAuctionList != null && vboxAuctionList.getChildren().isEmpty()) {
            vboxAuctionList.getChildren().add(createLoadingNode());
        }
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_AUCTIONS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String data = response.length() > 8 ? response.substring(8) : "";

                    // Chỉ bỏ qua khi dữ liệu KHÔNG RỖNG và không đổi
                    // (Dữ liệu rỗng vẫn phải chạy để xóa spinner)
                    if (!data.isEmpty() && data.equals(lastAuctionData))
                        return;
                    lastAuctionData = data;

                    Platform.runLater(() -> {
                        if (!currentScreen.equals("HOME"))
                            return;
                        vboxAuctionList.getChildren().clear();

                        if (data.isEmpty()) {
                            if (lblActiveCount != null) lblActiveCount.setText("ĐANG DIỄN RA (0)");
                            Label lbl = new Label("Hiện không có sản phẩm nào trên sàn.");
                            lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 13px; -fx-font-style: italic;");
                            VBox empty = new VBox(lbl);
                            empty.setAlignment(Pos.CENTER);
                            empty.setStyle("-fx-padding: 50px;");
                            vboxAuctionList.getChildren().add(empty);
                            return;
                        }

                        String[] items = data.split(";", -1);
                        int activeCount = 0; // Vẫn đếm tổng toàn bộ để cập nhật lên Tab 1

                        for (String itemStr : items) {
                            if (itemStr.trim().isEmpty())
                                continue;

                            String[] p = itemStr.split("#", -1);
                            if (p.length >= 7) {
                                int id = Integer.parseInt(p[0]);
                                // --- TÍNH THỜI GIAN CÒN LẠI ---
                                long remainingMs = 0;
                                try {
                                    java.sql.Timestamp endTime = java.sql.Timestamp.valueOf(p[3]);
                                    remainingMs = endTime.getTime() - System.currentTimeMillis();
                                } catch (Exception e) {
                                }

                                // Luôn đếm tổng số lượng đang chạy (Bất kể tab nào)
                                if (remainingMs > 0) {
                                    activeCount++;
                                }

                                // Bộ lọc theo tab: SẮP KẾT THÚC / ĐÃ LƯU
                                if (currentFilter.equals("ENDING_SOON")) {
                                    if (remainingMs > 900000 || remainingMs <= 0)
                                        continue;
                                } else if (currentFilter.equals("SAVED")) {
                                    if (!savedProductIds.contains(id))
                                        continue;
                                }

                                // Lọc theo danh mục
                                if (!categoryFilter.equals("ALL")) {
                                    String cat = p[5].toUpperCase();
                                    if (categoryFilter.equals("OTHER")) {
                                        if (cat.equals("VEHICLE") || cat.equals("ELECTRONICS")
                                                || cat.equals("ART") || cat.equals("ANTIQUE")) continue;
                                    } else if (!cat.equals(categoryFilter)) {
                                        continue;
                                    }
                                }

                                // Nếu qua được bộ lọc thì tiến hành vẽ thẻ
                                String seller = p.length > 7 ? p[7] : "";
                                HBox card = createAuctionCard(id, p[1], Long.parseLong(p[2]), p[3], p[4], p[5], p[6], seller);
                                vboxAuctionList.getChildren().add(card);
                            }
                        }

                        // Cập nhật TỔNG số lượng lên Label TAB 1 (Luôn hiển thị tổng chuẩn xác)
                        if (lblActiveCount != null) {
                            lblActiveCount.setText("ĐANG DIỄN RA (" + activeCount + ")");
                        }
                    });
                }
            } catch (Exception e) {
                // In lỗi ra để kiểm tra nếu không kết nối được
                System.out.println("❌ Lỗi kết nối Server khi tải đấu giá: " + e.getMessage());
            }
        }).start();
    }

    // --- CẬP NHẬT HÀM: Thêm tham số ID và Gắn sự kiện Click chuột ---
    private HBox createAuctionCard(int id, String name, long price, String time, String imagePath, String category,
            String details, String seller) {
        HBox card = new HBox(20);
        card.getStyleClass().add("auction-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-cursor: hand;"); // Đổi con trỏ thành hình bàn tay khi di chuột vào

        // GẮN SỰ KIỆN: Khi click vào thẻ, chuyển dữ liệu sang bảng bên phải
        card.setOnMouseClicked(event -> {
            selectedProductId = id;
            selectedProductCurrentPrice = price;
            lblProductName.setText(name.toUpperCase());
            lblCurrentPrice.setText(price + " VNĐ");
            txtBidAmount.setText(String.valueOf(price + 100000));
            lblCategory.setText("DANH MỤC: " + category);
            if (details != null && details.contains("|")) {
                String[] parts = details.split("\\|");
                String d1 = parts[0];
                String d2 = parts[1];

                // Hiển thị đẹp hơn tùy theo loại hàng
                if (category.equals("VEHICLE")) {
                    lblSpecificDetails.setText("• Động cơ: " + d1 + "\n• Số KM: " + d2 + " km");
                } else if (category.equals("ELECTRONICS")) {
                    lblSpecificDetails.setText("• Hãng: " + d1 + "\n• Bảo hành: " + d2 + " tháng");
                } else if (category.equals("ART")) {
                    lblSpecificDetails.setText("• Tác giả: " + d1 + "\n• Năm: " + d2);
                } else if (category.equals("ANTIQUE")) {
                    lblSpecificDetails.setText("• Thời kỳ: " + d1 + "\n• Chất liệu: " + d2);
                } else {
                    lblSpecificDetails.setText("• Chi tiết: " + d1 + " - " + d2);
                }
            } else {
                lblSpecificDetails.setText(details);
            }
            loadBidHistory(id);
        });

        // 1. Ảnh
        StackPane imageContainer = new StackPane();
        imageContainer.setPrefSize(120, 120);
        imageContainer.setMinSize(120, 120);
        imageContainer.setStyle("-fx-background-color: #111; -fx-border-color: black; -fx-border-width: 2px;");
        if (!imagePath.equals("NONE")) {
            try {
                File file = new File(imagePath);
                if (file.exists()) {
                    ImageView imageView = new ImageView(new Image(file.toURI().toString()));
                    imageView.setFitWidth(116);
                    imageView.setFitHeight(116);
                    imageView.setPreserveRatio(false);
                    imageContainer.getChildren().add(imageView);
                }
            } catch (Exception e) {
            }
        }

        // 2. Thông tin
        VBox info = new VBox(10);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label lblName = new Label(name.toUpperCase());
        lblName.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: 900;");

        // Tên người bán
        HBox sellerRow = new HBox(6);
        sellerRow.setAlignment(Pos.CENTER_LEFT);
        Label lblSellerIcon = new Label("🏪");
        lblSellerIcon.setStyle("-fx-font-size: 11px;");
        Label lblSellerLabel = new Label("Người bán:");
        lblSellerLabel.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: bold;");
        Label lblSellerName = new Label(seller.isEmpty() ? "---" : seller);
        lblSellerName.setStyle(
                "-fx-text-fill: #fb923c;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: 900;" +
                "-fx-background-color: rgba(251,146,60,0.12);" +
                "-fx-padding: 2 8;" +
                "-fx-background-radius: 8;" +
                "-fx-cursor: hand;");
        if (!seller.isEmpty()) {
            lblSellerName.setOnMouseClicked(e -> { e.consume(); openPublicProfile(seller); });
        }
        sellerRow.getChildren().addAll(lblSellerIcon, lblSellerLabel, lblSellerName);

        HBox priceTime = new HBox(40);
        VBox vPrice = new VBox();
        Label lblPriceTitle = new Label("GIÁ CAO NHẤT");
        lblPriceTitle.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px;");
        Label lblPriceValue = new Label(price + "đ");
        lblPriceValue.setStyle("-fx-text-fill: #D00000; -fx-font-size: 20px; -fx-font-weight: 900;");
        vPrice.getChildren().addAll(lblPriceTitle, lblPriceValue);

        VBox vTime = new VBox();
        Label lblTimeTitle = new Label("THỜI GIAN CÒN LẠI");
        lblTimeTitle.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px;");
        Label lblTimeValue = new Label("Đang tính toán...");
        lblTimeValue.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: 900;");
        vTime.getChildren().addAll(lblTimeTitle, lblTimeValue);

        // ==========================================
        // KHỞI TẠO ĐỒNG HỒ ĐẾM NGƯỢC THỜI GIAN THỰC
        // ==========================================
        try {
            // Xử lý chuỗi thời gian từ Server (Cắt bỏ phần ".0" mili-giây nếu có)
            String cleanTime = time.contains(".") ? time.substring(0, time.indexOf(".")) : time;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime endTime = LocalDateTime.parse(cleanTime, formatter);

            // Tạo một Timeline lặp lại mỗi 1 giây (1000ms)
            Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                LocalDateTime now = LocalDateTime.now();
                java.time.Duration duration = java.time.Duration.between(now, endTime);

                if (duration.isNegative() || duration.isZero()) {
                    lblTimeValue.setText("ĐÃ KẾT THÚC");
                    lblTimeValue.setStyle("-fx-text-fill: #ff4d4d; -fx-font-size: 18px; -fx-font-weight: 900;");
                    // (Tùy chọn) Bạn có thể disable nút bấm ở đây
                } else {
                    long totalSeconds = duration.getSeconds();
                    long days = totalSeconds / (3600 * 24);
                    long hours = (totalSeconds % (3600 * 24)) / 3600;
                    long minutes = (totalSeconds % 3600) / 60;
                    long seconds = totalSeconds % 60;

                    String timeStr;
                    if (days > 0) {
                        timeStr = String.format("%d ngày %02d:%02d:%02d", days, hours, minutes, seconds);
                    } else {
                        timeStr = String.format("%02d:%02d:%02d", hours, minutes, seconds);
                        // Đổi sang màu vàng cam nếu chỉ còn dưới 1 tiếng
                        if (hours == 0)
                            lblTimeValue.setStyle("-fx-text-fill: #ffb703; -fx-font-size: 18px; -fx-font-weight: 900;");
                    }
                    lblTimeValue.setText(timeStr);
                }
            }));
            timeline.setCycleCount(Timeline.INDEFINITE); // Chạy vô hạn
            timeline.play(); // Bắt đầu đếm!

        } catch (Exception e) {
            lblTimeValue.setText("Lỗi hiển thị");
        }
        // ==========================================

        priceTime.getChildren().addAll(vPrice, vTime);
        info.getChildren().addAll(lblName, sellerRow, priceTime);

        // 3. Nút
        Button btnDetail = new Button("XEM\nCHI TIẾT");
        btnDetail.setPrefSize(100, 50);
        btnDetail.getStyleClass().add("neo-btn-white");
        btnDetail.setStyle("-fx-text-alignment: center;");
        btnDetail.setOnAction(event -> card.getOnMouseClicked().handle(null));
        card.getChildren().addAll(imageContainer, info, btnDetail);

        Button btnSave = new Button("LƯU");

        // Thiết lập trạng thái ban đầu dựa trên danh sách đã lưu
        if (savedProductIds.contains(id)) {
            btnSave.setStyle("-fx-background-color: #facc15; -fx-text-fill: black; -fx-font-weight: bold;");
        } else {
            btnSave.setStyle("-fx-background-color: #334155; -fx-text-fill: white;");
        }

        btnSave.setOnAction(e -> {
            if (savedProductIds.contains(id)) {
                savedProductIds.remove(id);
                persistSavedProducts();
                btnSave.setStyle("-fx-background-color: #334155; -fx-text-fill: white;");
                if (currentFilter.equals("SAVED")) {
                    loadLiveAuctions();
                }
            } else {
                savedProductIds.add(id);
                persistSavedProducts();
                btnSave.setStyle("-fx-background-color: #facc15; -fx-text-fill: black; -fx-font-weight: bold;");
            }
        });
        card.getChildren().add(btnSave);

        // Nút báo cáo sản phẩm
        Button btnReport = new Button("🚩");
        btnReport.setStyle("-fx-background-color: transparent; -fx-text-fill: #555;" +
                           "-fx-font-size: 14px; -fx-cursor: hand; -fx-border-color: transparent;");
        btnReport.setOnAction(e -> {
            e.consume();
            ReportUtils.reportProduct(rootStackPane, id, name);
        });
        btnReport.setOnMouseEntered(e -> btnReport.setStyle(
                "-fx-background-color: rgba(208,0,0,0.1); -fx-text-fill: #D00000;" +
                "-fx-font-size: 14px; -fx-cursor: hand; -fx-border-color: transparent;"));
        btnReport.setOnMouseExited(e -> btnReport.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: #555;" +
                "-fx-font-size: 14px; -fx-cursor: hand; -fx-border-color: transparent;"));
        card.getChildren().add(btnReport);

        return card;
    }

    // --- HÀM XỬ LÝ KHI BẤM NÚT "ĐẶT GIÁ NGAY" ---
    @FXML
    void handlePlaceBid(ActionEvent event) {
        if (selectedProductId == -1) {
            showBidResultPopup(false, "Vui lòng chọn một sản phẩm trước khi đặt giá!");
            return;
        }

        try {
            long bidAmount = Long.parseLong(txtBidAmount.getText().trim());

            // Gửi lệnh lên Server
            try (Socket socket = com.uet.auction.client.ServerConfig.connect(); // Đổi IP nếu chạy 2 máy
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                // Cú pháp: PLACE_BID ; ID_Sản_Phẩm ; Giá_Mới ; Tên_Người_Dùng
                out.println("PLACE_BID;" + selectedProductId + ";" + UserSession.currentUser + ";"
                        + txtBidAmount.getText().trim());
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS")) {
                    String msg = com.uet.auction.client.ServerConfig.payload(response);
                    showBidResultPopup(true, msg);
                    loadLiveAuctions();
                    loadBalance();
                    loadBidHistory(selectedProductId);
                } else if (response != null && response.startsWith("FAIL")) {
                    showBidResultPopup(false, com.uet.auction.client.ServerConfig.payload(response));
                }

            }
        } catch (NumberFormatException e) {
            showToast("✕ Số tiền không hợp lệ! Vui lòng nhập lại.", true);
        } catch (Exception e) {
            showToast("✕ Không thể kết nối đến máy chủ.", true);
        }
    }


    private void showToast(String message, boolean isError) {
        Platform.runLater(() -> {
            HBox toast = new HBox(12);
            toast.setAlignment(Pos.CENTER_LEFT);
            toast.setStyle(
                (isError ? "-fx-background-color: #d00000;" : "-fx-background-color: #1a472a;")
                + " -fx-border-color: black; -fx-border-width: 3px; -fx-padding: 14px 20px;"
                + " -fx-effect: dropshadow(one-pass-box, black, 0, 1.0, 4, 4); -fx-min-width: 320px; -fx-max-width: 500px;"
            );
            Label icon = new Label(isError ? "✕" : "✔");
            icon.setStyle("-fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 16px;");
            Label msg = new Label(message);
            msg.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold; -fx-wrap-text: true;");
            msg.setMaxWidth(420);
            toast.getChildren().addAll(icon, msg);
            StackPane.setAlignment(toast, Pos.CENTER);
            rootStackPane.getChildren().add(toast);
            Timeline dismiss = new Timeline(new KeyFrame(Duration.seconds(3), e -> rootStackPane.getChildren().remove(toast)));
            dismiss.play();
        });
    }

    private void showBidResultPopup(boolean success, String message) {
        Platform.runLater(() -> {
            String accentColor  = success ? "#4ade80" : "#D00000";
            String headerBg     = success ? "#0d1f0d" : "#2d0505";
            String iconText     = success ? "✔" : "✕";
            String titleText    = success ? "ĐẶT GIÁ THÀNH CÔNG" : "ĐẶT GIÁ THẤT BẠI";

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
            lblIcon.setStyle("-fx-font-size: 44px; -fx-text-fill: " + accentColor + ";");
            Label lblTag = new Label(titleText);
            lblTag.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " +
                            (success ? "#0d1f0d" : "white") +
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
            body.getChildren().add(lblMsg);

            // Footer button
            HBox footer = new HBox();
            footer.setAlignment(Pos.CENTER);
            footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black;" +
                            "-fx-border-width: 3px 0 0 0; -fx-padding: 14px;");
            Button btnClose = new Button("✔  ĐÃ HIỂU");
            btnClose.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " +
                              (success ? "#0d1f0d" : "white") +
                              "; -fx-font-weight: 900; -fx-font-size: 13px;" +
                              "-fx-border-color: black; -fx-border-width: 3px;" +
                              "-fx-padding: 10 40; -fx-cursor: hand;");
            footer.getChildren().add(btnClose);

            // Bottom gradient bar
            javafx.scene.layout.Region bottomBar = new javafx.scene.layout.Region();
            bottomBar.setPrefHeight(7);
            bottomBar.setStyle("-fx-background-color: linear-gradient(to right, black, " + accentColor + ", black);");

            popup.getChildren().addAll(header, body, footer, bottomBar);

            StackPane dimmer = new StackPane(popup);
            dimmer.setAlignment(Pos.CENTER);
            dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.75);");
            rootStackPane.getChildren().add(dimmer);

            btnClose.setOnAction(ev -> rootStackPane.getChildren().remove(dimmer));

            // Tự động đóng sau 4 giây
            Timeline autoClose = new Timeline(
                new KeyFrame(Duration.seconds(4), ev -> rootStackPane.getChildren().remove(dimmer)));
            autoClose.play();
        });
    }

    private void addAmount(long amountToAdd) {
        try {
            long current = Long.parseLong(txtBidAmount.getText().trim());
            txtBidAmount.setText(String.valueOf(current + amountToAdd));
        } catch (Exception e) {
            txtBidAmount.setText(String.valueOf(selectedProductCurrentPrice + amountToAdd));
        }
    }

    @FXML
    void add100K(ActionEvent event) {
        addAmount(100000);
    }

    @FXML
    void add500K(ActionEvent event) {
        addAmount(500000);
    }

    @FXML
    void add1M(ActionEvent event) {
        addAmount(1000000);
    }

    @FXML
    void handleLogout(javafx.event.Event event) {
        try {
            // 🔴 TIÊU DIỆT CÁC TIẾN TRÌNH NGẦM TRƯỚC KHI CHUYỂN TRANG
            if (balanceTimer != null) balanceTimer.stop();
            if (auctionTimer != null) auctionTimer.stop();
            if (chatRefreshTimer != null) chatRefreshTimer.stop();
            // 1. Xóa sạch thông tin phiên đăng nhập
            UserSession.currentUser = "";
            UserSession.role = "";

            // 2. Tải lại file giao diện Đăng nhập
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
            javafx.scene.Parent root = loader.load();

            // 3. Lấy Stage hiện tại và thay thế Scene
            // Cách lấy stage từ sự kiện ActionEvent:
            javafx.stage.Stage stage = (javafx.stage.Stage) ((javafx.scene.Node) event.getSource()).getScene()
                    .getWindow();

            stage.setMaximized(false);
            stage.setScene(new javafx.scene.Scene(root));
            stage.setTitle("BIDDINGXXX - Đăng nhập hệ thống");
            stage.centerOnScreen();

            System.out.println("Đã đăng xuất thành công!");
        } catch (Exception e) {
            System.err.println("Lỗi khi đăng xuất: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void loadBalance() {
        loadBalanceRealTime();
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_BALANCE;" + UserSession.currentUser);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String balanceVal = com.uet.auction.client.ServerConfig.payload(response);

                    // Cập nhật giao diện phải dùng Platform.runLater
                    Platform.runLater(() -> {
                        lblBalance.setText(balanceVal + " VNĐ");
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    // Gắn hàm này vào Nút "NẠP TIỀN" bên FXML
    @FXML
    private void loadBalanceRealTime() {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_BALANCE;" + UserSession.currentUser);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String currentBalance = com.uet.auction.client.ServerConfig.payload(response);

                    // CHỈ CẬP NHẬT KHI SỐ TIỀN KHÁC VỚI LẦN TRƯỚC
                    if (!currentBalance.equals(lastBalanceData)) {
                        lastBalanceData = currentBalance; // Cập nhật bộ nhớ đệm

                        Platform.runLater(() -> {
                            lblBalance.setText(currentBalance + " VNĐ");

                            // Hiệu ứng nhẹ: Chớp xanh khi tiền tăng lên
                            lblBalance.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900; -fx-font-size: 18px;");
                        });
                    }
                }
            } catch (Exception e) {
                // Không in lỗi ra terminal mỗi 2 giây để tránh rác log nếu server sập
            }
        }).start();
    }

    // ============================================================
    // TẢI VÀ VẼ LỊCH SỬ ĐẤU GIÁ
    // ============================================================
    private void loadBidHistory(int productId) {
        new Thread(() -> {
            // Thay bằng IP Server của bạn
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_BID_HISTORY;" + productId);
                String response = in.readLine();

                Platform.runLater(() -> {
                    vboxBidHistory.getChildren().clear(); // Dọn dẹp lịch sử cũ

                    if (response != null && response.startsWith("SUCCESS;")) {
                        String data = response.length() > 8 ? response.substring(8) : "";

                        // Nếu chưa có ai đặt giá
                        if (data.isEmpty()) {
                            Label empty = new Label("Chưa có lượt đặt giá nào.");
                            empty.setStyle("-fx-text-fill: #888; -fx-font-size: 11px; -fx-font-style: italic;");
                            vboxBidHistory.getChildren().add(empty);
                            return;
                        }

                        // Vẽ từng dòng lịch sử
                        String[] bids = data.split(";");
                        for (String bid : bids) {
                            String[] info = bid.split(",");
                            if (info.length >= 3) {
                                String bidder = info[0];
                                String price = String.format("%,d", Long.parseLong(info[1])).replace(",", ".") + " VNĐ";
                                String time = info[2]; // Có dạng "HH:mm:ss dd/MM/yyyy"

                                // Khung của 1 dòng lịch sử
                                HBox row = new HBox(10);
                                row.setStyle(
                                        "-fx-border-color: rgba(255,255,255,0.1); -fx-border-width: 0 0 1px 0; -fx-padding: 8 0;");
                                row.setAlignment(Pos.CENTER_LEFT);

                                // Cột 1: Hiển thị Ngày Giờ (Tách thành 2 dòng cho đẹp)
                                VBox timeBox = new VBox(2);
                                String[] timeParts = time.split(" ");
                                Label lblTime = new Label(timeParts[0]); // Giờ phút giây
                                lblTime.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px; -fx-font-weight: bold;");
                                Label lblDate = new Label(timeParts.length > 1 ? timeParts[1] : ""); // Ngày tháng năm
                                lblDate.setStyle("-fx-text-fill: #888; -fx-font-size: 9px;");
                                timeBox.getChildren().addAll(lblTime, lblDate);

                                // Cột 2: Tên người đặt giá
                                Label lblBidder = new Label(bidder);
                                lblBidder.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12px; -fx-cursor: hand;");
                                lblBidder.setMaxWidth(Double.MAX_VALUE);
                                HBox.setHgrow(lblBidder, Priority.ALWAYS);
                                final String bidderName = bidder;
                                lblBidder.setOnMouseClicked(ev -> openPublicProfile(bidderName));

                                // Cột 3: Giá tiền
                                Label lblPrice = new Label(price);
                                lblPrice.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900; -fx-font-size: 13px;");

                                row.getChildren().addAll(timeBox, lblBidder, lblPrice);
                                vboxBidHistory.getChildren().add(row);
                            }
                        }
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }


    // --- 1. CÁC HÀM XỬ LÝ SỰ KIỆN NÚT BẤM ---
    @FXML
    void handleRequestDeposit(ActionEvent event) {
        openFinancePopup("DEPOSIT");
    }

    @FXML
    void handleRequestWithdraw(ActionEvent event) {
        openFinancePopup("WITHDRAW");
    }

    // --- 2. HÀM MỞ GIAO DIỆN POPUP TÙY CHỈNH ---
    private void openFinancePopup(String type) {
        try {
            // 1. Load giao diện Popup
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/FinancePopup.fxml"));
            VBox popupContent = loader.load();
            popupContent.setMaxSize(500, 600); // Giới hạn kích thước để nó không choán hết màn hình

            // 2. Tìm các thành phần (giữ nguyên logic cũ của bạn)
            Label lblTitle = (Label) popupContent.lookup("#lblPopupTitle");
            Label lblCurrentBal = (Label) popupContent.lookup("#lblCurrentBalance");
            TextField txtAmount = (TextField) popupContent.lookup("#txtPopupAmount");
            ComboBox<String> cbMethod = (ComboBox<String>) popupContent.lookup("#cbPaymentMethod");
            Button btnConfirm = (Button) popupContent.lookup("#btnPopupConfirm");
            Button btnCancel = (Button) popupContent.lookup("#btnPopupCancel");

            lblTitle.setText(type.equals("DEPOSIT") ? "NẠP TIỀN VÀO VÍ" : "RÚT TIỀN KHỎI VÍ");
            lblCurrentBal.setText(lblBalance.getText());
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

            // 3. Tạo lớp nền mờ (Dimmer) bao phủ toàn bộ cửa sổ
            StackPane dimmer = new StackPane();
            dimmer.setStyle("-fx-background-color: rgba(0, 0, 0, 0.75);"); // Làm tối nền phía sau
            dimmer.getChildren().add(popupContent); // Đặt popup vào giữa lớp nền mờ

            // 4. Đưa lớp mờ này vào StackPane chính của Home
            rootStackPane.getChildren().add(dimmer);

            // 5. Xử lý đóng Popup (Xóa lớp dimmer khỏi StackPane)
            btnCancel.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));

            btnConfirm.setOnAction(e -> {
                String amountStr = txtAmount.getText().trim();
                if (!amountStr.isEmpty()) {
                    try {
                        long amount = Long.parseLong(amountStr);
                        sendFinanceRequest(type.equals("DEPOSIT") ? "REQUEST_DEPOSIT" : "REQUEST_WITHDRAW", amountStr);
                        rootStackPane.getChildren().remove(dimmer); // Đóng sau khi xác nhận
                    } catch (NumberFormatException ex) {
                        txtAmount.setStyle("-fx-border-color: #ff4d4d; -fx-background-color: #1a0a0a;");
                    }
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // --- 3. HÀM GỬI LỆNH LÊN SERVER ---
    private void sendFinanceRequest(String command, String amount) {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                // Gửi: COMMAND;username;amount
                out.println(command + ";" + UserSession.currentUser + ";" + amount);
                String response = in.readLine();

                Platform.runLater(() -> {
                    if (response != null && response.startsWith("SUCCESS")) {
                        Alert alert = new Alert(Alert.AlertType.INFORMATION);
                        alert.setTitle("Thành công");
                        alert.setHeaderText(null);
                        alert.setContentText(com.uet.auction.client.ServerConfig.payload(response));
                        alert.showAndWait();
                    } else {
                        Alert alert = new Alert(Alert.AlertType.ERROR);
                        alert.setTitle("Lỗi");
                        alert.setContentText(response != null ? com.uet.auction.client.ServerConfig.payload(response) : "Không phản hồi từ Server");
                        alert.showAndWait();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void resetTabStyles() {
        Label[] tabs = { lblActiveCount, lblEndingSoon, lblSaved };
        for (Label tab : tabs) {
            // Xóa class active
            tab.getStyleClass().remove("tab-active");
            // Thêm class inactive nếu chưa có
            if (!tab.getStyleClass().contains("tab-inactive")) {
                tab.getStyleClass().add("tab-inactive");
            }
        }
    }

    // ========================================================
    // TAB 1: ĐANG DIỄN RA
    // ========================================================
    @FXML
    void handleShowAll(MouseEvent event) {
        currentFilter = "ALL";

        resetTabStyles(); // Tắt màu tất cả các tab trước

        // Bật sáng tab hiện tại
        lblActiveCount.getStyleClass().remove("tab-inactive");
        if (!lblActiveCount.getStyleClass().contains("tab-active")) {
            lblActiveCount.getStyleClass().add("tab-active");
        }

        lastAuctionData = ""; // Ép tải lại danh sách
        loadLiveAuctions();
    }

    // ========================================================
    // TAB 2: SẮP KẾT THÚC
    // ========================================================
    @FXML
    void handleShowEndingSoon(MouseEvent event) {
        currentFilter = "ENDING_SOON";

        resetTabStyles(); // Tắt màu tất cả các tab trước

        // Bật sáng tab hiện tại
        lblEndingSoon.getStyleClass().remove("tab-inactive");
        if (!lblEndingSoon.getStyleClass().contains("tab-active")) {
            lblEndingSoon.getStyleClass().add("tab-active");
        }

        lastAuctionData = ""; // Ép tải lại danh sách
        loadLiveAuctions();
    }

    // ========================================================
    // TAB 3: ĐÃ LƯU
    // ========================================================
    @FXML
    void handleShowSaved(MouseEvent event) {
        currentFilter = "SAVED";

        resetTabStyles(); // Tắt màu tất cả các tab trước

        // Bật sáng tab hiện tại
        lblSaved.getStyleClass().remove("tab-inactive");
        if (!lblSaved.getStyleClass().contains("tab-active")) {
            lblSaved.getStyleClass().add("tab-active");
        }

        lastAuctionData = ""; // Ép tải lại danh sách
        loadLiveAuctions();
    }

    // Nút Menu Lịch Sử Đấu Giá (Gắn sự kiện onMouseClicked vào nút ở file FXML)
    @FXML
    void handleMenuHistoryClick(MouseEvent event) {
        currentScreen = "HISTORY";
        hideChatPane();
        resetSidebarStyles();
        btnMenuHistory.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");

        if (lblMainTitle != null)
            lblMainTitle.setText("LỊCH SỬ PHIÊN ĐẤU GIÁ ĐÃ THAM GIA");
        if (hboxTabs != null) {
            hboxTabs.setVisible(false);
            hboxTabs.setManaged(false);
        }

        // Ẩn cột bên phải khi không ở Trang chủ
        if (vboxRightPanel != null) {
            vboxRightPanel.setVisible(false);
            vboxRightPanel.setManaged(false);
        }

        loadParticipatedHistory();
    }

    private void loadParticipatedHistory() {
        // Luôn hiện loading vì đây là lần load tường minh (không phải timer)
        if (vboxAuctionList != null) {
            vboxAuctionList.getChildren().clear();
            vboxAuctionList.getChildren().add(createLoadingNode());
        }
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_PARTICIPATED_AUCTIONS;" + UserSession.currentUser);
                String response = in.readLine();

                Platform.runLater(() -> {
                    vboxAuctionList.getChildren().clear();

                    if (response != null && response.startsWith("SUCCESS;")) {
                        String data = response.length() > 8 ? response.substring(8) : "";
                        if (data.isEmpty()) {
                            Label lbl = new Label("Bạn chưa tham gia phiên đấu giá nào.");
                            lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 13px; -fx-font-style: italic;");
                            VBox empty = new VBox(lbl);
                            empty.setAlignment(Pos.CENTER);
                            empty.setStyle("-fx-padding: 50px;");
                            vboxAuctionList.getChildren().add(empty);
                            return;
                        }

                        String[] items = data.split(";", -1);
                        for (String itemStr : items) {
                            if (itemStr.trim().isEmpty())
                                continue;
                            String[] p = itemStr.split("#", -1);

                            if (p.length >= 10) {
                                HBox historyCard = createHistoryCard(
                                        p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9]);
                                vboxAuctionList.getChildren().add(historyCard);
                            }
                        }
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    // Hàm tạo THẺ LỊCH SỬ SẢN PHẨM
    private HBox createHistoryCard(String id, String name, String img, String cat, String details,
            String startPrice, String endTime, String myBid, String topBidder, String status) {

        HBox card = new HBox(15);
        card.setStyle(
                "-fx-background-color: #1a1a2e; -fx-border-color: #444; -fx-border-width: 1px; -fx-padding: 15px; -fx-background-radius: 5px;");
        card.setAlignment(Pos.CENTER_LEFT);

        // Khối thông tin cơ bản
        VBox infoBox = new VBox(5);
        infoBox.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(infoBox, Priority.ALWAYS);
        Label lblName = new Label(name + " (#" + id + ")");
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        Label lblTime = new Label("Kết thúc lúc: " + endTime);
        lblTime.setStyle("-fx-text-fill: #aaa; -fx-font-size: 11px;");
        Label lblMyBid = new Label("Giá bạn đã cược: " + String.format("%,d", Long.parseLong(myBid)).replace(",", ".") + "đ");
        lblMyBid.setStyle("-fx-text-fill: #38bdf8; -fx-font-weight: bold;");
        infoBox.getChildren().addAll(lblName, lblTime, lblMyBid);

        // Khối KẾT QUẢ (THẮNG / THUA / ĐANG DIỄN RA)
        Label lblResult = new Label();
        lblResult.setPrefWidth(120);
        lblResult.setAlignment(Pos.CENTER);
        if (status.equals("COMPLETED")) {
            if (topBidder.equals(UserSession.currentUser)) {
                lblResult.setText("🏆 CHIẾN THẮNG");
                lblResult.setStyle(
                        "-fx-background-color: rgba(74, 222, 128, 0.2); -fx-text-fill: #4ade80; -fx-padding: 5 10; -fx-background-radius: 3px; -fx-font-weight: bold;");
            } else {
                lblResult.setText("❌ THẤT BẠI");
                lblResult.setStyle(
                        "-fx-background-color: rgba(208, 0, 0, 0.2); -fx-text-fill: #D00000; -fx-padding: 5 10; -fx-background-radius: 3px; -fx-font-weight: bold;");
            }
        } else {
            lblResult.setText("⏳ ĐANG DIỄN RA");
            lblResult.setStyle(
                    "-fx-background-color: rgba(234, 179, 8, 0.2); -fx-text-fill: #eab308; -fx-padding: 5 10; -fx-background-radius: 3px; -fx-font-weight: bold;");
        }

        // Nút XEM CHI TIẾT
        Button btnView = new Button("XEM CHI TIẾT");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: bold; -fx-cursor: hand;");
        btnView.setOnAction(e -> {
            // Khi bấm vào, sẽ update bảng bên phải
            showHistoryDetailsOnRightPanel(id, name, cat, details, myBid, endTime);
        });

        card.getChildren().addAll(infoBox, lblResult, btnView);
        return card;
    }

    private void showHistoryDetailsOnRightPanel(String id, String name, String cat, String details, String myBid,
            String endTime) {
        if (vboxRightPanel != null)
            vboxRightPanel.setVisible(true);

        if (lblRightPanelTitle != null)
            lblRightPanelTitle.setText("LỊCH SỬ ĐẶT GIÁ CHI TIẾT");
        if (lblRightSessionId != null)
            lblRightSessionId.setText("MÃ PHIÊN: #" + id);

        if (lblProductName != null)
            lblProductName.setText(name);
        if (lblCategory != null)
            lblCategory.setText("DANH MỤC: " + cat);

        // 🔴 XỬ LÝ HIỂN THỊ CHI TIẾT THEO TỪNG LOẠI SẢN PHẨM
        if (lblSpecificDetails != null) {
            String[] parts = details.split("\\|"); // Tách chuỗi theo dấu |
            StringBuilder sb = new StringBuilder();

            switch (cat.toUpperCase()) {
                case "VEHICLE": // Nếu là phương tiện
                    if (parts.length >= 2) {
                        sb.append("• Động cơ: ").append(parts[0]).append("\n");
                        sb.append("• Số km đã đi: ").append(parts[1]).append(" km");
                    }
                    break;

                case "ELECTRONICS": // Nếu là đồ điện tử
                    if (parts.length >= 2) {
                        sb.append("• Hãng sản xuất: ").append(parts[0]).append("\n");
                        sb.append("• Thời gian bảo hành: ").append(parts[1]).append(" tháng");
                    }
                    break;

                case "ART":
                    if (parts.length >= 2) {
                        sb.append("• Tác giả: ").append(parts[0]).append("\n");
                        sb.append("• Năm sáng tác: ").append(parts[1]);
                    }
                    break;

                case "ANTIQUE":
                    if (parts.length >= 2) {
                        sb.append("• Thời kỳ: ").append(parts[0]).append("\n");
                        sb.append("• Chất liệu: ").append(parts[1]);
                    }
                    break;

                case "GENERAL":
                default:
                    if (parts.length >= 2) {
                        sb.append("• Mô tả: ").append(parts[0]).append("\n");
                        sb.append("• Tình trạng: ").append(parts[1]);
                    } else if (parts.length == 1) {
                        sb.append("• Mô tả: ").append(parts[0]);
                    }
                    break;
            }
            lblSpecificDetails.setText(sb.toString());
        }

        // Ẩn các thành phần không cần thiết ở chế độ xem lịch sử
        if (hboxPriceAndTime != null) {
            hboxPriceAndTime.setVisible(false);
            hboxPriceAndTime.setManaged(false);
        }
        if (vboxBidActionArea != null) {
            vboxBidActionArea.setVisible(false);
            vboxBidActionArea.setManaged(false);
        }

        loadBidHistory(Integer.parseInt(id));
    }

    // ============================================================
    // NÚT MENU TRANG CHỦ (QUAY LẠI SÀN ĐẤU GIÁ)
    // ============================================================
    private void hideChatPane() {
        if (chatPane != null) { chatPane.setVisible(false); chatPane.setManaged(false); }
        if (chatRefreshTimer != null) { chatRefreshTimer.stop(); }
        if (hboxCatFilters != null) { hboxCatFilters.setVisible(true); hboxCatFilters.setManaged(true); }
        if (scrollAuctionList != null) { scrollAuctionList.setVisible(true); scrollAuctionList.setManaged(true); }
    }

    @FXML
    void handleMenuHomeClick(MouseEvent event) {
        currentScreen = "HOME";
        hideChatPane();
        resetSidebarStyles();
        btnMenuHome.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");
        if (lblMainTitle != null)
            lblMainTitle.setText("SÀN ĐẤU GIÁ TRỰC TUYẾN");
        if (hboxTabs != null) {
            hboxTabs.setVisible(true);
            hboxTabs.setManaged(true);
        }

        // --- KHÔI PHỤC TOÀN BỘ TRẠNG THÁI CỘT PHẢI ---
        if (vboxRightPanel != null) {
            vboxRightPanel.setVisible(true);
            vboxRightPanel.setManaged(true);
        }
        if (lblRightPanelTitle != null)
            lblRightPanelTitle.setText("BẢNG ĐIỀU KHIỂN ĐẶT GIÁ");
        if (lblRightSessionId != null)
            lblRightSessionId.setText("MÃ PHIÊN: CHƯA CHỌN");

        // Bật lại ô Giá và Thời gian
        if (hboxPriceAndTime != null) {
            hboxPriceAndTime.setVisible(true);
            hboxPriceAndTime.setManaged(true);
        }

        // Bật lại khu vực Đặt giá
        if (vboxBidActionArea != null) {
            vboxBidActionArea.setVisible(true);
            vboxBidActionArea.setManaged(true);
        }

        // Làm sạch ô lịch sử đấu giá
        if (vboxBidHistory != null) {
            vboxBidHistory.getChildren().clear();
            Label empty = new Label("Chưa có dữ liệu");
            empty.setStyle("-fx-text-fill: #888; -fx-font-size: 10px; -fx-font-style: italic;");
            vboxBidHistory.getChildren().add(empty);
        }

        selectedProductId = -1;
        currentFilter = "ALL";
        categoryFilter = "ALL";
        resetTabStyles();
        if (lblActiveCount != null) {
            lblActiveCount.getStyleClass().remove("tab-inactive");
            if (!lblActiveCount.getStyleClass().contains("tab-active"))
                lblActiveCount.getStyleClass().add("tab-active");
        }
        setCatFilterActive(btnCatFilterAll);

        // Xóa ngay danh sách cũ (kể cả thẻ lịch sử) trước khi tải lại
        if (vboxAuctionList != null) {
            vboxAuctionList.getChildren().clear();
        }

        lastAuctionData = "";
        loadLiveAuctions();
    }

    private void resetSidebarStyles() {
        String def = "-fx-background-color: transparent; -fx-padding: 10; -fx-cursor: hand;";
        btnMenuHome.setStyle(def);
        btnMenuHistory.setStyle(def);
        if (btnMenuSupport != null)  btnMenuSupport.setStyle(def);
        if (btnMenuProfile != null)  btnMenuProfile.setStyle(def);
    }

    @FXML
    void handleMenuProfileClick(javafx.scene.input.MouseEvent event) {
        try {
            // Lưu lại trạng thái màn hình hiện tại trước khi mở profile
            final String savedScreen = currentScreen;

            if (balanceTimer != null) balanceTimer.stop();
            if (auctionTimer != null) auctionTimer.stop();
            if (chatRefreshTimer != null) chatRefreshTimer.stop();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/ProfilePage.fxml"));
            Parent profileRoot = loader.load();

            // Phủ toàn bộ màn hình hiện tại (không đổi scene, không resize cửa sổ)
            if (profileRoot instanceof javafx.scene.layout.Region r) {
                r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                r.setPrefSize(javafx.scene.layout.Region.USE_COMPUTED_SIZE,
                              javafx.scene.layout.Region.USE_COMPUTED_SIZE);
            }
            rootStackPane.getChildren().add(profileRoot);
            resetSidebarStyles();
            if (btnMenuProfile != null)
                btnMenuProfile.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");

            // Callback đóng overlay: khôi phục đúng màn hình trước đó
            com.uet.auction.client.controller.ProfileController pc = loader.getController();
            pc.setOnClose(() -> {
                rootStackPane.getChildren().remove(profileRoot);
                restoreAfterProfile(savedScreen);
            });
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ============================================================
    // MỞ TRANG CÁ NHÂN CÔNG KHAI (bấm vào tên người dùng)
    // ============================================================
    void openPublicProfile(String targetUsername) {
        if (targetUsername == null || targetUsername.isEmpty() || targetUsername.equals("---")) return;
        if (targetUsername.equals(UserSession.currentUser)) {
            // Bấm vào chính mình → mở trang cá nhân riêng
            handleMenuProfileClick(null);
            return;
        }
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/PublicProfilePage.fxml"));
            javafx.scene.Parent profileRoot = loader.load();
            if (profileRoot instanceof javafx.scene.layout.Region r) {
                r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                r.setPrefSize(javafx.scene.layout.Region.USE_COMPUTED_SIZE,
                              javafx.scene.layout.Region.USE_COMPUTED_SIZE);
            }
            PublicProfileController pc = loader.getController();
            pc.setTarget(targetUsername, UserSession.role,
                    () -> rootStackPane.getChildren().remove(profileRoot));
            rootStackPane.getChildren().add(profileRoot);
            pc.loadPublicProfile();
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Khôi phục màn hình đúng sau khi đóng profile overlay */
    private void restoreAfterProfile(String savedScreen) {
        resetSidebarStyles();
        switch (savedScreen) {
            case "CHAT":
                // Quay về trang hỗ trợ
                if (btnMenuSupport != null)
                    btnMenuSupport.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");
                chatRefreshTimer = new Timeline(new KeyFrame(Duration.seconds(3), ev -> loadChatMessages()));
                chatRefreshTimer.setCycleCount(Timeline.INDEFINITE);
                chatRefreshTimer.play();
                break;
            case "HISTORY":
                // Quay về lịch sử đấu giá
                if (btnMenuHistory != null)
                    btnMenuHistory.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");
                break;
            default:
                // Quay về trang chủ (HOME)
                currentScreen = "HOME";
                if (btnMenuHome != null)
                    btnMenuHome.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");
                if (vboxRightPanel != null) { vboxRightPanel.setVisible(true); vboxRightPanel.setManaged(true); }
                balanceTimer = new Timeline(new KeyFrame(Duration.seconds(2), e -> loadBalanceRealTime()));
                balanceTimer.setCycleCount(Timeline.INDEFINITE);
                balanceTimer.play();
                auctionTimer = new Timeline(new KeyFrame(Duration.seconds(2), e -> loadLiveAuctions()));
                auctionTimer.setCycleCount(Timeline.INDEFINITE);
                auctionTimer.play();
                break;
        }
    }

    @FXML
    void handleMenuSupportClick(javafx.scene.input.MouseEvent event) {
        currentScreen = "CHAT";
        resetSidebarStyles();
        if (btnMenuSupport != null)
            btnMenuSupport.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");
        if (lblMainTitle != null) lblMainTitle.setText("HỖ TRỢ KHÁCH HÀNG");
        if (hboxTabs != null) { hboxTabs.setVisible(false); hboxTabs.setManaged(false); }
        if (hboxCatFilters != null) { hboxCatFilters.setVisible(false); hboxCatFilters.setManaged(false); }
        if (scrollAuctionList != null) { scrollAuctionList.setVisible(false); scrollAuctionList.setManaged(false); }
        if (vboxRightPanel != null) { vboxRightPanel.setVisible(false); vboxRightPanel.setManaged(false); }
        if (chatPane != null) { chatPane.setVisible(true); chatPane.setManaged(true); }
        if (chatRefreshTimer != null) chatRefreshTimer.stop();
        chatRefreshTimer = new Timeline(new KeyFrame(Duration.seconds(3), ev -> loadChatMessages()));
        chatRefreshTimer.setCycleCount(Timeline.INDEFINITE);
        chatRefreshTimer.play();
        loadChatMessages();
    }

    private void loadChatMessages() {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 java.io.PrintWriter out = new java.io.PrintWriter(socket.getOutputStream(), true);
                 java.io.BufferedReader in = new java.io.BufferedReader(
                         new java.io.InputStreamReader(socket.getInputStream()))) {
                out.println("GET_MESSAGES;" + UserSession.currentUser);
                String response = in.readLine();
                Platform.runLater(() -> {
                    if (vboxChatMessages == null) return;
                    vboxChatMessages.getChildren().clear();
                    if (response != null && response.startsWith("SUCCESS;")) {
                        String data = response.substring(8);
                        if (!data.isEmpty()) {
                            for (String entry : data.split(";")) {
                                if (entry.trim().isEmpty()) continue;
                                String[] p = entry.split("\\|", 3);
                                if (p.length < 3) continue;
                                boolean isMe = !p[0].equals("ADMIN");
                                vboxChatMessages.getChildren().add(
                                        buildChatBubble(isMe ? "Bạn" : "ADMIN", p[1], p[2], isMe));
                            }
                        }
                        if (vboxChatMessages.getChildren().isEmpty()) {
                            Label lbl = new Label("Chưa có tin nhắn. Hãy gửi câu hỏi!");
                            lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-font-style: italic;");
                            vboxChatMessages.getChildren().add(lbl);
                        }
                    }
                    if (chatScrollPane != null) chatScrollPane.setVvalue(1.0);
                });
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    @FXML void handleSendChatMessage(javafx.event.ActionEvent event) {
        if (txtChatInput == null) return;
        String msg = txtChatInput.getText().trim();
        if (msg.isEmpty()) return;
        txtChatInput.clear();
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 java.io.PrintWriter out = new java.io.PrintWriter(socket.getOutputStream(), true);
                 java.io.BufferedReader in = new java.io.BufferedReader(
                         new java.io.InputStreamReader(socket.getInputStream()))) {
                out.println("SEND_MESSAGE;" + UserSession.currentUser + ";" + msg);
                in.readLine();
                Platform.runLater(this::loadChatMessages);
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    @FXML void handleChatQuick1(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Tôi không thể đặt giá?"); }
    @FXML void handleChatQuick2(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Tiền chưa hoàn sau khi thua"); }
    @FXML void handleChatQuick3(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Phiên đấu giá không cập nhật"); }
    @FXML void handleChatQuick4(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Khiếu nại kết quả đấu giá"); }
    @FXML void handleChatQuick5(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Cần hỗ trợ kỹ thuật"); }


    private VBox buildChatBubble(String sender, String message, String time, boolean isMe) {
        VBox bubble = new VBox(2);
        bubble.setMaxWidth(420);
        // isMe = tin nhắn của user → #1a1a2e (giống bubble user bên admin)
        // !isMe = tin nhắn admin → #1a3a1a xanh lá (giống bubble admin bên admin)
        bubble.setStyle("-fx-padding: 8 14; -fx-background-radius: 8;" +
                        (isMe ? "-fx-background-color: #1a1a2e;" : "-fx-background-color: #1a3a1a;"));
        Label lblSender = new Label(sender);
        lblSender.setStyle("-fx-text-fill: " + (isMe ? "#60a5fa" : "#4ade80") +
                           "; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        lblMsg.setWrapText(true);
        lblMsg.setMaxWidth(380);
        Label lblTime = new Label(time);
        lblTime.setStyle("-fx-text-fill: #555; -fx-font-size: 9px;");
        bubble.getChildren().addAll(lblSender, lblMsg, lblTime);
        HBox wrapper = new HBox(bubble);
        wrapper.setAlignment(isMe ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return new VBox(wrapper);
    }

    // ============================================================
    // BỘ LỌC DANH MỤC SẢN PHẨM
    // ============================================================
    private void setCatFilterActive(Button active) {
        Button[] all = {btnCatFilterAll, btnCatFilterVehicle, btnCatFilterElec,
                        btnCatFilterArt, btnCatFilterAntique, btnCatFilterOther};
        for (Button b : all) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add(b == active ? "neo-btn-red" : "neo-btn-dark");
        }
    }

    @FXML void handleCatFilterAll(ActionEvent event) {
        categoryFilter = "ALL"; lastAuctionData = "";
        setCatFilterActive(btnCatFilterAll);
        loadLiveAuctions();
    }
    @FXML void handleCatFilterVehicle(ActionEvent event) {
        categoryFilter = "VEHICLE"; lastAuctionData = "";
        setCatFilterActive(btnCatFilterVehicle);
        loadLiveAuctions();
    }
    @FXML void handleCatFilterElec(ActionEvent event) {
        categoryFilter = "ELECTRONICS"; lastAuctionData = "";
        setCatFilterActive(btnCatFilterElec);
        loadLiveAuctions();
    }
    @FXML void handleCatFilterArt(ActionEvent event) {
        categoryFilter = "ART"; lastAuctionData = "";
        setCatFilterActive(btnCatFilterArt);
        loadLiveAuctions();
    }
    @FXML void handleCatFilterAntique(ActionEvent event) {
        categoryFilter = "ANTIQUE"; lastAuctionData = "";
        setCatFilterActive(btnCatFilterAntique);
        loadLiveAuctions();
    }
    @FXML void handleCatFilterOther(ActionEvent event) {
        categoryFilter = "OTHER"; lastAuctionData = "";
        setCatFilterActive(btnCatFilterOther);
        loadLiveAuctions();
    }

    // ============================================================
    // THÔNG BÁO KẾT QUẢ ĐẤU GIÁ (OVERLAY POPUP)
    // ============================================================
    public void showAuctionResult(boolean success, String productName, long price, String extra) {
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

            if (!success) {
                if (headerBar != null) headerBar.setStyle(
                        "-fx-background-color: #2d0505; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 30px;");
                if (lblIcon != null) lblIcon.setText("❌");
                if (lblResultTag != null) {
                    lblResultTag.setText("THẤT BẠI");
                    lblResultTag.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 4px 14px;");
                }
                if (lblResultTitle != null) {
                    lblResultTitle.setText("TIẾC QUÁ!");
                    lblResultTitle.setStyle("-fx-text-fill: #D00000; -fx-font-size: 42px; -fx-font-weight: 900;");
                }
                if (lblResultSub != null) lblResultSub.setText("BẠN ĐÃ THUA PHIÊN ĐẤU GIÁ NÀY");
                if (bottomBar != null) bottomBar.setStyle(
                        "-fx-background-color: linear-gradient(to right, black, #D00000, black);");
            }

            if (lblResultProd != null) lblResultProd.setText(productName);
            if (lblResultPrice != null) lblResultPrice.setText(String.format("%,d VNĐ", price).replace(",", "."));
            if (lblResultExtra != null) lblResultExtra.setText(extra);

            popupRoot.setMaxSize(520, javafx.scene.layout.Region.USE_PREF_SIZE);
            StackPane dimmer = new StackPane(popupRoot);
            dimmer.setAlignment(Pos.CENTER);
            dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.8);");
            if (btnClose != null) btnClose.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));
            rootStackPane.getChildren().add(dimmer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ============================================================
    // LƯU SẢN PHẨM — PERSIST GIỮA CÁC PHIÊN
    // ============================================================
    private void loadSavedProductIds() {
        String username = UserSession.currentUser;
        if (username == null || username.isEmpty()) return;
        try {
            java.util.prefs.Preferences prefs =
                    java.util.prefs.Preferences.userNodeForPackage(HomeController.class);
            String saved = prefs.get("saved_" + username, "");
            savedProductIds.clear();
            if (!saved.isEmpty()) {
                for (String idStr : saved.split(",")) {
                    try { savedProductIds.add(Integer.parseInt(idStr.trim())); }
                    catch (NumberFormatException ignored) {}
                }
            }
        } catch (Exception ignored) {}
    }

    private void persistSavedProducts() {
        String username = UserSession.currentUser;
        if (username == null || username.isEmpty()) return;
        try {
            java.util.prefs.Preferences prefs =
                    java.util.prefs.Preferences.userNodeForPackage(HomeController.class);
            String saved = savedProductIds.stream()
                    .map(String::valueOf)
                    .collect(java.util.stream.Collectors.joining(","));
            prefs.put("saved_" + username, saved);
            prefs.flush();
        } catch (Exception ignored) {}
    }
}