package com.uet.auction.client.controller;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.util.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.util.Duration;
import java.util.concurrent.atomic.AtomicReference;

public class HomeController extends BaseController {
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

    @FXML
    private VBox vboxRightPanel;
    @FXML
    private Label lblRightSessionId;
    @FXML
    private HBox hboxPriceAndTime;
    @FXML
    private Label lblRightPanelTitle;
    @FXML
    private VBox vboxBidActionArea;
    @FXML
    private HBox hboxTabs;
    @FXML
    private Label lblMainTitle;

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

    @FXML private HBox hboxHistoryTabs;
    @FXML private HBox hboxHistoryBackBtn;
    @FXML private Button btnAutoBid;
    @FXML private Label lblTimeLeft;
    private Timeline rightPanelCountdown;
    @FXML private Label lblHistAll;
    @FXML private Label lblHistActive;
    @FXML private Label lblHistWon;
    @FXML private Label lblHistLost;

    private int selectedProductId = -1;
    private String currentScreen = "HOME";
    private long selectedProductCurrentPrice = 0;
    private String lastBalanceData = "";
    private String lastAuctionData = "";
    private long auctionSeq = 0;   // chống stale response ghi đè giá mới hơn
    private Timeline balanceTimer;
    private Timeline auctionTimer;
    private Timeline chatRefreshTimer;
    private String currentFilter = "ALL";
    private String categoryFilter = "ALL";
    private String historyFilter = "ALL";
    private String cachedHistoryRawData = "";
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

    @Override protected StackPane getRootStackPane() { return rootStackPane; }

    @Override
    protected void stopAllTimers() {
        if (balanceTimer         != null) balanceTimer.stop();
        if (auctionTimer         != null) auctionTimer.stop();
        if (chatRefreshTimer     != null) chatRefreshTimer.stop();
        if (rightPanelCountdown  != null) rightPanelCountdown.stop();
    }

