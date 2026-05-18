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
import javafx.scene.layout.StackPane;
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

    // === ROOT ===
    @FXML private StackPane adminRootStackPane;

    // === PANELS ===
    @FXML private VBox panelOverview;
    @FXML private VBox panelAuctions;
    @FXML private VBox panelPayments;
    @FXML private HBox panelChat;

    // === NAV BUTTONS ===
    @FXML private Button btnNavOverview;
    @FXML private Button btnNavAuctions;
    @FXML private Button btnNavPayments;
    @FXML private Button btnNavChat;

    // === RIGHT PANEL ===
    @FXML private VBox rightUserDetailPanel;

    // === OVERVIEW PANEL ===
    @FXML private VBox vboxUserList;
    @FXML private Label lblStatUsers;
    @FXML private Label lblStatRevenue;
    @FXML private Label lblStatPending;

    // === USER DETAIL RIGHT PANEL ===
    @FXML private Label lblDetailId;
    @FXML private Label lblDetailUsername;
    @FXML private Label lblDetailEmail;
    @FXML private Label lblDetailRole;
    @FXML private Label lblDetailBalance;

    // === AUCTIONS PANEL ===
    @FXML private Label lblCatVehicle;
    @FXML private Label lblCatElectronics;
    @FXML private Label lblCatArt;
    @FXML private Label lblCatAntique;
    @FXML private Label lblCatOther;
    @FXML private VBox vboxCategoryList;
    @FXML private Button btnCatAll;
    @FXML private Button btnCatVehicle;
    @FXML private Button btnCatElec;
    @FXML private Button btnCatArt;
    @FXML private Button btnCatAntique;

    // === PAYMENTS PANEL ===
    @FXML private VBox vboxDepositRequests;
    @FXML private VBox vboxWithdrawRequests;
    @FXML private Label lblPendingDepositCount;
    @FXML private Label lblPendingWithdrawCount;

    // === PENDING PRODUCTS ===
    @FXML private VBox vboxPendingProducts;
    @FXML private Label lblPendingProductCount;

    // === ENDING PRODUCTS ===
    @FXML private VBox vboxEndingProducts;
    @FXML private Label lblEndingProductCount;

    // === CHAT PANEL ===
    @FXML private VBox vboxChatUserList;
    @FXML private VBox vboxAdminChatMessages;
    @FXML private javafx.scene.control.ScrollPane chatScrollPane;
    @FXML private Label lblChatWithUser;
    @FXML private javafx.scene.control.TextField txtAdminChatInput;
    private String currentChatUser = null;
    private Timeline chatAdminTimer;
    private Timeline autoRefreshTimer;

    private String lastUserData = "";
    private String selectedUsername = "";
    private String activePanel = "OVERVIEW";
    private String activeCatFilter = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (panelAuctions != null) { panelAuctions.setVisible(false); panelAuctions.setManaged(false); }
        if (panelPayments != null) { panelPayments.setVisible(false); panelPayments.setManaged(false); }
        if (panelChat != null)     { panelChat.setVisible(false);     panelChat.setManaged(false); }

        System.out.println("Giao diện Quản trị viên (Admin) đã tải thành công!");
        loadAllUsers();
        loadSystemRevenue();

        autoRefreshTimer = new Timeline(new KeyFrame(Duration.seconds(3), event -> {
            loadSystemRevenue();
            switch (activePanel) {
                case "AUCTIONS":  loadCategoryData(activeCatFilter); loadPendingProducts(); loadEndingProducts(); break;
                case "PAYMENTS":  loadPendingRequests();              break;
                default:          loadAllUsers();                     break;
            }
        }));
        autoRefreshTimer.setCycleCount(Timeline.INDEFINITE);
        autoRefreshTimer.play();
    }

    // ==========================================
    // PANEL NAVIGATION
    // ==========================================
    @FXML void handleNavOverview(ActionEvent event) {
        activePanel = "OVERVIEW";
        showPanel(panelOverview);
        setNavActive(btnNavOverview);
        setRightPanel(true);
        loadAllUsers();
    }

    @FXML void handleNavAuctions(ActionEvent event) {
        activePanel = "AUCTIONS";
        activeCatFilter = "";
        showPanel(panelAuctions);
        setNavActive(btnNavAuctions);
        setRightPanel(false);
        loadCategoryData("");
        loadPendingProducts();
        loadEndingProducts();
    }

    @FXML void handleNavPayments(ActionEvent event) {
        activePanel = "PAYMENTS";
        showPanel(panelPayments);
        setNavActive(btnNavPayments);
        setRightPanel(false);
        loadPendingRequests();
    }

    @FXML void handleNavChat(ActionEvent event) {
        activePanel = "CHAT";
        // hide VBox panels
        for (VBox p : new VBox[]{panelOverview, panelAuctions, panelPayments}) {
            if (p != null) { p.setVisible(false); p.setManaged(false); }
        }
        if (panelChat != null) { panelChat.setVisible(true); panelChat.setManaged(true); }
        setNavActive(btnNavChat);
        setRightPanel(false);
        loadChatUserList();
        if (chatAdminTimer != null) chatAdminTimer.stop();
        chatAdminTimer = new Timeline(new KeyFrame(Duration.seconds(3), e -> {
            loadChatUserList();
            if (currentChatUser != null) loadAdminMessages(currentChatUser);
        }));
        chatAdminTimer.setCycleCount(Timeline.INDEFINITE);
        chatAdminTimer.play();
    }

    private void showPanel(VBox active) {
        for (VBox p : new VBox[]{panelOverview, panelAuctions, panelPayments}) {
            if (p == null) continue;
            p.setVisible(p == active);
            p.setManaged(p == active);
        }
        if (panelChat != null) { panelChat.setVisible(false); panelChat.setManaged(false); }
        if (chatAdminTimer != null) { chatAdminTimer.stop(); chatAdminTimer = null; }
    }

    private void setNavActive(Button active) {
        for (Button b : new Button[]{btnNavOverview, btnNavAuctions, btnNavPayments, btnNavChat}) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add(b == active ? "neo-btn-red" : "neo-btn-dark");
        }
    }

    private void setRightPanel(boolean show) {
        if (rightUserDetailPanel != null) {
            rightUserDetailPanel.setVisible(show);
            rightUserDetailPanel.setManaged(show);
        }
    }

    // ============================================================
    // TRANG CÁ NHÂN CÔNG KHAI (admin xem full info)
    // ============================================================
    void openPublicProfile(String targetUsername) {
        if (targetUsername == null || targetUsername.isEmpty()) return;
        try {
            // Admin dùng ProfilePage.fxml (đầy đủ thông tin), chỉ tắt chức năng chỉnh sửa
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/ProfilePage.fxml"));
            javafx.scene.Parent profileRoot = loader.load();
            if (profileRoot instanceof javafx.scene.layout.Region r) {
                r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                r.setPrefSize(javafx.scene.layout.Region.USE_COMPUTED_SIZE,
                              javafx.scene.layout.Region.USE_COMPUTED_SIZE);
            }
            com.uet.auction.client.controller.ProfileController pc = loader.getController();
            pc.openAs(targetUsername, () -> adminRootStackPane.getChildren().remove(profileRoot));
            adminRootStackPane.getChildren().add(profileRoot);
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ==========================================
    // SYSTEM REVENUE
    // ==========================================
    private void loadSystemRevenue() {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_SYSTEM_REVENUE");
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    String revStr = response.substring(8).trim();
                    Platform.runLater(() -> {
                        if (lblStatRevenue != null) {
                            try {
                                long rev = Long.parseLong(revStr);
                                lblStatRevenue.setText(String.format("%,d VNĐ", rev).replace(",", "."));
                            } catch (Exception e) {
                                lblStatRevenue.setText(revStr + " VNĐ");
                            }
                        }
                    });
                }
            } catch (Exception e) {
                System.out.println("❌ Lỗi tải doanh thu hệ thống: " + e.getMessage());
            }
        }).start();
    }

    // ==========================================
    // LOAD USERS (OVERVIEW)
    // ==========================================
    private VBox createLoadingNode() {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-padding: 40px;");
        javafx.scene.control.ProgressIndicator pi = new javafx.scene.control.ProgressIndicator(-1.0);
        pi.setPrefSize(32, 32);
        pi.setStyle("-fx-accent: #D00000;");
        Label lbl = new Label("Đang tải dữ liệu...");
        lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 12px; -fx-font-style: italic;");
        box.getChildren().addAll(pi, lbl);
        return box;
    }

    private void loadAllUsers() {
        // Hiện loading nếu chỉ có header (index 0) mà chưa có dữ liệu
        if (vboxUserList != null && vboxUserList.getChildren().size() <= 1) {
            if (vboxUserList.getChildren().size() == 1)
                vboxUserList.getChildren().add(createLoadingNode());
        }
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_USERS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String dataStr = response.substring(8);
                    // Chỉ bỏ qua khi dữ liệu không rỗng và không đổi
                    if (!dataStr.isEmpty() && dataStr.equals(lastUserData)) return;
                    lastUserData = dataStr;

                    Platform.runLater(() -> {
                        if (vboxUserList == null) return;
                        if (vboxUserList.getChildren().size() > 1) {
                            vboxUserList.getChildren().remove(1, vboxUserList.getChildren().size());
                        }
                        if (dataStr.isEmpty()) {
                            Label lbl = new Label("Không có người dùng nào trong hệ thống.");
                            lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 12px; -fx-font-style: italic; -fx-padding: 20px;");
                            vboxUserList.getChildren().add(lbl);
                            if (lblStatUsers != null) lblStatUsers.setText("0");
                            if (lblStatPending != null) lblStatPending.setText("0");
                            return;
                        }
                        String[] users = dataStr.split(";");
                        int userCount = 0, pendingCount = 0;
                        for (String u : users) {
                            String[] info = u.split(",");
                            if (info.length >= 9) {
                                userCount++;
                                if (!info[6].equals("0")) pendingCount++;
                                if (!info[8].equals("0")) pendingCount++;
                                HBox row = createRow(info[0], info[1], info[2], info[3], info[4],
                                        info[5], info[6], info[7], info[8]);
                                vboxUserList.getChildren().add(row);
                            }
                        }
                        if (lblStatUsers != null) lblStatUsers.setText(String.valueOf(userCount));
                        if (lblStatPending != null) lblStatPending.setText(String.valueOf(pendingCount));
                    });
                } else {
                    System.out.println("Lỗi khi tải danh sách người dùng: " + response);
                }
            } catch (Exception e) {
                System.out.println("❌ Lỗi luồng ngầm Admin: " + e.getMessage());
            }
        }).start();
    }

    private HBox createRow(String id, String username, String email, String role, String balance,
                           String depAmt, String depId, String witAmt, String witId) {
        HBox row = new HBox(10);
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 15px 20px;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + id);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        Label lblName = new Label(username);
        lblName.setPrefWidth(150);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        lblName.setOnMouseClicked(e -> openPublicProfile(username));

        Label lblEmail = new Label(email);
        lblEmail.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblEmail, Priority.ALWAYS);
        lblEmail.setStyle("-fx-text-fill: #aaa;");

        Label lblRole = new Label(role);
        lblRole.setPrefWidth(100);
        lblRole.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold;");

        HBox actionBox = new HBox(8);
        actionBox.setAlignment(Pos.CENTER_RIGHT);
        actionBox.setPrefWidth(350);

        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-padding: 5 10; -fx-cursor: hand;");
        btnView.setOnAction(e -> showUserDetails(id, username, email, role, balance));

        Button btnDelete = new Button("XÓA");
        btnDelete.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-padding: 5 10; -fx-cursor: hand;");
        btnDelete.setOnAction(e -> handleDeleteUser(username));

        if (!depId.equals("0")) {
            Button btnApproveDep = new Button("NẠP(+" + depAmt + ")");
            btnApproveDep.setStyle("-fx-background-color: #4ade80; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnApproveDep.setOnAction(e -> handleProcessFinance("PROCESS_DEPOSIT", depId, "APPROVE",
                    "Cộng " + depAmt + " cho " + username));

            Button btnRejectDep = new Button("HỦY NẠP");
            btnRejectDep.setStyle("-fx-background-color: #ffb703; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnRejectDep.setOnAction(e -> handleProcessFinance("PROCESS_DEPOSIT", depId, "REJECT",
                    "Từ chối nạp tiền cho " + username));
            actionBox.getChildren().addAll(btnApproveDep, btnRejectDep);
        }

        if (!witId.equals("0")) {
            Button btnApproveWit = new Button("RÚT(-" + witAmt + ")");
            btnApproveWit.setStyle("-fx-background-color: #00b4d8; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnApproveWit.setOnAction(e -> handleProcessFinance("PROCESS_WITHDRAW", witId, "APPROVE",
                    "Xác nhận chuyển " + witAmt + " ra ngoài cho " + username));

            Button btnRejectWit = new Button("HỦY RÚT");
            btnRejectWit.setStyle("-fx-background-color: #ff4d4d; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnRejectWit.setOnAction(e -> handleProcessFinance("PROCESS_WITHDRAW", witId, "REJECT",
                    "Từ chối rút (hoàn tiền) cho " + username));
            actionBox.getChildren().addAll(btnApproveWit, btnRejectWit);
        }

        actionBox.getChildren().addAll(btnView, btnDelete);
        row.getChildren().addAll(lblId, lblName, lblEmail, lblRole, actionBox);
        return row;
    }

    private void showUserDetails(String id, String username, String email, String role, String balance) {
        selectedUsername = username;
        if (lblDetailId != null) lblDetailId.setText("#" + id);
        if (lblDetailUsername != null) lblDetailUsername.setText(username.toUpperCase());
        if (lblDetailEmail != null) lblDetailEmail.setText(email);
        if (lblDetailRole != null) lblDetailRole.setText(role);
        if (lblDetailBalance != null) {
            try {
                long bal = Long.parseLong(balance.trim());
                lblDetailBalance.setText(String.format("%,d VNĐ", bal).replace(",", "."));
            } catch (Exception e) {
                lblDetailBalance.setText(balance + " VNĐ");
            }
        }
    }

    // ==========================================
    // PENDING PRODUCTS (AUCTIONS PANEL)
    // ==========================================
    private void loadPendingProducts() {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_PENDING_PRODUCTS");
                String response = in.readLine();

                Platform.runLater(() -> {
                    if (vboxPendingProducts == null) return;
                    vboxPendingProducts.getChildren().clear();

                    if (response == null || !response.startsWith("SUCCESS;")) return;
                    String data = response.substring(8);

                    if (data.isEmpty()) {
                        Label lbl = new Label("Không có sản phẩm nào đang chờ duyệt.");
                        lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px; -fx-padding: 15px;");
                        vboxPendingProducts.getChildren().add(lbl);
                        if (lblPendingProductCount != null) lblPendingProductCount.setText("(0)");
                        return;
                    }

                    String[] items = data.split(";", -1);
                    int count = 0;
                    for (String item : items) {
                        if (item.trim().isEmpty()) continue;
                        String[] p = item.split("#", -1);
                        if (p.length >= 6) {
                            vboxPendingProducts.getChildren().add(
                                createPendingRow(p[0], p[1], p[2], p[3], p[4], p[5]));
                            count++;
                        }
                    }
                    if (lblPendingProductCount != null)
                        lblPendingProductCount.setText("(" + count + ")");
                });
            } catch (Exception e) {
                System.out.println("❌ Lỗi tải sản phẩm chờ duyệt: " + e.getMessage());
            }
        }).start();
    }

    // id, name, category, startPrice, seller, specificDetails
    private HBox createPendingRow(String id, String name, String category, String startPrice,
                                   String seller, String specificDetails) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #1a1507; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");

        Label lblId = new Label("#" + id);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #ffd700; -fx-font-weight: bold;");

        Label lblName = new Label(name);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblSeller = new Label(seller);
        lblSeller.setPrefWidth(100);
        lblSeller.setStyle("-fx-text-fill: #fb923c; -fx-font-size: 11px; -fx-cursor: hand;");
        lblSeller.setOnMouseClicked(e -> openPublicProfile(seller));

        Label lblCat = new Label(category);
        lblCat.setPrefWidth(100);
        lblCat.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px;");

        Label lblPrice = new Label(formatPrice(startPrice));
        lblPrice.setPrefWidth(120);
        lblPrice.setAlignment(Pos.CENTER_RIGHT);
        lblPrice.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900;");

        HBox actions = new HBox(8);
        actions.setPrefWidth(200);
        actions.setAlignment(Pos.CENTER);

        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 10;");
        btnView.setOnAction(e -> showPendingProductDetail(id, name, category, startPrice, seller, specificDetails));

        Button btnApprove = new Button("✔ DUYỆT");
        btnApprove.setStyle("-fx-background-color: #4ade80; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 10;");
        btnApprove.setOnAction(e -> handleReviewProduct(id, true, row));

        Button btnReject = new Button("✕ TỪ CHỐI");
        btnReject.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 10;");
        btnReject.setOnAction(e -> handleReviewProduct(id, false, row));

        actions.getChildren().addAll(btnView, btnApprove, btnReject);
        row.getChildren().addAll(lblId, lblName, lblSeller, lblCat, lblPrice, actions);
        return row;
    }

    private void showPendingProductDetail(String id, String name, String category,
                                           String startPrice, String seller, String specificDetails) {
        String[] parts = specificDetails.split("\\|", -1);
        String d1 = parts.length > 0 ? parts[0] : "---";
        String d2 = parts.length > 1 ? parts[1] : "---";

        String[] labels;
        switch (category.toUpperCase()) {
            case "VEHICLE":     labels = new String[]{"Động cơ", "Số km"}; break;
            case "ELECTRONICS": labels = new String[]{"Hãng", "Bảo hành (tháng)"}; break;
            case "ART":         labels = new String[]{"Tác giả", "Năm sáng tác"}; break;
            case "ANTIQUE":     labels = new String[]{"Thời kỳ", "Chất liệu"}; break;
            default:            labels = new String[]{"Mô tả", "Tình trạng"}; break;
        }

        VBox popup = new VBox(0);
        popup.setMaxSize(480, javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #0a1130; -fx-border-color: black; -fx-border-width: 3px; -fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        VBox header = new VBox(6);
        header.setStyle("-fx-background-color: #D00000; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 20px 25px;");
        Label lblTag = new Label("CHI TIẾT SẢN PHẨM CHỜ DUYỆT");
        lblTag.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblTitle = new Label("#" + id + "  " + name.toUpperCase());
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: 900;");
        lblTitle.setWrapText(true);
        header.getChildren().addAll(lblTag, lblTitle);

        VBox body = new VBox(0);
        body.getChildren().addAll(
            createInfoRow("NGƯỜI BÁN",     seller,                 "#0d1228", "#ffb4a8", () -> openPublicProfile(seller)),
            createInfoRow("DANH MỤC",       category,              "#0a1130", "#b8b6d0"),
            createInfoRow("GIÁ KHỞI ĐIỂM",  formatPrice(startPrice),"#0d1228", "#4ade80"),
            createInfoRow(labels[0].toUpperCase(), d1,             "#0a1130", "white"),
            createInfoRow(labels[1].toUpperCase(), d2,             "#0d1228", "white")
        );

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black; -fx-border-width: 3px 0 0 0; -fx-padding: 15px 25px;");
        Button btnClose = new Button("ĐÓNG");
        btnClose.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-border-color: black; -fx-border-width: 3px; -fx-padding: 8 30; -fx-cursor: hand;");
        footer.getChildren().add(btnClose);

        popup.getChildren().addAll(header, body, footer);
        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        btnClose.setOnAction(ev -> adminRootStackPane.getChildren().remove(dimmer));
        dimmer.setOnMouseClicked(ev -> { if (ev.getTarget() == dimmer) adminRootStackPane.getChildren().remove(dimmer); });
        adminRootStackPane.getChildren().add(dimmer);
    }

    private HBox createInfoRow(String label, String value, String bg, String valueColor) {
        return createInfoRow(label, value, bg, valueColor, null);
    }

    private HBox createInfoRow(String label, String value, String bg, String valueColor, Runnable onClick) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bg + "; -fx-border-color: #1a1a2e; -fx-border-width: 0 0 1px 0; -fx-padding: 14px 25px;");
        Label lblKey = new Label(label);
        lblKey.setPrefWidth(140);
        lblKey.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblVal = new Label(value);
        lblVal.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblVal, Priority.ALWAYS);
        lblVal.setWrapText(true);
        String valStyle = "-fx-text-fill: " + valueColor + "; -fx-font-weight: bold; -fx-font-size: 13px;";
        if (onClick != null) {
            valStyle += " -fx-cursor: hand;";
            lblVal.setOnMouseClicked(e -> onClick.run());
        }
        lblVal.setStyle(valStyle);
        row.getChildren().addAll(lblKey, lblVal);
        return row;
    }

    private void handleReviewProduct(String id, boolean approve, HBox row) {
        String action = approve ? "duyệt" : "từ chối";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận");
        confirm.setHeaderText("Bạn muốn " + action + " sản phẩm #" + id + "?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (vboxPendingProducts != null) vboxPendingProducts.getChildren().remove(row);
            new Thread(() -> {
                try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                    out.println("REVIEW_PRODUCT;" + id + ";" + (approve ? "APPROVE" : "REJECT"));
                    in.readLine();
                    Platform.runLater(() -> loadPendingProducts());
                } catch (Exception e) { e.printStackTrace(); }
            }).start();
        }
    }

    // ==========================================
    // ENDING PRODUCTS (AUCTIONS PANEL)
    // ==========================================
    private void loadEndingProducts() {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ENDING_PRODUCTS");
                String response = in.readLine();

                Platform.runLater(() -> {
                    if (vboxEndingProducts == null) return;
                    vboxEndingProducts.getChildren().clear();

                    if (response == null || !response.startsWith("SUCCESS;")) return;
                    String data = response.substring(8);

                    if (data.isEmpty()) {
                        Label lbl = new Label("Không có phiên nào đang chờ kết thúc.");
                        lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px; -fx-padding: 15px;");
                        vboxEndingProducts.getChildren().add(lbl);
                        if (lblEndingProductCount != null) lblEndingProductCount.setText("(0)");
                        return;
                    }

                    String[] items = data.split(";", -1);
                    int count = 0;
                    for (String item : items) {
                        if (item.trim().isEmpty()) continue;
                        String[] p = item.split("#", -1);
                        if (p.length >= 6) {
                            vboxEndingProducts.getChildren().add(
                                createEndingRow(p[0], p[1], p[2], p[3], p[4], p[5]));
                            count++;
                        }
                    }
                    if (lblEndingProductCount != null)
                        lblEndingProductCount.setText("(" + count + ")");
                });
            } catch (Exception e) {
                System.out.println("❌ Lỗi tải sản phẩm chờ kết thúc: " + e.getMessage());
            }
        }).start();
    }

    // id, name, category, currentPrice, seller, highestBidder
    private HBox createEndingRow(String id, String name, String category,
                                  String currentPrice, String seller, String highestBidder) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #1a0e05; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");

        Label lblId = new Label("#" + id);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #fb923c; -fx-font-weight: bold;");

        Label lblName = new Label(name);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblSeller = new Label(seller);
        lblSeller.setPrefWidth(100);
        lblSeller.setStyle("-fx-text-fill: #fb923c; -fx-font-size: 11px; -fx-cursor: hand;");
        lblSeller.setOnMouseClicked(e -> openPublicProfile(seller));

        String winnerDisplay = highestBidder.equals("CHƯA CÓ") ? "—" : highestBidder;
        Label lblWinner = new Label(winnerDisplay);
        lblWinner.setPrefWidth(130);
        lblWinner.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold; -fx-font-size: 11px;" +
                           (!winnerDisplay.equals("—") ? " -fx-cursor: hand;" : ""));
        if (!winnerDisplay.equals("—")) {
            final String hw = highestBidder;
            lblWinner.setOnMouseClicked(e -> openPublicProfile(hw));
        }

        Label lblPrice = new Label(formatPrice(currentPrice));
        lblPrice.setPrefWidth(120);
        lblPrice.setAlignment(Pos.CENTER_RIGHT);
        lblPrice.setStyle("-fx-text-fill: #ffd700; -fx-font-weight: 900;");

        HBox actions = new HBox(6);
        actions.setPrefWidth(210);
        actions.setAlignment(Pos.CENTER);

        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 8;");
        btnView.setOnAction(e -> loadAndShowProductDetail(id));

        Button btnApprove = new Button("✔ DUYỆT KẾT THÚC");
        btnApprove.setStyle("-fx-background-color: #fb923c; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 8;");
        btnApprove.setOnAction(e -> handleApproveEndAuction(id, name, row));

        Button btnReject = new Button("✕ TỪ CHỐI");
        btnReject.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 8;");
        btnReject.setOnAction(e -> handleRejectEndRequest(id, row));

        actions.getChildren().addAll(btnView, btnApprove, btnReject);
        row.getChildren().addAll(lblId, lblName, lblSeller, lblWinner, lblPrice, actions);
        return row;
    }

    private void handleApproveEndAuction(String id, String name, HBox row) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Duyệt kết thúc phiên");
        confirm.setHeaderText("Kết thúc phiên đấu giá \"" + name + "\" (#" + id + ")?");
        confirm.setContentText("Bidder cao nhất sẽ thắng. Tiền sẽ được thanh toán ngay.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (vboxEndingProducts != null) vboxEndingProducts.getChildren().remove(row);
            new Thread(() -> {
                try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                    out.println("APPROVE_END_AUCTION;" + id);
                    String response = in.readLine();
                    boolean ok = response != null && response.startsWith("SUCCESS");
                    Platform.runLater(() -> {
                        showAlert(ok ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR,
                                  ok ? "Thành công" : "Lỗi",
                                  ok ? "Đã kết thúc phiên #" + id + " và thanh toán thành công!"
                                     : "Không thể xử lý yêu cầu.");
                        loadEndingProducts();
                        loadCategoryData(activeCatFilter);
                    });
                } catch (Exception e) { e.printStackTrace(); }
            }).start();
        }
    }

    private void handleRejectEndRequest(String id, HBox row) {
        if (vboxEndingProducts != null) vboxEndingProducts.getChildren().remove(row);
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("REJECT_END_REQUEST;" + id);
                in.readLine();
                Platform.runLater(() -> loadEndingProducts());
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    // ==========================================
    // CATEGORY DATA (AUCTIONS PANEL)
    // ==========================================
    @FXML void handleFilterCatAll(ActionEvent event) {
        activeCatFilter = "";
        setCatNavActive(btnCatAll);
        loadCategoryData("");
    }

    @FXML void handleFilterCatVehicle(ActionEvent event) {
        activeCatFilter = "VEHICLE";
        setCatNavActive(btnCatVehicle);
        loadCategoryData("VEHICLE");
    }

    @FXML void handleFilterCatElec(ActionEvent event) {
        activeCatFilter = "ELECTRONICS";
        setCatNavActive(btnCatElec);
        loadCategoryData("ELECTRONICS");
    }

    @FXML void handleFilterCatArt(ActionEvent event) {
        activeCatFilter = "ART";
        setCatNavActive(btnCatArt);
        loadCategoryData("ART");
    }

    @FXML void handleFilterCatAntique(ActionEvent event) {
        activeCatFilter = "ANTIQUE";
        setCatNavActive(btnCatAntique);
        loadCategoryData("ANTIQUE");
    }

    private void setCatNavActive(Button active) {
        for (Button b : new Button[]{btnCatAll, btnCatVehicle, btnCatElec, btnCatArt, btnCatAntique}) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add(b == active ? "neo-btn-red" : "neo-btn-dark");
        }
    }

    private void loadCategoryData(String filterCat) {
        if (vboxCategoryList != null && vboxCategoryList.getChildren().isEmpty()) {
            vboxCategoryList.getChildren().add(createLoadingNode());
        }
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_AUCTIONS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String data = response.length() > 8 ? response.substring(8) : "";
                    Platform.runLater(() -> {
                        if (vboxCategoryList == null) return;
                        vboxCategoryList.getChildren().clear();
                        int vehicle = 0, electronics = 0, art = 0, antique = 0, other = 0;

                        if (data.isEmpty()) {
                            Label lbl = new Label("Hiện không có phiên đấu giá nào đang diễn ra.");
                            lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 12px; -fx-font-style: italic; -fx-padding: 20px;");
                            vboxCategoryList.getChildren().add(lbl);
                        }
                        if (!data.isEmpty()) {
                            String[] items = data.split(";", -1);
                            for (String item : items) {
                                if (item.trim().isEmpty()) continue;
                                String[] p = item.split("#", -1);
                                if (p.length < 6) continue;
                                String cat = p[5].toUpperCase();
                                switch (cat) {
                                    case "VEHICLE": vehicle++; break;
                                    case "ELECTRONICS": electronics++; break;
                                    case "ART": art++; break;
                                    case "ANTIQUE": antique++; break;
                                    default: other++; break;
                                }
                                boolean matches = filterCat.isEmpty() || cat.equals(filterCat.toUpperCase());
                                if (matches) {
                                    String price = p.length > 2 ? p[2] : "0";
                                    HBox row = createProductRow(p[0], p[1], p[5], price);
                                    vboxCategoryList.getChildren().add(row);
                                }
                            }
                        }
                        if (lblCatVehicle != null) lblCatVehicle.setText(vehicle + " phiên");
                        if (lblCatElectronics != null) lblCatElectronics.setText(electronics + " phiên");
                        if (lblCatArt != null) lblCatArt.setText(art + " phiên");
                        if (lblCatAntique != null) lblCatAntique.setText(antique + " phiên");
                        if (lblCatOther != null) lblCatOther.setText(other + " phiên");
                    });
                }
            } catch (Exception e) {
                System.out.println("❌ Lỗi tải danh mục: " + e.getMessage());
            }
        }).start();
    }

    private HBox createProductRow(String id, String name, String category, String price) {
        HBox row = new HBox();
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + id);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        Label lblName = new Label(name);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblCat = new Label(category);
        lblCat.setPrefWidth(100);
        lblCat.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");

        Label lblPrice = new Label(formatPrice(price));
        lblPrice.setPrefWidth(120);
        lblPrice.setAlignment(Pos.CENTER_RIGHT);
        lblPrice.setStyle("-fx-text-fill: #ffd700; -fx-font-weight: 900;");

        Label lblStatus = new Label("ĐANG CHẠY");
        lblStatus.setPrefWidth(90);
        lblStatus.setAlignment(Pos.CENTER);
        lblStatus.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold; -fx-font-size: 10px;");

        HBox actions = new HBox(6);
        actions.setPrefWidth(150);
        actions.setAlignment(Pos.CENTER);

        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 10;");
        btnView.setOnAction(e -> loadAndShowProductDetail(id));

        Button btnDelete = new Button("XÓA");
        btnDelete.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 5 10;");
        btnDelete.setOnAction(e -> showDeleteConfirm(id, name, row));

        actions.getChildren().addAll(btnView, btnDelete);
        row.getChildren().addAll(lblId, lblName, lblCat, lblPrice, lblStatus, actions);
        return row;
    }

    private void loadAndShowProductDetail(String id) {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_PRODUCT_DETAIL;" + id);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    // format: id#name#category#specificDetails#startPrice#currentPrice#seller
                    String[] p = response.substring(8).split("#", -1);
                    if (p.length >= 6) {
                        String name        = p[1];
                        String category    = p[2];
                        String details     = p[3];
                        String startPrice  = p[4];
                        String currentPrice = p[5];
                        String seller      = p.length > 6 ? p[6] : "---";
                        Platform.runLater(() ->
                            showActiveProductDetail(id, name, category, startPrice, currentPrice, seller, details));
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void showActiveProductDetail(String id, String name, String category,
                                          String startPrice, String currentPrice,
                                          String seller, String specificDetails) {
        String[] parts = specificDetails.split("\\|", -1);
        String d1 = parts.length > 0 ? parts[0] : "---";
        String d2 = parts.length > 1 ? parts[1] : "---";

        String[] labels;
        switch (category.toUpperCase()) {
            case "VEHICLE":     labels = new String[]{"Động cơ", "Số km đã đi"}; break;
            case "ELECTRONICS": labels = new String[]{"Hãng sản xuất", "Bảo hành (tháng)"}; break;
            case "ART":         labels = new String[]{"Tác giả / Họa sĩ", "Năm sáng tác"}; break;
            case "ANTIQUE":     labels = new String[]{"Thời kỳ / Triều đại", "Chất liệu"}; break;
            case "GENERAL":
            default:            labels = new String[]{"Mô tả ngắn", "Tình trạng"}; break;
        }

        VBox popup = new VBox(0);
        popup.setMaxSize(480, Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #0a1130; -fx-border-color: black; -fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        VBox header = new VBox(6);
        header.setStyle("-fx-background-color: #1a472a; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 20px 25px;");
        Label lblTag = new Label("CHI TIẾT PHIÊN ĐẤU GIÁ ĐANG CHẠY");
        lblTag.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblTitle = new Label("#" + id + "  " + name.toUpperCase());
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: 900;");
        lblTitle.setWrapText(true);
        header.getChildren().addAll(lblTag, lblTitle);

        VBox body = new VBox(0);
        body.getChildren().addAll(
            createInfoRow("NGƯỜI BÁN",       seller,                   "#0d1228", "#ffb4a8", () -> openPublicProfile(seller)),
            createInfoRow("DANH MỤC",         category,                 "#0a1130", "#b8b6d0"),
            createInfoRow("GIÁ KHỞI ĐIỂM",    formatPrice(startPrice),  "#0d1228", "#8c8c8c"),
            createInfoRow("GIÁ HIỆN TẠI",     formatPrice(currentPrice),"#0a1130", "#4ade80"),
            createInfoRow(labels[0].toUpperCase(), d1,                  "#0d1228", "white"),
            createInfoRow(labels[1].toUpperCase(), d2,                  "#0a1130", "white")
        );

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black; -fx-border-width: 3px 0 0 0; -fx-padding: 15px 25px;");
        Button btnClose = new Button("ĐÓNG");
        btnClose.setStyle("-fx-background-color: #4ade80; -fx-text-fill: black; -fx-font-weight: 900;" +
                          "-fx-border-color: black; -fx-border-width: 3px; -fx-padding: 8 30; -fx-cursor: hand;");
        footer.getChildren().add(btnClose);

        popup.getChildren().addAll(header, body, footer);
        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        btnClose.setOnAction(ev -> adminRootStackPane.getChildren().remove(dimmer));
        dimmer.setOnMouseClicked(ev -> { if (ev.getTarget() == dimmer) adminRootStackPane.getChildren().remove(dimmer); });
        adminRootStackPane.getChildren().add(dimmer);
    }

    // ==========================================
    // XÓA SẢN PHẨM (ADMIN)
    // ==========================================
    private void showDeleteConfirm(String id, String name, HBox row) {
        VBox popup = new VBox(0);
        popup.setMaxSize(460, Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #1a0a0a; -fx-border-color: black; -fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        // Header đỏ
        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: #D00000; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 25px;");
        Label lblIcon = new Label("⚠");
        lblIcon.setStyle("-fx-font-size: 42px;");
        Label lblTitle = new Label("XÁC NHẬN XÓA SẢN PHẨM");
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: 900;");
        header.getChildren().addAll(lblIcon, lblTitle);

        // Body
        VBox body = new VBox(14);
        body.setAlignment(Pos.CENTER);
        body.setStyle("-fx-padding: 28px 30px;");

        Label lblProduct = new Label("\"" + name + "\"");
        lblProduct.setStyle("-fx-text-fill: #ffd700; -fx-font-size: 15px; -fx-font-weight: 900;");
        lblProduct.setWrapText(true);
        lblProduct.setAlignment(Pos.CENTER);
        lblProduct.setMaxWidth(Double.MAX_VALUE);

        Label lblWarn = new Label("Sản phẩm sẽ bị xóa vĩnh viễn khỏi sàn.\nTiền của người đang top bid sẽ được hoàn trả tự động về ví.");
        lblWarn.setStyle("-fx-text-fill: #ffb4a8; -fx-font-size: 12px; -fx-font-style: italic;");
        lblWarn.setWrapText(true);
        lblWarn.setAlignment(Pos.CENTER);
        lblWarn.setMaxWidth(Double.MAX_VALUE);

        HBox btnRow = new HBox(15);
        btnRow.setAlignment(Pos.CENTER);

        Button btnConfirm = new Button("🗑  XÁC NHẬN XÓA");
        btnConfirm.setPrefHeight(48);
        btnConfirm.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900;" +
                            "-fx-font-size: 13px; -fx-border-color: black; -fx-border-width: 3px;" +
                            "-fx-cursor: hand; -fx-padding: 10 25;" +
                            "-fx-effect: dropshadow(one-pass-box,black,0,1.0,3,3);");

        Button btnCancel = new Button("✕  HỦY BỎ");
        btnCancel.setPrefHeight(48);
        btnCancel.setStyle("-fx-background-color: #232941; -fx-text-fill: white; -fx-font-weight: 900;" +
                           "-fx-font-size: 13px; -fx-border-color: black; -fx-border-width: 3px;" +
                           "-fx-cursor: hand; -fx-padding: 10 25;");

        btnRow.getChildren().addAll(btnConfirm, btnCancel);
        body.getChildren().addAll(lblProduct, lblWarn, btnRow);

        // Bottom bar
        javafx.scene.layout.Region bottomBar = new javafx.scene.layout.Region();
        bottomBar.setPrefHeight(7);
        bottomBar.setStyle("-fx-background-color: linear-gradient(to right, black, #D00000, black);");

        popup.getChildren().addAll(header, body, bottomBar);

        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        adminRootStackPane.getChildren().add(dimmer);

        btnCancel.setOnAction(ev -> adminRootStackPane.getChildren().remove(dimmer));
        dimmer.setOnMouseClicked(ev -> { if (ev.getTarget() == dimmer) adminRootStackPane.getChildren().remove(dimmer); });
        btnConfirm.setOnAction(ev -> {
            adminRootStackPane.getChildren().remove(dimmer);
            executeDeleteProduct(id, name, row);
        });
    }

    private void executeDeleteProduct(String id, String name, HBox row) {
        if (vboxCategoryList != null) vboxCategoryList.getChildren().remove(row);
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("DELETE_PRODUCT;" + id);
                String response = in.readLine();
                boolean success = response != null && response.startsWith("SUCCESS");
                Platform.runLater(() -> {
                    showDeleteResult(success, name);
                    if (success) loadCategoryData(activeCatFilter);
                    else         loadCategoryData(activeCatFilter); // tải lại dù thất bại để phục hồi row
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showDeleteResult(false, name);
                    loadCategoryData(activeCatFilter);
                });
            }
        }).start();
    }

    private void showDeleteResult(boolean success, String name) {
        VBox popup = new VBox(0);
        popup.setMaxSize(420, Region.USE_PREF_SIZE);
        String headerColor = success ? "#0d1f0d" : "#2d0505";
        String accentColor = success ? "#4ade80" : "#D00000";
        popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black; -fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: " + headerColor + "; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 25px;");
        Label lblIcon = new Label(success ? "✔" : "✕");
        lblIcon.setStyle("-fx-font-size: 48px; -fx-text-fill: " + accentColor + ";");
        Label lblTag = new Label(success ? "THÀNH CÔNG" : "THẤT BẠI");
        lblTag.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " + (success ? "#0d1f0d" : "white") +
                        "; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 3 14;");
        header.getChildren().addAll(lblIcon, lblTag);

        VBox body = new VBox(10);
        body.setAlignment(Pos.CENTER);
        body.setStyle("-fx-padding: 25px 30px;");
        Label lblTitle = new Label(success ? "ĐÃ XÓA SẢN PHẨM" : "KHÔNG THỂ XÓA");
        lblTitle.setStyle("-fx-text-fill: " + accentColor + "; -fx-font-size: 22px; -fx-font-weight: 900;");
        Label lblSub = new Label("\"" + name + "\"");
        lblSub.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;");
        lblSub.setWrapText(true);
        lblSub.setAlignment(Pos.CENTER);
        lblSub.setMaxWidth(Double.MAX_VALUE);
        Label lblDesc = new Label(success ? "Sản phẩm đã bị gỡ khỏi sàn thành công."
                                          : "Sản phẩm không tồn tại hoặc đã bị xóa trước đó.");
        lblDesc.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px; -fx-font-style: italic;");
        body.getChildren().addAll(lblTitle, lblSub, lblDesc);

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black; -fx-border-width: 3px 0 0 0; -fx-padding: 15px;");
        Button btnClose = new Button("✔  ĐÃ HIỂU");
        btnClose.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " + (success ? "#0d1f0d" : "white") +
                          "; -fx-font-weight: 900; -fx-font-size: 13px; -fx-border-color: black; -fx-border-width: 3px;" +
                          "-fx-padding: 10 40; -fx-cursor: hand;");
        footer.getChildren().add(btnClose);

        javafx.scene.layout.Region bottomBar = new javafx.scene.layout.Region();
        bottomBar.setPrefHeight(7);
        bottomBar.setStyle("-fx-background-color: linear-gradient(to right, black, " + accentColor + ", black);");

        popup.getChildren().addAll(header, body, footer, bottomBar);
        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        btnClose.setOnAction(ev -> adminRootStackPane.getChildren().remove(dimmer));
        adminRootStackPane.getChildren().add(dimmer);
    }

    // ==========================================
    // PENDING REQUESTS (PAYMENTS PANEL)
    // ==========================================
    private void loadPendingRequests() {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_USERS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String dataStr = response.substring(8);
                    Platform.runLater(() -> {
                        if (vboxDepositRequests != null) vboxDepositRequests.getChildren().clear();
                        if (vboxWithdrawRequests != null) vboxWithdrawRequests.getChildren().clear();
                        int depCount = 0, witCount = 0;

                        String[] users = dataStr.split(";");
                        for (String u : users) {
                            String[] info = u.split(",");
                            if (info.length >= 9) {
                                String username = info[1];
                                String depAmt = info[5], depId = info[6];
                                String witAmt = info[7], witId = info[8];

                                if (!depId.equals("0") && vboxDepositRequests != null) {
                                    depCount++;
                                    vboxDepositRequests.getChildren().add(
                                            createRequestRow(depId, username, depAmt, "DEPOSIT"));
                                }
                                if (!witId.equals("0") && vboxWithdrawRequests != null) {
                                    witCount++;
                                    vboxWithdrawRequests.getChildren().add(
                                            createRequestRow(witId, username, witAmt, "WITHDRAW"));
                                }
                            }
                        }
                        if (lblPendingDepositCount != null) lblPendingDepositCount.setText("(" + depCount + ")");
                        if (lblPendingWithdrawCount != null) lblPendingWithdrawCount.setText("(" + witCount + ")");
                    });
                }
            } catch (Exception e) {
                System.out.println("❌ Lỗi tải yêu cầu thanh toán: " + e.getMessage());
            }
        }).start();
    }

    private HBox createRequestRow(String reqId, String username, String amount, String type) {
        HBox row = new HBox();
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + reqId);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        Label lblName = new Label(username);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        lblName.setOnMouseClicked(e -> openPublicProfile(username));

        Label lblAmt = new Label(formatPrice(amount));
        lblAmt.setPrefWidth(120);
        lblAmt.setAlignment(Pos.CENTER_RIGHT);
        lblAmt.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900;");

        HBox actions = new HBox(8);
        actions.setPrefWidth(150);
        actions.setAlignment(Pos.CENTER);
        String endpoint = type.equals("DEPOSIT") ? "PROCESS_DEPOSIT" : "PROCESS_WITHDRAW";

        Button btnApprove = new Button("DUYỆT");
        btnApprove.setStyle("-fx-background-color: #4ade80; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand;");
        btnApprove.setOnAction(e -> {
            handleProcessFinance(endpoint, reqId, "APPROVE", "Duyệt " + amount + " cho " + username);
            loadPendingRequests();
        });

        Button btnReject = new Button("TỪ CHỐI");
        btnReject.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand;");
        btnReject.setOnAction(e -> {
            handleProcessFinance(endpoint, reqId, "REJECT", "Từ chối " + amount + " của " + username);
            loadPendingRequests();
        });

        actions.getChildren().addAll(btnApprove, btnReject);
        row.getChildren().addAll(lblId, lblName, lblAmt, actions);
        return row;
    }

    // ==========================================
    // DELETE USER
    // ==========================================
    @FXML void handleDeleteSelectedUser(ActionEvent event) {
        if (selectedUsername.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Nhấn nút XEM ở danh sách để chọn người dùng trước!");
            return;
        }
        handleDeleteUser(selectedUsername);
    }

    private void handleDeleteUser(String username) {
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
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("DELETE_USER;" + username);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa tài khoản: " + username);
                    selectedUsername = "";
                    lastUserData = "";
                    loadAllUsers();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Lỗi", "Server từ chối lệnh xóa!");
                }
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Lỗi kết nối", "Không thể liên lạc với máy chủ.");
            }
        }
    }

    // ==========================================
    // FINANCE PROCESSING
    // ==========================================
    private void handleProcessFinance(String endpoint, String reqId, String action, String message) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận Giao dịch");
        confirm.setHeaderText(message + "?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println(endpoint + ";" + reqId + ";" + action);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    lastUserData = "";
                    loadAllUsers();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // ==========================================
    // AUCTION RESULT OVERLAY
    // ==========================================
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
                    lblResultTitle.setText("ĐÃ KẾT THÚC");
                    lblResultTitle.setStyle("-fx-text-fill: #D00000; -fx-font-size: 42px; -fx-font-weight: 900;");
                }
                if (lblResultSub != null) lblResultSub.setText("PHIÊN ĐẤU GIÁ ĐÃ ĐÓNG MÀ KHÔNG CÓ NGƯỜI THẮNG");
                if (bottomBar != null) bottomBar.setStyle(
                        "-fx-background-color: linear-gradient(to right, black, #D00000, black);");
            }

            if (lblResultProd != null) lblResultProd.setText(productName);
            if (lblResultPrice != null) lblResultPrice.setText(String.format("%,d VNĐ", price).replace(",", "."));
            if (lblResultExtra != null) lblResultExtra.setText(extra);

            popupRoot.setMaxSize(520, Region.USE_PREF_SIZE);
            StackPane dimmer = new StackPane(popupRoot);
            dimmer.setAlignment(Pos.CENTER);
            dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.8);");
            if (btnClose != null) btnClose.setOnAction(e -> {
                if (adminRootStackPane != null) adminRootStackPane.getChildren().remove(dimmer);
            });
            if (adminRootStackPane != null) adminRootStackPane.getChildren().add(dimmer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==========================================
    // CHAT ADMIN
    // ==========================================
    private void loadChatUserList() {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_CHAT_USERS");
                String response = in.readLine();
                Platform.runLater(() -> {
                    if (vboxChatUserList == null) return;
                    vboxChatUserList.getChildren().clear();
                    if (response == null || !response.startsWith("SUCCESS;")) return;
                    String data = response.substring(8);
                    if (data.isEmpty()) {
                        Label lbl = new Label("Chưa có cuộc hội thoại nào.");
                        lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-padding: 15px;");
                        vboxChatUserList.getChildren().add(lbl);
                        return;
                    }
                    // Format: username|role|lastMsg;...
                    for (String entry : data.split(";")) {
                        if (entry.trim().isEmpty()) continue;
                        String[] parts = entry.split("\\|", 3);
                        String username = parts[0];
                        String role     = parts.length > 1 ? parts[1] : "BIDDER";
                        String lastMsg  = parts.length > 2 ? parts[2] : "";
                        vboxChatUserList.getChildren().add(
                                buildChatUserCard(username, role, lastMsg));
                    }
                });
            } catch (Exception e) {}
        }).start();
    }

    private VBox buildChatUserCard(String username, String role, String lastMsg) {
        boolean selected = username.equals(currentChatUser);

        VBox card = new VBox(0);
        card.setStyle("-fx-background-color: " + (selected ? "#D00000" : "#0d1228") +
                      "; -fx-border-color: #1a1a2e; -fx-border-width: 0 0 2px 0; -fx-cursor: hand;");
        card.setPadding(new javafx.geometry.Insets(14, 16, 14, 16));

        // Row: avatar + info
        HBox row = new HBox(13);
        row.setAlignment(Pos.CENTER_LEFT);

        // ── Avatar tròn ────────────────────────────────
        javafx.scene.layout.StackPane avatarPane = new javafx.scene.layout.StackPane();
        avatarPane.setPrefSize(50, 50);
        avatarPane.setMinSize(50, 50);

        javafx.scene.shape.Circle bg = new javafx.scene.shape.Circle(25);
        bg.setFill(javafx.scene.paint.Color.web(selected ? "#8b0000" : "#232941"));
        bg.setStroke(javafx.scene.paint.Color.web(selected ? "white" : "#444"));
        bg.setStrokeWidth(2);

        Label lblInitial = new Label(username.isEmpty() ? "?" :
                String.valueOf(username.charAt(0)).toUpperCase());
        lblInitial.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: 900;");

        javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView();
        iv.setFitWidth(50); iv.setFitHeight(50); iv.setPreserveRatio(false);
        javafx.scene.shape.Circle clip = new javafx.scene.shape.Circle(25, 25, 25);
        iv.setClip(clip);

        avatarPane.getChildren().addAll(bg, lblInitial, iv);

        // Load avatar async
        new Thread(() -> {
            try (Socket s = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter o = new PrintWriter(s.getOutputStream(), true);
                 BufferedReader i = new BufferedReader(new InputStreamReader(s.getInputStream()))) {
                o.println("GET_AVATAR;" + username);
                String resp = i.readLine();
                if (resp != null && resp.startsWith("SUCCESS;")) {
                    byte[] bytes = java.util.Base64.getDecoder()
                            .decode(com.uet.auction.client.ServerConfig.payload(resp));
                    javafx.scene.image.Image img =
                            new javafx.scene.image.Image(new java.io.ByteArrayInputStream(bytes));
                    Platform.runLater(() -> {
                        iv.setImage(img);
                        lblInitial.setVisible(false);
                    });
                }
            } catch (Exception ignored) {}
        }).start();

        // ── Thông tin user ─────────────────────────────
        VBox info = new VBox(5);
        HBox.setHgrow(info, Priority.ALWAYS);

        // Tên + badge role trên cùng 1 dòng
        HBox nameLine = new HBox(8);
        nameLine.setAlignment(Pos.CENTER_LEFT);
        Label lblName = new Label(username);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 13px;");

        String badgeBg    = role.equals("SELLER") ? "#fb923c" : role.equals("ADMIN") ? "#c084fc" : "#D00000";
        String badgeFg    = "white";
        Label lblRoleBadge = new Label(role);
        lblRoleBadge.setStyle("-fx-background-color: " + badgeBg + "; -fx-text-fill: " + badgeFg +
                              "; -fx-font-size: 9px; -fx-font-weight: 900;" +
                              "-fx-padding: 2 8; -fx-background-radius: 10;");
        nameLine.getChildren().addAll(lblName, lblRoleBadge);

        // Preview tin nhắn cuối
        if (!lastMsg.isEmpty()) {
            Label lblPreview = new Label(lastMsg);
            lblPreview.setStyle("-fx-text-fill: " + (selected ? "rgba(255,255,255,0.8)" : "#555") +
                                "; -fx-font-size: 10px; -fx-font-style: italic;");
            lblPreview.setMaxWidth(Double.MAX_VALUE);
            info.getChildren().addAll(nameLine, lblPreview);
        } else {
            info.getChildren().add(nameLine);
        }

        row.getChildren().addAll(avatarPane, info);
        card.getChildren().add(row);

        // Click handler
        card.setOnMouseClicked(ev -> {
            currentChatUser = username;
            if (lblChatWithUser != null)
                lblChatWithUser.setText("Hội thoại với: " + username.toUpperCase());
            loadChatUserList();
            loadAdminMessages(username);
        });

        // Hover effect
        String normalBg = selected ? "#D00000" : "#0d1228";
        String hoverBg  = selected ? "#b00000" : "#151c35";
        card.setOnMouseEntered(ev -> card.setStyle(
                "-fx-background-color: " + hoverBg + "; -fx-border-color: #1a1a2e;" +
                "-fx-border-width: 0 0 2px 0; -fx-cursor: hand;"));
        card.setOnMouseExited(ev -> card.setStyle(
                "-fx-background-color: " + normalBg + "; -fx-border-color: #1a1a2e;" +
                "-fx-border-width: 0 0 2px 0; -fx-cursor: hand;"));

        return card;
    }

    private void loadAdminMessages(String username) {
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_MESSAGES;" + username);
                String response = in.readLine();
                Platform.runLater(() -> {
                    if (vboxAdminChatMessages == null) return;
                    vboxAdminChatMessages.getChildren().clear();
                    if (response == null || !response.startsWith("SUCCESS;")) return;
                    String data = response.substring(8);
                    if (data.isEmpty()) {
                        Label lbl = new Label("Chưa có tin nhắn.");
                        lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-font-style: italic;");
                        vboxAdminChatMessages.getChildren().add(lbl);
                        return;
                    }
                    for (String entry : data.split(";")) {
                        if (entry.trim().isEmpty()) continue;
                        String[] p = entry.split("\\|", 3);
                        if (p.length < 3) continue;
                        boolean isAdmin = p[0].equals("ADMIN");
                        vboxAdminChatMessages.getChildren().add(buildAdminChatBubble(
                                isAdmin ? "Admin" : p[0], p[1], p[2], isAdmin));
                    }
                    if (chatScrollPane != null)
                        Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
                });
            } catch (Exception e) {}
        }).start();
    }

    private VBox buildAdminChatBubble(String sender, String message, String time, boolean isAdmin) {
        VBox bubble = new VBox(2);
        bubble.setMaxWidth(500);
        bubble.setStyle("-fx-padding: 8 14; -fx-background-radius: 8;" +
                        (isAdmin ? "-fx-background-color: #1a3a1a;" : "-fx-background-color: #1a1a2e;"));
        Label lblSender = new Label(sender);
        lblSender.setStyle("-fx-text-fill: " + (isAdmin ? "#4ade80" : "#60a5fa") +
                           "; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        lblMsg.setWrapText(true); lblMsg.setMaxWidth(460);
        Label lblTime = new Label(time);
        lblTime.setStyle("-fx-text-fill: #555; -fx-font-size: 9px;");
        bubble.getChildren().addAll(lblSender, lblMsg, lblTime);
        HBox wrapper = new HBox(bubble);
        wrapper.setAlignment(isAdmin ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return new VBox(wrapper);
    }

    @FXML void handleSendAdminMessage(ActionEvent event) {
        if (currentChatUser == null || txtAdminChatInput == null) return;
        String msg = txtAdminChatInput.getText().trim();
        if (msg.isEmpty()) return;
        txtAdminChatInput.clear();
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("SEND_ADMIN_REPLY;" + currentChatUser + ";" + msg);
                in.readLine();
                Platform.runLater(() -> loadAdminMessages(currentChatUser));
            } catch (Exception e) {}
        }).start();
    }

    private void setAdminChatInput(String text) {
        if (txtAdminChatInput != null) txtAdminChatInput.setText(text);
    }

    @FXML void handleAdminQuick1(ActionEvent e) { setAdminChatInput("Xin chào! Tôi có thể giúp gì cho bạn?"); }
    @FXML void handleAdminQuick2(ActionEvent e) { setAdminChatInput("Chúng tôi đã nhận được yêu cầu của bạn."); }
    @FXML void handleAdminQuick3(ActionEvent e) { setAdminChatInput("Vấn đề của bạn đã được xử lý xong."); }
    @FXML void handleAdminQuick4(ActionEvent e) { setAdminChatInput("Vui lòng liên hệ lại sau ít phút."); }
    @FXML void handleAdminQuick5(ActionEvent e) { setAdminChatInput("Yêu cầu của bạn đã được duyệt thành công."); }

    // ==========================================
    // LOGOUT
    // ==========================================
    @FXML void handleLogout(ActionEvent event) {
        try {
            if (autoRefreshTimer != null) autoRefreshTimer.stop();
            if (chatAdminTimer != null) chatAdminTimer.stop();
            UserSession.currentUser = "";
            UserSession.role = "";
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setMaximized(false);
            stage.setScene(new Scene(root));
            stage.setTitle("BIDDINGXXX - Đăng nhập hệ thống");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==========================================
    // UTILITIES
    // ==========================================
    private String formatPrice(String priceStr) {
        try {
            long price = Long.parseLong(priceStr.trim());
            return String.format("%,d đ", price).replace(",", ".");
        } catch (Exception e) {
            return priceStr + " đ";
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(content);
            alert.showAndWait();
        });
    }
}