    private void startRightPanelCountdown(String endTimeStr) {
        if (rightPanelCountdown != null) rightPanelCountdown.stop();
        if (lblTimeLeft == null) return;
        try {
            String clean = endTimeStr.contains(".") ? endTimeStr.substring(0, endTimeStr.indexOf(".")) : endTimeStr;
            java.time.LocalDateTime endTime = java.time.LocalDateTime.parse(clean,
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            rightPanelCountdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                java.time.Duration d = java.time.Duration.between(java.time.LocalDateTime.now(), endTime);
                if (d.isNegative() || d.isZero()) {
                    lblTimeLeft.setText("ĐÃ KẾT THÚC");
                    lblTimeLeft.setStyle("-fx-text-fill: #ff4d4d; -fx-font-size: 18px; -fx-font-weight: 900;");
                    rightPanelCountdown.stop();
                } else {
                    long s = d.getSeconds();
                    long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
                    lblTimeLeft.setText(h > 0 ? String.format("%02d:%02d:%02d", h, m, sec)
                                              : String.format("%02d:%02d", m, sec));
                    lblTimeLeft.setStyle(h == 0
                            ? "-fx-text-fill: #ffb703; -fx-font-size: 20px; -fx-font-weight: 900;"
                            : "-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: 900;");
                }
            }));
            rightPanelCountdown.setCycleCount(Timeline.INDEFINITE);
            rightPanelCountdown.play();
        } catch (Exception ignored) {}
    }

    private void loadLiveAuctions() {
        if (vboxAuctionList != null && vboxAuctionList.getChildren().isEmpty()) {
            vboxAuctionList.getChildren().add(UIHelper.createLoadingNode());
        }
        final long mySeq = ++auctionSeq;
        ServerTask.run("GET_ALL_AUCTIONS", response -> {
            if (mySeq != auctionSeq) return; // response cũ hơn đã được áp dụng, bỏ qua
            if (!response.startsWith("SUCCESS;")) return;
            String data = response.length() > 8 ? response.substring(8) : "";
            if (!data.isEmpty() && data.equals(lastAuctionData)) return;
            lastAuctionData = data;
            if (!currentScreen.equals("HOME")) return;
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
            int activeCount = 0;
            for (String itemStr : data.split(";", -1)) {
                if (itemStr.trim().isEmpty()) continue;
                String[] p = itemStr.split("#", -1);
                if (p.length >= 7) {
                    int id = Integer.parseInt(p[0]);
                    long remainingMs = 0;
                    try {
                        java.sql.Timestamp endTime = java.sql.Timestamp.valueOf(p[3]);
                        remainingMs = endTime.getTime() - System.currentTimeMillis();
                    } catch (Exception e) {}
                    if (remainingMs > 0) activeCount++;
                    // Cập nhật giá right panel nếu sản phẩm đang được chọn thay đổi giá
                    if (id == selectedProductId) {
                        long newPrice = Long.parseLong(p[2]);
                        if (newPrice != selectedProductCurrentPrice) {
                            selectedProductCurrentPrice = newPrice;
                            if (lblCurrentPrice != null)
                                lblCurrentPrice.setText(newPrice + " VNĐ");
                            if (txtBidAmount != null && !txtBidAmount.isFocused())
                                txtBidAmount.setText(String.valueOf(newPrice + 100000));
                            loadBidHistory(id);
                            loadAutoBidStatus(id);
                        }
                    }
                    if (currentFilter.equals("ENDING_SOON") && (remainingMs > 900000 || remainingMs <= 0)) continue;
                    if (currentFilter.equals("SAVED") && !savedProductIds.contains(id)) continue;
                    if (!categoryFilter.equals("ALL")) {
                        String cat = p[5].toUpperCase();
                        if (categoryFilter.equals("OTHER")) {
                            if (cat.equals("VEHICLE") || cat.equals("ELECTRONICS") || cat.equals("ART") || cat.equals("ANTIQUE")) continue;
                        } else if (!cat.equals(categoryFilter)) continue;
                    }
                    vboxAuctionList.getChildren().add(createAuctionCard(id, p[1], Long.parseLong(p[2]), p[3], p[4], p[5], p[6], p.length > 7 ? p[7] : ""));
                }
            }
            if (lblActiveCount != null) lblActiveCount.setText("ĐANG DIỄN RA (" + activeCount + ")");
        });
    }

    private HBox createAuctionCard(int id, String name, long price, String time, String imagePath, String category,
                                   String details, String seller) {
        HBox card = new HBox(20);
        card.getStyleClass().add("auction-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-cursor: hand;");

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
            loadAutoBidStatus(id);
            startRightPanelCountdown(time);
        });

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

        VBox info = new VBox(10);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label lblName = new Label(name.toUpperCase());
        lblName.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: 900;");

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

        try {

            String cleanTime = time.contains(".") ? time.substring(0, time.indexOf(".")) : time;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime endTime = LocalDateTime.parse(cleanTime, formatter);

            Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                LocalDateTime now = LocalDateTime.now();
                java.time.Duration duration = java.time.Duration.between(now, endTime);

                if (duration.isNegative() || duration.isZero()) {
                    lblTimeValue.setText("ĐÃ KẾT THÚC");
                    lblTimeValue.setStyle("-fx-text-fill: #ff4d4d; -fx-font-size: 18px; -fx-font-weight: 900;");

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

                        if (hours == 0)
                            lblTimeValue.setStyle("-fx-text-fill: #ffb703; -fx-font-size: 18px; -fx-font-weight: 900;");
                    }
                    lblTimeValue.setText(timeStr);
                }
            }));
            timeline.setCycleCount(Timeline.INDEFINITE);
            timeline.play();

        } catch (Exception e) {
            lblTimeValue.setText("Lỗi hiển thị");
        }

        priceTime.getChildren().addAll(vPrice, vTime);
        info.getChildren().addAll(lblName, sellerRow, priceTime);

        Button btnDetail = new Button("XEM\nCHI TIẾT");
        btnDetail.setPrefSize(100, 50);
        btnDetail.getStyleClass().add("neo-btn-white");
        btnDetail.setStyle("-fx-text-alignment: center;");
        btnDetail.setOnAction(event -> showBidChartPopup(id, name, price, category));
        card.getChildren().addAll(imageContainer, info, btnDetail);

        Button btnSave = new Button("LƯU");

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

    @FXML
    void handlePlaceBid(ActionEvent event) {
        if (selectedProductId == -1) {
            UIHelper.showNotificationPopup(rootStackPane, false, "Vui lòng chọn một sản phẩm trước khi đặt giá!");
            return;
        }

        try {
            long bidAmount = Long.parseLong(txtBidAmount.getText().trim());

            ServerTask.run("PLACE_BID;" + selectedProductId + ";" + UserSession.currentUser + ";" + txtBidAmount.getText().trim(),
                    response -> {
                        if (response.startsWith("SUCCESS")) {
                            UIHelper.showNotificationPopup(rootStackPane, true, com.uet.auction.client.ServerConfig.payload(response));
                            loadLiveAuctions();
                            loadBalance();
                            loadBidHistory(selectedProductId);
                        } else if (response.startsWith("FAIL")) {
                            UIHelper.showNotificationPopup(rootStackPane, false, com.uet.auction.client.ServerConfig.payload(response));
                        } else {
                            UIHelper.showNotificationPopup(rootStackPane, false, "Không thể kết nối đến máy chủ.");
                        }
                    });
        } catch (NumberFormatException e) {
            UIHelper.showNotificationPopup(rootStackPane, false, "Số tiền không hợp lệ! Vui lòng nhập lại.");
        }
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
            doLogout((javafx.scene.Node) event.getSource());

            System.out.println("Đã đăng xuất thành công!");
        } catch (Exception e) {
            System.err.println("Lỗi khi đăng xuất: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void loadBalance() {
        ServerTask.run("GET_BALANCE;" + UserSession.currentUser, response -> {
            if (response.startsWith("SUCCESS;"))
                lblBalance.setText(com.uet.auction.client.ServerConfig.payload(response) + " VNĐ");
        });
    }

    @FXML
    private void loadBalanceRealTime() {
        ServerTask.run("GET_BALANCE;" + UserSession.currentUser, response -> {
            if (!response.startsWith("SUCCESS;")) return;
            String currentBalance = com.uet.auction.client.ServerConfig.payload(response);
            if (!currentBalance.equals(lastBalanceData)) {
                lastBalanceData = currentBalance;
                lblBalance.setText(currentBalance + " VNĐ");
                lblBalance.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900; -fx-font-size: 18px;");
            }
        });
    }

    private void loadBidHistory(int productId) {
        ServerTask.run("GET_BID_HISTORY;" + productId, response -> {
            vboxBidHistory.getChildren().clear();
            if (!response.startsWith("SUCCESS;")) return;
            String data = response.length() > 8 ? response.substring(8) : "";
            if (data.isEmpty()) {
                Label empty = new Label("Chưa có lượt đặt giá nào.");
                empty.setStyle("-fx-text-fill: #888; -fx-font-size: 11px; -fx-font-style: italic;");
                vboxBidHistory.getChildren().add(empty);
                return;
            }
            for (String bid : data.split(";")) {
                String[] info = bid.split(",");
                if (info.length >= 3) {
                    String bidder = info[0];
                    String price = String.format("%,d", Long.parseLong(info[1])).replace(",", ".") + " VNĐ";
                    String[] timeParts = info[2].split(" ");
                    HBox row = new HBox(10);
                    row.setStyle("-fx-border-color: rgba(255,255,255,0.1); -fx-border-width: 0 0 1px 0; -fx-padding: 8 0;");
                    row.setAlignment(Pos.CENTER_LEFT);
                    VBox timeBox = new VBox(2);
                    Label lblTime = new Label(timeParts[0]);
                    lblTime.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px; -fx-font-weight: bold;");
                    Label lblDate = new Label(timeParts.length > 1 ? timeParts[1] : "");
                    lblDate.setStyle("-fx-text-fill: #888; -fx-font-size: 9px;");
                    timeBox.getChildren().addAll(lblTime, lblDate);
                    Label lblBidder = new Label(bidder);
                    lblBidder.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12px; -fx-cursor: hand;");
                    lblBidder.setMaxWidth(Double.MAX_VALUE);
                    HBox.setHgrow(lblBidder, Priority.ALWAYS);
                    lblBidder.setOnMouseClicked(ev -> openPublicProfile(bidder));
                    Label lblPrice = new Label(price);
                    lblPrice.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900; -fx-font-size: 13px;");
                    row.getChildren().addAll(timeBox, lblBidder, lblPrice);
                    vboxBidHistory.getChildren().add(row);
                }
            }
        });
    }

    // ── Auto-bid ─────────────────────────────────────────────────────────────

    @FXML
    void handleAutoBid(ActionEvent event) {
        if (selectedProductId == -1) {
            UIHelper.showNotificationPopup(rootStackPane, false, "Vui lòng chọn sản phẩm trước!");
            return;
        }
        // Kiểm tra trạng thái auto-bid hiện tại để quyết định bật hay tắt
        ServerTask.run("GET_AUTO_BID;" + selectedProductId + ";" + UserSession.currentUser, response -> {
            if (response.startsWith("SUCCESS;NONE")) {
                openAutoBidSetupPopup();
            } else if (response.startsWith("SUCCESS;")) {
                // Đang có auto-bid → hỏi có muốn hủy không
                String[] parts = response.split(";");
                long maxBid = Long.parseLong(parts[1]);
                long incr   = Long.parseLong(parts[2]);
                showCancelAutoBidConfirm(maxBid, incr);
            } else {
                UIHelper.showNotificationPopup(rootStackPane, false, "Không thể tải trạng thái auto-bid.");
            }
        });
    }

    private void openAutoBidSetupPopup() {
        // ── Header ──────────────────────────────────────────────────────
        VBox header = new VBox(6);
        header.setStyle("-fx-background-color: #0d1228; -fx-border-color: black; " +
                        "-fx-border-width: 0 0 3px 0; -fx-padding: 24px 30px;");
        javafx.scene.control.Label lblIcon = new javafx.scene.control.Label("🤖");
        lblIcon.setStyle("-fx-font-size: 32px;");
        javafx.scene.control.Label lblTitle = new javafx.scene.control.Label("CÀI ĐẶT AUTO-BID");
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: 900;");
        javafx.scene.control.Label lblSub = new javafx.scene.control.Label(
                "Hệ thống tự động đặt giá thay bạn đến mức tối đa");
        lblSub.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 12px;");
        header.getChildren().addAll(lblIcon, lblTitle, lblSub);

        // ── Body ─────────────────────────────────────────────────────────
        VBox body = new VBox(18);
        body.setStyle("-fx-padding: 30px; -fx-background-color: #070c24;");

        // Giá tối đa
        javafx.scene.control.Label lblMaxTitle = new javafx.scene.control.Label("GIÁ TỐI ĐA (VNĐ)");
        lblMaxTitle.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px; -fx-font-weight: 900;");
        javafx.scene.control.TextField txtMax = new javafx.scene.control.TextField();
        txtMax.setPromptText("Ví dụ: 5000000");
        txtMax.setStyle("-fx-background-color: #151a32; -fx-text-fill: white; -fx-border-color: #333; " +
                        "-fx-border-width: 2px; -fx-font-size: 22px; -fx-font-weight: 900; -fx-padding: 14px;");

        // Bước giá
        javafx.scene.control.Label lblIncrTitle = new javafx.scene.control.Label("BƯỚC GIÁ MỖI LẦN AUTO-BID (VNĐ)");
        lblIncrTitle.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px; -fx-font-weight: 900;");
        javafx.scene.control.TextField txtIncr = new javafx.scene.control.TextField("100000");
        txtIncr.setStyle("-fx-background-color: #151a32; -fx-text-fill: white; -fx-border-color: #333; " +
                         "-fx-border-width: 2px; -fx-font-size: 22px; -fx-font-weight: 900; -fx-padding: 14px;");

        // Quick-select bước giá
        HBox quickBtns = new HBox(10);
        for (long v : new long[]{50_000, 100_000, 500_000, 1_000_000}) {
            javafx.scene.control.Button b = new javafx.scene.control.Button(
                    v >= 1_000_000 ? "+1M" : "+" + (v / 1000) + "K");
            b.setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: white; -fx-border-color: #444; " +
                       "-fx-border-width: 2px; -fx-cursor: hand; -fx-font-size: 13px; -fx-padding: 8 18;");
            final long val = v;
            b.setOnAction(e -> txtIncr.setText(String.valueOf(val)));
            quickBtns.getChildren().add(b);
        }

        // Label lỗi (ẩn mặc định)
        javafx.scene.control.Label lblError = new javafx.scene.control.Label();
        lblError.setStyle("-fx-text-fill: #D00000; -fx-font-size: 11px; -fx-font-weight: bold;");
        lblError.setVisible(false);

        // Ghi chú
        HBox info = new HBox(10);
        info.setStyle("-fx-background-color: rgba(26,42,94,0.6); -fx-border-color: #1a2a5e; " +
                      "-fx-border-width: 0 0 0 4px; -fx-padding: 12px;");
        javafx.scene.control.Label lblInfo = new javafx.scene.control.Label(
                "ℹ  Khi có người bid cao hơn, hệ thống tự tăng thêm một bước giá.\n" +
                "   Dừng khi đạt giá tối đa hoặc bạn đang thắng.");
        lblInfo.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px;");
        lblInfo.setWrapText(true);
        HBox.setHgrow(lblInfo, Priority.ALWAYS);
        info.getChildren().add(lblInfo);

        body.getChildren().addAll(lblMaxTitle, txtMax, lblIncrTitle, txtIncr, quickBtns, lblError, info);

        // ── Footer ───────────────────────────────────────────────────────
        HBox footer = new HBox(12);
        footer.setStyle("-fx-background-color: #0d1228; -fx-border-color: black; " +
                        "-fx-border-width: 3px 0 0 0; -fx-padding: 18px 30px;");
        javafx.scene.control.Button btnConfirm = new javafx.scene.control.Button("✔  BẬT AUTO-BID");
        btnConfirm.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; " +
                            "-fx-border-color: black; -fx-border-width: 3px; " +
                            "-fx-font-size: 14px; -fx-padding: 14 30; -fx-cursor: hand;");
        javafx.scene.control.Button btnCancel = new javafx.scene.control.Button("✕  HỦY");
        btnCancel.setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: white; -fx-font-weight: 900; " +
                           "-fx-border-color: black; -fx-border-width: 3px; " +
                           "-fx-font-size: 14px; -fx-padding: 14 30; -fx-cursor: hand;");
        HBox.setHgrow(btnConfirm, Priority.ALWAYS);
        btnConfirm.setMaxWidth(Double.MAX_VALUE);
        footer.getChildren().addAll(btnConfirm, btnCancel);

        // ── Popup tổng ────────────────────────────────────────────────────
        VBox popup = new VBox(0);
        popup.setMaxWidth(560);
        popup.setMinWidth(480);
        popup.setStyle("-fx-background-color: #070c24; -fx-border-color: black; -fx-border-width: 3px; " +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,12,12);");
        popup.getChildren().addAll(header, body, footer);

        StackPane dimmer = UIHelper.createDimmer(popup, 0.85);
        rootStackPane.getChildren().add(dimmer);
        dimmer.setOnMouseClicked(e -> { if (e.getTarget() == dimmer) rootStackPane.getChildren().remove(dimmer); });

        btnCancel.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));

        btnConfirm.setOnAction(e -> {
            lblError.setVisible(false);
            try {
                long maxBid = Long.parseLong(txtMax.getText().trim());
                long incr   = Long.parseLong(txtIncr.getText().trim());

                // ── Validation client-side ──────────────────────────────
                if (maxBid <= 0 || incr <= 0) {
                    lblError.setText("⚠  Giá tối đa và bước giá phải lớn hơn 0.");
                    lblError.setVisible(true); return;
                }
                if (maxBid <= incr) {
                    lblError.setText("⚠  Giá tối đa phải lớn hơn bước giá (" +
                            String.format("%,d", incr).replace(",", ".") + " VNĐ).");
                    lblError.setVisible(true); return;
                }
                if (maxBid <= selectedProductCurrentPrice) {
                    lblError.setText("⚠  Giá tối đa phải cao hơn giá hiện tại (" +
                            String.format("%,d", selectedProductCurrentPrice).replace(",", ".") + " VNĐ).");
                    lblError.setVisible(true); return;
                }

                rootStackPane.getChildren().remove(dimmer);
                ServerTask.run("SET_AUTO_BID;" + selectedProductId + ";" + UserSession.currentUser +
                               ";" + maxBid + ";" + incr, res -> {
                    boolean ok = res.startsWith("SUCCESS");
                    UIHelper.showNotificationPopup(rootStackPane, ok,
                            com.uet.auction.client.ServerConfig.payload(res));
                    if (ok) { loadAutoBidStatus(selectedProductId); loadBalance(); }
                });
            } catch (NumberFormatException ex) {
                lblError.setText("⚠  Vui lòng nhập số hợp lệ.");
                lblError.setVisible(true);
            }
        });
    }

    private void showCancelAutoBidConfirm(long maxBid, long incr) {
        String fmtMax  = String.format("%,d", maxBid).replace(",", ".") + " VNĐ";
        String fmtIncr = String.format("%,d", incr).replace(",", ".")  + " VNĐ";

        // ── Header ───────────────────────────────────────────────────────
        VBox header = new VBox(6);
        header.setStyle("-fx-background-color: #0d1228; -fx-border-color: black; " +
                        "-fx-border-width: 0 0 3px 0; -fx-padding: 22px 28px;");
        javafx.scene.control.Label lblIcon  = new javafx.scene.control.Label("🤖");
        lblIcon.setStyle("-fx-font-size: 28px;");
        javafx.scene.control.Label lblTitle = new javafx.scene.control.Label("AUTO-BID ĐANG HOẠT ĐỘNG");
        lblTitle.setStyle("-fx-text-fill: #60a5fa; -fx-font-size: 18px; -fx-font-weight: 900;");
        javafx.scene.control.Label lblSub   = new javafx.scene.control.Label("Bạn muốn TẮT tính năng tự động đặt giá?");
        lblSub.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px;");
        header.getChildren().addAll(lblIcon, lblTitle, lblSub);

        // ── Body ─────────────────────────────────────────────────────────
        VBox body = new VBox(0);
        body.setStyle("-fx-background-color: #070c24;");
        body.getChildren().addAll(
            makeInfoRow("GIÁ TỐI ĐA",  fmtMax,  "#4ade80"),
            makeInfoRow("BƯỚC GIÁ",     fmtIncr, "#60a5fa"),
            makeInfoRow("TRẠNG THÁI",   "● ĐANG HOẠT ĐỘNG", "#4ade80")
        );

        // ── Warning ──────────────────────────────────────────────────────
        HBox warn = new HBox(10);
        warn.setStyle("-fx-background-color: rgba(208,0,0,0.12); -fx-border-color: #D00000; " +
                      "-fx-border-width: 0 0 0 4px; -fx-padding: 14px 20px;");
        javafx.scene.control.Label lblWarn = new javafx.scene.control.Label(
                "⚠  Sau khi tắt, hệ thống sẽ không tự động đặt giá cho bạn nữa.");
        lblWarn.setStyle("-fx-text-fill: #ffb4a8; -fx-font-size: 11px;");
        lblWarn.setWrapText(true);
        HBox.setHgrow(lblWarn, Priority.ALWAYS);
        warn.getChildren().add(lblWarn);

        VBox bodyOuter = new VBox(0);
        bodyOuter.setStyle("-fx-padding: 20px 0 0 0; -fx-background-color: #070c24;");
        bodyOuter.getChildren().addAll(body, warn);

        // ── Footer ───────────────────────────────────────────────────────
        HBox footer = new HBox(12);
        footer.setStyle("-fx-background-color: #0d1228; -fx-border-color: black; " +
                        "-fx-border-width: 3px 0 0 0; -fx-padding: 16px 28px;");
        javafx.scene.control.Button btnOff = new javafx.scene.control.Button("✕  TẮT AUTO-BID");
        btnOff.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; " +
                        "-fx-border-color: black; -fx-border-width: 3px; " +
                        "-fx-font-size: 13px; -fx-padding: 12 24; -fx-cursor: hand;");
        javafx.scene.control.Button btnKeep = new javafx.scene.control.Button("← GIỮ NGUYÊN");
        btnKeep.setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: white; -fx-font-weight: 900; " +
                         "-fx-border-color: black; -fx-border-width: 3px; " +
                         "-fx-font-size: 13px; -fx-padding: 12 24; -fx-cursor: hand;");
        HBox.setHgrow(btnOff, Priority.ALWAYS);
        btnOff.setMaxWidth(Double.MAX_VALUE);
        footer.getChildren().addAll(btnOff, btnKeep);

        // ── Popup ────────────────────────────────────────────────────────
        VBox popup = new VBox(0);
        popup.setMaxWidth(480);
        popup.setMinWidth(400);
        popup.setStyle("-fx-background-color: #070c24; -fx-border-color: black; -fx-border-width: 3px; " +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,12,12);");
        popup.getChildren().addAll(header, bodyOuter, footer);

        StackPane dimmer = UIHelper.createDimmer(popup, 0.85);
        rootStackPane.getChildren().add(dimmer);
        dimmer.setOnMouseClicked(e -> { if (e.getTarget() == dimmer) rootStackPane.getChildren().remove(dimmer); });

        btnKeep.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));
        btnOff.setOnAction(e -> {
            rootStackPane.getChildren().remove(dimmer);
            ServerTask.run("CANCEL_AUTO_BID;" + selectedProductId + ";" + UserSession.currentUser, res -> {
                UIHelper.showNotificationPopup(rootStackPane, res.startsWith("SUCCESS"),
                        com.uet.auction.client.ServerConfig.payload(res));
                loadAutoBidStatus(selectedProductId);
            });
        });
    }

    private HBox makeInfoRow(String label, String value, String valueColor) {
        HBox row = new HBox();
        row.setStyle("-fx-background-color: #0d1228; -fx-border-color: #1a1a2e; " +
                     "-fx-border-width: 0 0 1px 0; -fx-padding: 12px 20px;");
        javafx.scene.control.Label lbl = new javafx.scene.control.Label(label);
        lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");
        lbl.setMinWidth(100);
        javafx.scene.control.Label val = new javafx.scene.control.Label(value);
        val.setStyle("-fx-text-fill: " + valueColor + "; -fx-font-size: 14px; -fx-font-weight: 900;");
        HBox.setHgrow(val, Priority.ALWAYS);
        row.getChildren().addAll(lbl, val);
        return row;
    }

    private void loadAutoBidStatus(int productId) {
        if (btnAutoBid == null || productId == -1) return;
        ServerTask.run("GET_AUTO_BID;" + productId + ";" + UserSession.currentUser, res -> {
            if (res.startsWith("SUCCESS;NONE") || res.startsWith("FAIL")) {
                btnAutoBid.setText("🤖 BẬT AUTO-BID");
                btnAutoBid.setStyle("-fx-font-size: 12px; -fx-padding: 10px; -fx-cursor: hand;");
                btnAutoBid.getStyleClass().removeAll("neo-btn-active");
                if (!btnAutoBid.getStyleClass().contains("neo-btn-dark"))
                    btnAutoBid.getStyleClass().add("neo-btn-dark");
            } else if (res.startsWith("SUCCESS;")) {
                String[] p = res.split(";");
                String maxStr = String.format("%,d", Long.parseLong(p[1])).replace(",", ".");
                btnAutoBid.setText("🤖 AUTO-BID: " + maxStr + "đ  [TẮT]");
                btnAutoBid.setStyle("-fx-background-color: #1a2a5e; -fx-text-fill: #60a5fa; " +
                                    "-fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 10px; -fx-cursor: hand;" +
                                    "-fx-border-color: #1a2a5e; -fx-border-width: 2px;");
            }
        });
    }

    // ── Deposit / Withdraw ────────────────────────────────────────────────────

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
            lblCurrentBal.setText(lblBalance.getText());
            cbMethod.setItems(FXCollections.observableArrayList("Ngân hàng", "Ví Momo", "Thẻ tín dụng"));
            cbMethod.getSelectionModel().selectFirst();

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

            StackPane dimmer = new StackPane();
            dimmer.setStyle("-fx-background-color: rgba(0, 0, 0, 0.75);");
            dimmer.getChildren().add(popupContent);

            rootStackPane.getChildren().add(dimmer);

            btnCancel.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));

            btnConfirm.setOnAction(e -> {
                String amountStr = txtAmount.getText().trim();
                if (!amountStr.isEmpty()) {
                    try {
                        long amount = Long.parseLong(amountStr);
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

    private void sendFinanceRequest(String command, String amount) {
        ServerTask.run(command + ";" + UserSession.currentUser + ";" + amount, response -> {
            boolean ok = response.startsWith("SUCCESS");
            String msg = response.isEmpty() ? "Không phản hồi từ Server"
                    : com.uet.auction.client.ServerConfig.payload(response);
            UIHelper.showNotificationPopup(rootStackPane, ok, msg);
            if (ok) loadBalance();
        });
    }

    private void resetTabStyles() {
        Label[] tabs = { lblActiveCount, lblEndingSoon, lblSaved };
        for (Label tab : tabs) {

            tab.getStyleClass().remove("tab-active");

            if (!tab.getStyleClass().contains("tab-inactive")) {
                tab.getStyleClass().add("tab-inactive");
            }
        }
    }

    @FXML
    void handleShowAll(MouseEvent event) {
        currentFilter = "ALL";

        resetTabStyles();

        lblActiveCount.getStyleClass().remove("tab-inactive");
        if (!lblActiveCount.getStyleClass().contains("tab-active")) {
            lblActiveCount.getStyleClass().add("tab-active");
        }

        lastAuctionData = "";
        loadLiveAuctions();
    }

    @FXML
    void handleShowEndingSoon(MouseEvent event) {
        currentFilter = "ENDING_SOON";

        resetTabStyles();

        lblEndingSoon.getStyleClass().remove("tab-inactive");
        if (!lblEndingSoon.getStyleClass().contains("tab-active")) {
            lblEndingSoon.getStyleClass().add("tab-active");
        }

        lastAuctionData = "";
        loadLiveAuctions();
    }

    @FXML
    void handleShowSaved(MouseEvent event) {
        currentFilter = "SAVED";

        resetTabStyles();

        lblSaved.getStyleClass().remove("tab-inactive");
        if (!lblSaved.getStyleClass().contains("tab-active")) {
            lblSaved.getStyleClass().add("tab-active");
        }

        lastAuctionData = "";
        loadLiveAuctions();
    }

    @FXML
    void handleMenuHistoryClick(MouseEvent event) {
        currentScreen = "HISTORY";
        hideChatPane();
        resetSidebarStyles();
        btnMenuHistory.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");

        if (lblMainTitle != null)
            lblMainTitle.setText("LỊCH SỬ PHIÊN ĐẤU GIÁ ĐÃ THAM GIA");
        if (hboxTabs != null) { hboxTabs.setVisible(false); hboxTabs.setManaged(false); }
        if (hboxHistoryBackBtn != null) { hboxHistoryBackBtn.setVisible(false); hboxHistoryBackBtn.setManaged(false); }

        // Hiện tab lịch sử và reset về TẤT CẢ
        if (hboxHistoryTabs != null) { hboxHistoryTabs.setVisible(true); hboxHistoryTabs.setManaged(true); }
        historyFilter = "ALL";
        categoryFilter = "ALL";
        resetHistTabStyles();
        setCatFilterActive(btnCatFilterAll);
        if (lblHistAll != null) {
            lblHistAll.getStyleClass().remove("tab-inactive");
            if (!lblHistAll.getStyleClass().contains("tab-active")) lblHistAll.getStyleClass().add("tab-active");
        }

        if (vboxRightPanel != null) { vboxRightPanel.setVisible(false); vboxRightPanel.setManaged(false); }

        loadParticipatedHistory();
    }

    private void loadParticipatedHistory() {
        if (vboxAuctionList != null) {
            vboxAuctionList.getChildren().clear();
            vboxAuctionList.getChildren().add(UIHelper.createLoadingNode());
        }
        ServerTask.run("GET_PARTICIPATED_AUCTIONS;" + UserSession.currentUser, response -> {
            if (!response.startsWith("SUCCESS;")) {
                vboxAuctionList.getChildren().clear();
                return;
            }
            String data = response.length() > 8 ? response.substring(8) : "";
            cachedHistoryRawData = data;
            applyHistoryFilter(data);
        });
    }

    private void applyHistoryFilter(String data) {
        vboxAuctionList.getChildren().clear();
        if (data.isEmpty()) {
            vboxAuctionList.getChildren().add(makeEmptyState("Bạn chưa tham gia phiên đấu giá nào."));
            return;
        }
        int count = 0;
        for (String itemStr : data.split(";", -1)) {
            if (itemStr.trim().isEmpty()) continue;
            String[] p = itemStr.split("#", -1);
            if (p.length < 10) continue;
            String status    = p[9];
            String topBidder = p[8];
            String cat       = p[3].toUpperCase();
            boolean include;
            // Lọc theo trạng thái
            switch (historyFilter) {
                case "ACTIVE": include = !status.equals("COMPLETED"); break;
                case "WON":    include = status.equals("COMPLETED") && topBidder.equals(UserSession.currentUser); break;
                case "LOST":   include = status.equals("COMPLETED") && !topBidder.equals(UserSession.currentUser); break;
                default:       include = true;
            }
            // Lọc thêm theo danh mục nếu không phải TẤT CẢ
            if (include && !categoryFilter.equals("ALL")) {
                if (categoryFilter.equals("OTHER")) {
                    include = !cat.equals("VEHICLE") && !cat.equals("ELECTRONICS")
                            && !cat.equals("ART") && !cat.equals("ANTIQUE");
                } else {
                    include = cat.equals(categoryFilter);
                }
            }
            if (include) {
                vboxAuctionList.getChildren().add(
                        createHistoryCard(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9]));
                count++;
            }
        }
        if (count == 0) {
            vboxAuctionList.getChildren().add(makeEmptyState("Không có kết quả nào phù hợp."));
        }
    }

    private VBox makeEmptyState(String msg) {
        Label lbl = new Label(msg);
        lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 13px; -fx-font-style: italic;");
        VBox empty = new VBox(lbl);
        empty.setAlignment(Pos.CENTER);
        empty.setStyle("-fx-padding: 50px;");
        return empty;
    }

    private void resetHistTabStyles() {
        Label[] tabs = {lblHistAll, lblHistActive, lblHistWon, lblHistLost};
        for (Label t : tabs) {
            if (t == null) continue;
            t.getStyleClass().remove("tab-active");
            if (!t.getStyleClass().contains("tab-inactive")) t.getStyleClass().add("tab-inactive");
        }
    }

    private void setHistFilter(String filter) {
        historyFilter = filter;
        resetHistTabStyles();
        Label active = filter.equals("WON") ? lblHistWon
                     : filter.equals("LOST") ? lblHistLost
                     : filter.equals("ACTIVE") ? lblHistActive
                     : lblHistAll;
        if (active != null) {
            active.getStyleClass().remove("tab-inactive");
            if (!active.getStyleClass().contains("tab-active")) active.getStyleClass().add("tab-active");
        }
        applyHistoryFilter(cachedHistoryRawData);
    }

    @FXML void handleHistAll(MouseEvent event)    { setHistFilter("ALL"); }
    @FXML void handleHistActive(MouseEvent event) { setHistFilter("ACTIVE"); }
    @FXML void handleHistWon(MouseEvent event)    { setHistFilter("WON"); }
    @FXML void handleHistLost(MouseEvent event)   { setHistFilter("LOST"); }

    @FXML
    void handleHistoryDetailBack(javafx.event.ActionEvent event) {
        if (vboxRightPanel != null) { vboxRightPanel.setVisible(false); vboxRightPanel.setManaged(false); }
        if (hboxHistoryBackBtn != null) { hboxHistoryBackBtn.setVisible(false); hboxHistoryBackBtn.setManaged(false); }
    }

    private HBox createHistoryCard(String id, String name, String img, String cat, String details,
                                   String startPrice, String endTime, String myBid, String topBidder, String status) {

        HBox card = new HBox(15);
        card.setStyle(
                "-fx-background-color: #1a1a2e; -fx-border-color: #444; -fx-border-width: 1px; -fx-padding: 15px; -fx-background-radius: 5px;");
        card.setAlignment(Pos.CENTER_LEFT);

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

        Button btnView = new Button("XEM CHI TIẾT");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: bold; -fx-cursor: hand;");
        btnView.setOnAction(e -> {

            showHistoryDetailsOnRightPanel(id, name, cat, details, myBid, endTime);
        });

        card.getChildren().addAll(infoBox, lblResult, btnView);
        return card;
    }

    private void showHistoryDetailsOnRightPanel(String id, String name, String cat, String details, String myBid,
                                                String endTime) {
        if (vboxRightPanel != null) { vboxRightPanel.setVisible(true); vboxRightPanel.setManaged(true); }
        if (hboxHistoryBackBtn != null) { hboxHistoryBackBtn.setVisible(true); hboxHistoryBackBtn.setManaged(true); }

        if (lblRightPanelTitle != null)
            lblRightPanelTitle.setText("LỊCH SỬ ĐẶT GIÁ CHI TIẾT");
        if (lblRightSessionId != null)
            lblRightSessionId.setText("MÃ PHIÊN: #" + id);

        if (lblProductName != null)
            lblProductName.setText(name);
        if (lblCategory != null)
            lblCategory.setText("DANH MỤC: " + cat);

        if (lblSpecificDetails != null) {
            String[] parts = details.split("\\|");
            StringBuilder sb = new StringBuilder();

            switch (cat.toUpperCase()) {
                case "VEHICLE":
                    if (parts.length >= 2) {
                        sb.append("• Động cơ: ").append(parts[0]).append("\n");
                        sb.append("• Số km đã đi: ").append(parts[1]).append(" km");
                    }
                    break;

                case "ELECTRONICS":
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
        if (hboxHistoryTabs != null) { hboxHistoryTabs.setVisible(false); hboxHistoryTabs.setManaged(false); }
        if (hboxHistoryBackBtn != null) { hboxHistoryBackBtn.setVisible(false); hboxHistoryBackBtn.setManaged(false); }
        cachedHistoryRawData = "";
        if (hboxTabs != null) {
            hboxTabs.setVisible(true);
            hboxTabs.setManaged(true);
        }

        if (vboxRightPanel != null) {
            vboxRightPanel.setVisible(true);
            vboxRightPanel.setManaged(true);
        }
        if (lblRightPanelTitle != null)
            lblRightPanelTitle.setText("BẢNG ĐIỀU KHIỂN ĐẶT GIÁ");
        if (lblRightSessionId != null)
            lblRightSessionId.setText("MÃ PHIÊN: CHƯA CHỌN");

        if (hboxPriceAndTime != null) {
            hboxPriceAndTime.setVisible(true);
            hboxPriceAndTime.setManaged(true);
        }

        if (vboxBidActionArea != null) {
            vboxBidActionArea.setVisible(true);
            vboxBidActionArea.setManaged(true);
        }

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

            final String savedScreen = currentScreen;

            if (balanceTimer != null) balanceTimer.stop();
            if (auctionTimer != null) auctionTimer.stop();
            if (chatRefreshTimer != null) chatRefreshTimer.stop();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/ProfilePage.fxml"));
            Parent profileRoot = loader.load();

            if (profileRoot instanceof javafx.scene.layout.Region r) {
                r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                r.setPrefSize(javafx.scene.layout.Region.USE_COMPUTED_SIZE,
                        javafx.scene.layout.Region.USE_COMPUTED_SIZE);
            }
            rootStackPane.getChildren().add(profileRoot);
            resetSidebarStyles();
            if (btnMenuProfile != null)
                btnMenuProfile.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");

            com.uet.auction.client.controller.ProfileController pc = loader.getController();
            pc.setOnClose(() -> {
                rootStackPane.getChildren().remove(profileRoot);
                restoreAfterProfile(savedScreen);
            });
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    protected void openPublicProfile(String targetUsername) {

        if (targetUsername != null && targetUsername.equals(UserSession.currentUser)) {
            handleMenuProfileClick(null);
            return;
        }
        super.openPublicProfile(targetUsername);
    }

    private void restoreAfterProfile(String savedScreen) {
        resetSidebarStyles();
        switch (savedScreen) {
            case "CHAT":

                if (btnMenuSupport != null)
                    btnMenuSupport.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");
                chatRefreshTimer = new Timeline(new KeyFrame(Duration.seconds(3), ev -> loadChatMessages()));
                chatRefreshTimer.setCycleCount(Timeline.INDEFINITE);
                chatRefreshTimer.play();
                break;
            case "HISTORY":

                if (btnMenuHistory != null)
                    btnMenuHistory.setStyle("-fx-background-color: #D00000; -fx-padding: 10; -fx-cursor: hand;");
                break;
            default:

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
        if (hboxHistoryTabs != null) { hboxHistoryTabs.setVisible(false); hboxHistoryTabs.setManaged(false); }
        if (hboxHistoryBackBtn != null) { hboxHistoryBackBtn.setVisible(false); hboxHistoryBackBtn.setManaged(false); }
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
        ServerTask.run("GET_MESSAGES;" + UserSession.currentUser, response -> {
            if (vboxChatMessages == null) return;
            vboxChatMessages.getChildren().clear();
            if (response.startsWith("SUCCESS;")) {
                String data = response.substring(8);
                if (!data.isEmpty()) {
                    for (String entry : data.split(";")) {
                        if (entry.trim().isEmpty()) continue;
                        String[] p = entry.split("\\|", 3);
                        if (p.length < 3) continue;
                        boolean isMe = !p[0].equals("ADMIN");
                        vboxChatMessages.getChildren().add(buildChatBubble(isMe ? "Bạn" : "ADMIN", p[1], p[2], isMe));
                    }
                }
                if (vboxChatMessages.getChildren().isEmpty())
                    vboxChatMessages.getChildren().add(UIHelper.createEmptyState("Chưa có tin nhắn. Hãy gửi câu hỏi!"));
            }
            if (chatScrollPane != null) chatScrollPane.setVvalue(1.0);
        });
    }

    @FXML void handleSendChatMessage(javafx.event.ActionEvent event) {
        if (txtChatInput == null) return;
        String msg = txtChatInput.getText().trim();
        if (msg.isEmpty()) return;
        txtChatInput.clear();
        ServerTask.run("SEND_MESSAGE;" + UserSession.currentUser + ";" + msg, r -> loadChatMessages());
    }

    @FXML void handleChatQuick1(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Tôi không thể đặt giá?"); }
    @FXML void handleChatQuick2(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Tiền chưa hoàn sau khi thua"); }
    @FXML void handleChatQuick3(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Phiên đấu giá không cập nhật"); }
    @FXML void handleChatQuick4(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Khiếu nại kết quả đấu giá"); }
    @FXML void handleChatQuick5(javafx.event.ActionEvent e) { if (txtChatInput != null) txtChatInput.setText("Cần hỗ trợ kỹ thuật"); }

    private VBox buildChatBubble(String sender, String message, String time, boolean isMe) {
        return UIHelper.buildChatBubble(sender, message, time, isMe);
    }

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
        categoryFilter = "ALL";
        setCatFilterActive(btnCatFilterAll);
        applyCatFilter();
    }
    @FXML void handleCatFilterVehicle(ActionEvent event) {
        categoryFilter = "VEHICLE";
        setCatFilterActive(btnCatFilterVehicle);
        applyCatFilter();
    }
    @FXML void handleCatFilterElec(ActionEvent event) {
        categoryFilter = "ELECTRONICS";
        setCatFilterActive(btnCatFilterElec);
        applyCatFilter();
    }
    @FXML void handleCatFilterArt(ActionEvent event) {
        categoryFilter = "ART";
        setCatFilterActive(btnCatFilterArt);
        applyCatFilter();
    }
    @FXML void handleCatFilterAntique(ActionEvent event) {
        categoryFilter = "ANTIQUE";
        setCatFilterActive(btnCatFilterAntique);
        applyCatFilter();
    }
    @FXML void handleCatFilterOther(ActionEvent event) {
        categoryFilter = "OTHER";
        setCatFilterActive(btnCatFilterOther);
        applyCatFilter();
    }

    private void applyCatFilter() {
        if (currentScreen.equals("HISTORY")) {
            applyHistoryFilter(cachedHistoryRawData);
        } else {
            lastAuctionData = "";
            loadLiveAuctions();
        }
    }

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
    // ════════════════════════════════════════════
    private void showBidChartPopup(int productId, String productName, long currentPrice, String category) {

        // ── Trục Y: giá ──
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Giá (VNĐ)");
        yAxis.setAutoRanging(true);
        yAxis.setStyle("-fx-tick-label-fill: #b8b6d0; -fx-font-size: 10px;");

        // ── Trục X: thứ tự lượt đặt ──
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Lượt đặt giá");
        xAxis.setAutoRanging(true);
        xAxis.setMinorTickVisible(false);
        xAxis.setStyle("-fx-tick-label-fill: #b8b6d0; -fx-font-size: 10px;");

        // ── LineChart ──
        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(null);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setPrefSize(560, 300);
        chart.setStyle(
                "-fx-background-color: #070c24;" +
                        "-fx-plot-background-color: #0a1130;");

        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName("Giá đấu");
        chart.getData().add(series);

        javafx.application.Platform.runLater(() -> {
            if (series.getNode() != null)
                series.getNode().setStyle("-fx-stroke: #D00000; -fx-stroke-width: 2.5px;");
        });

        // ── Header ──
        VBox header = new VBox(4);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #0d1228; -fx-border-color: black;" +
                "-fx-border-width: 0 0 3px 0; -fx-padding: 16px 22px;");
        Label lblTitle = new Label("📈  BIỂU ĐỒ GIÁ THỜI GIAN THỰC");
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: 900;");
        Label lblSub = new Label(productName.toUpperCase() + "  •  " + CategoryUtils.getDisplayName(category));
        lblSub.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px;");

        HBox priceRow = new HBox(10);
        priceRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label lblLive = new Label("● LIVE");
        lblLive.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblCurPrice = new Label(UIHelper.formatPrice(currentPrice));
        lblCurPrice.setStyle("-fx-text-fill: #D00000; -fx-font-size: 20px; -fx-font-weight: 900;");
        priceRow.getChildren().addAll(lblLive, lblCurPrice);
        header.getChildren().addAll(lblTitle, lblSub, priceRow);

        // ── Stats ──
        HBox statsRow = new HBox(20);
        statsRow.setStyle("-fx-padding: 0 0 6 0;");
        Label lblBidCount  = new Label("Số lượt: --");
        lblBidCount.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");
        Label lblTopBidder = new Label("Top bidder: --");
        lblTopBidder.setStyle("-fx-text-fill: #fb923c; -fx-font-size: 11px; -fx-font-weight: bold;");
        Label lblMinPrice  = new Label("Giá khởi điểm: --");
        lblMinPrice.setStyle("-fx-text-fill: #60a5fa; -fx-font-size: 11px;");
        statsRow.getChildren().addAll(lblBidCount, lblTopBidder, lblMinPrice);

        VBox body = new VBox(10);
        body.setStyle("-fx-padding: 18px 22px; -fx-background-color: #070c24;");
        body.getChildren().addAll(chart, statsRow);

        // ── Footer ──
        HBox footer = new HBox();
        footer.setAlignment(javafx.geometry.Pos.CENTER);
        footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black;" +
                "-fx-border-width: 3px 0 0 0; -fx-padding: 12px;");
        Button btnClose = new Button("✕  ĐÓNG");
        btnClose.setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: white;" +
                "-fx-font-weight: 900; -fx-font-size: 12px;" +
                "-fx-border-color: black; -fx-border-width: 3px;" +
                "-fx-padding: 8 28; -fx-cursor: hand;");
        footer.getChildren().add(btnClose);

        VBox popup = new VBox(0);
        popup.setMaxSize(620, javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #070c24; -fx-border-color: black;" +
                "-fx-border-width: 3px;" +
                "-fx-effect: dropshadow(one-pass-box,black,0,1.0,10,10);");
        popup.getChildren().addAll(header, body, footer);

        StackPane dimmer = UIHelper.createDimmer(popup, 0.82);
        rootStackPane.getChildren().add(dimmer);
        dimmer.setOnMouseClicked(e -> { if (e.getTarget() == dimmer) rootStackPane.getChildren().remove(dimmer); });

        // ── Load & vẽ chart ──
        AtomicReference<String> lastData = new AtomicReference<>("");

        Runnable loadChart = () -> ServerTask.run("GET_BID_HISTORY;" + productId, response -> {
            if (!response.startsWith("SUCCESS;")) return;
            String data = response.length() > 8 ? response.substring(8) : "";
            if (data.equals(lastData.get())) return;
            lastData.set(data);

            series.getData().clear();
            if (data.isEmpty()) return;

            String[] bids = data.split(";");
            java.util.List<Long> prices = new java.util.ArrayList<>();
            String topBidder = "";
            long minPrice = Long.MAX_VALUE;

            // Server trả DESC → đảo lại để vẽ tăng dần theo thời gian
            for (int i = bids.length - 1; i >= 0; i--) {
                String bid = bids[i].trim();
                if (bid.isEmpty()) continue;
                String[] parts = bid.split(",");
                if (parts.length < 2) continue;
                try {
                    long p = Long.parseLong(parts[1].trim());
                    prices.add(p);
                    if (p < minPrice) minPrice = p;
                } catch (NumberFormatException ignored) {}
            }
            // Top bidder là bid đầu tiên của mảng gốc (giá cao nhất, DESC)
            if (bids.length > 0) {
                String[] first = bids[0].split(",");
                if (first.length > 0) topBidder = first[0];
            }

            for (int i = 0; i < prices.size(); i++)
                series.getData().add(new XYChart.Data<>(i + 1, prices.get(i)));

            // Style điểm trên chart
            for (XYChart.Data<Number, Number> d : series.getData()) {
                if (d.getNode() != null)
                    d.getNode().setStyle(
                            "-fx-background-color: #D00000, white;" +
                                    "-fx-background-insets: 0, 2;" +
                                    "-fx-background-radius: 5px; -fx-padding: 5px;");
            }

            // Màu đường
            if (series.getNode() != null)
                series.getNode().setStyle("-fx-stroke: #D00000; -fx-stroke-width: 2.5px;");

            // Cập nhật stats
            lblBidCount.setText("Số lượt: " + prices.size());
            lblTopBidder.setText("Top bidder: " + (topBidder.isEmpty() ? "--" : topBidder));
            lblMinPrice.setText("Giá khởi điểm: " + UIHelper.formatPrice(minPrice == Long.MAX_VALUE ? 0 : minPrice));
            if (!prices.isEmpty())
                lblCurPrice.setText(UIHelper.formatPrice(prices.get(prices.size() - 1)));
        });

        loadChart.run(); // Load ngay lần đầu

        // Auto-refresh mỗi 3 giây
        Timeline chartTimer = new Timeline(new KeyFrame(Duration.seconds(3), e -> loadChart.run()));
        chartTimer.setCycleCount(Timeline.INDEFINITE);
        chartTimer.play();

        btnClose.setOnAction(e -> {
            chartTimer.stop();
            rootStackPane.getChildren().remove(dimmer);
        });
    }
}