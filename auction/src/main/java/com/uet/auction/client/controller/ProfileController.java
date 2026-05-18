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
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.net.URL;
import java.io.IOException;
import java.util.ResourceBundle;

public class ProfileController implements Initializable {

    @FXML private StackPane rootStackPane;
    @FXML private ImageView imgAvatar;
    @FXML private Label     lblDisplayName;
    @FXML private Label     lblUsername2;
    @FXML private Label     lblRoleBadge;

    /** Callback khi đóng profile (chạy trong chế độ overlay).
     *  Nếu null → navigate sang scene mới (chế độ cũ). */
    private Runnable onCloseCallback;
    public void setOnClose(Runnable callback) { this.onCloseCallback = callback; }
    @FXML private Label     lblStat1Value, lblStat1Label;
    @FXML private Label     lblStat2Value, lblStat2Label;
    @FXML private Label     lblStat3Value, lblStat3Label;
    @FXML private Label     lblBalanceValue;
    @FXML private TextField txtFullName;
    @FXML private TextField txtEmail;
    @FXML private TextField txtPhone;
    @FXML private TextField txtCity;
    @FXML private TextField txtUsername;
    @FXML private Button    btnEditToggle;
    @FXML private Button    btnSave;
    @FXML private Button    btnCancel;
    @FXML private VBox      vboxActivity;
    @FXML private Label     lblActivityTitle;
    @FXML private Label     lblActivitySub;

    private boolean editMode = false;
    private String  previousDashboard; // "BIDDER" hoặc "SELLER"

    // ════════════════════════════════════════════
    // CHẾ ĐỘ ADMIN XEM TRANG CÁ NHÂN NGƯỜI KHÁC
    // ════════════════════════════════════════════
    /**
     * Admin mở trang cá nhân của user khác (read-only, đầy đủ thông tin).
     * Gọi SAU khi FXMLLoader.load() đã xong, sẽ ghi đè dữ liệu từ initialize().
     */
    public void openAs(String targetUsername, Runnable onClose) {
        this.onCloseCallback = onClose;

        // Ẩn toàn bộ chức năng chỉnh sửa
        if (btnEditToggle != null) { btnEditToggle.setVisible(false); btnEditToggle.setManaged(false); }
        if (btnSave    != null)   { btnSave.setVisible(false);    btnSave.setManaged(false); }
        if (btnCancel  != null)   { btnCancel.setVisible(false);  btnCancel.setManaged(false); }
        editMode = false;
        setEditMode(false);

        // Các trường đổi về non-editable
        txtFullName.setEditable(false);
        txtPhone.setEditable(false);
        txtCity.setEditable(false);

        // Cập nhật header
        txtUsername.setText(targetUsername);
        txtEmail.setText(targetUsername);
        lblUsername2.setText("@" + targetUsername);

        // Tải lại toàn bộ dữ liệu của target user
        loadAvatar(targetUsername);
        loadBalance(targetUsername);

        // Cần role của target để load stats & activity đúng
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_PROFILE;" + targetUsername);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    String[] parts = response.substring(8).split("\\|", -1);
                    // fullName|phone|city|role|id
                    String fn   = parts.length > 0 ? parts[0] : "";
                    String ph   = parts.length > 1 ? parts[1] : "";
                    String ct   = parts.length > 2 ? parts[2] : "";
                    String role = parts.length > 3 ? parts[3] : "BIDDER";
                    Platform.runLater(() -> {
                        txtFullName.setText(fn);
                        txtPhone.setText(ph);
                        txtCity.setText(ct);
                        lblDisplayName.setText(fn.isEmpty() ? targetUsername : fn);
                        // Role badge
                        String badgeColor = role.equals("SELLER") ? "#fb923c"
                                          : role.equals("ADMIN")  ? "#c084fc" : "#D00000";
                        lblRoleBadge.setText(role);
                        lblRoleBadge.setStyle("-fx-background-color: " + badgeColor +
                                "; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px;" +
                                " -fx-padding: 3 10; -fx-background-radius: 20;");
                    });
                    loadStats(targetUsername, role);
                    loadActivity(targetUsername, role);
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        String username = UserSession.currentUser;
        String role     = UserSession.role;
        previousDashboard = role;

        txtUsername.setText(username);
        txtEmail.setText(username);
        lblUsername2.setText("@" + username);

        String roleTxt = role.equals("SELLER") ? "SELLER" : role.equals("ADMIN") ? "ADMIN" : "BIDDER";
        lblRoleBadge.setText(roleTxt);
        String badgeColor = role.equals("SELLER") ? "#fb923c" : role.equals("ADMIN") ? "#c084fc" : "#D00000";
        lblRoleBadge.setStyle("-fx-background-color: " + badgeColor +
                "; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px;" +
                " -fx-padding: 3 10; -fx-background-radius: 20;");

        loadAvatar(username);
        loadProfile(username);
        loadStats(username, role);
        loadBalance(username);
        loadActivity(username, role);
    }

    // ════════════════════════════════════════════
    // LOAD PROFILE TEXT
    // ════════════════════════════════════════════
    private void loadProfile(String username) {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_PROFILE;" + username);
                String response = in.readLine();
                Platform.runLater(() -> {
                    if (response != null && response.startsWith("SUCCESS;")) {
                        String[] parts = response.substring(8).split("\\|", -1);
                        // fullName|phone|city|role|id
                        if (parts.length >= 3) {
                            txtFullName.setText(parts[0]);
                            txtPhone.setText(parts[1]);
                            txtCity.setText(parts[2]);
                            String dn = parts[0].isEmpty() ? username : parts[0];
                            lblDisplayName.setText(dn);
                        }
                    }
                });
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    // ════════════════════════════════════════════
    // LOAD STATS
    // ════════════════════════════════════════════
    private void loadStats(String username, String role) {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_USER_STATS;" + username);
                String response = in.readLine();
                Platform.runLater(() -> {
                    if (response != null && response.startsWith("SUCCESS;")) {
                        String[] p = response.substring(8).split("\\|", -1);
                        // BIDDER|total|won|spent  OR  SELLER|total|done|rev
                        if (p.length >= 4) {
                            boolean isSeller = p[0].equals("SELLER");
                            lblStat1Value.setText(p[1]);
                            lblStat2Value.setText(p[2]);

                            long moneyVal = 0;
                            try { moneyVal = Long.parseLong(p[3]); } catch (Exception ignored) {}
                            lblStat3Value.setText(String.format("%,d đ", moneyVal).replace(",", "."));

                            if (isSeller) {
                                lblStat1Label.setText("Sản phẩm đăng");
                                lblStat2Label.setText("Phiên thành công");
                                lblStat3Label.setText("Tổng doanh thu");
                            } else {
                                lblStat1Label.setText("Phiên tham gia");
                                lblStat2Label.setText("Phiên thắng");
                                lblStat3Label.setText("Tổng đã chi");
                            }
                        }
                    }
                });
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    // ════════════════════════════════════════════
    // LOAD BALANCE
    // ════════════════════════════════════════════
    private void loadBalance(String username) {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_BALANCE;" + username);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    String bal = com.uet.auction.client.ServerConfig.payload(response);
                    Platform.runLater(() -> {
                        try {
                            long v = Long.parseLong(bal.trim());
                            lblBalanceValue.setText(String.format("%,d đ", v).replace(",", "."));
                        } catch (Exception ignored) { lblBalanceValue.setText(bal); }
                    });
                }
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    // ════════════════════════════════════════════
    // LOAD AVATAR
    // ════════════════════════════════════════════
    private void loadAvatar(String username) {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_AVATAR;" + username);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    String b64 = response.substring(8);
                    byte[] bytes = java.util.Base64.getDecoder().decode(b64);
                    Platform.runLater(() -> {
                        try {
                            Image img = new Image(new ByteArrayInputStream(bytes));
                            imgAvatar.setImage(img);
                        } catch (Exception ignored) {}
                    });
                } else {
                    Platform.runLater(this::setDefaultAvatar);
                }
            } catch (Exception e) {
                Platform.runLater(this::setDefaultAvatar);
            }
        }).start();
    }

    private void setDefaultAvatar() {
        // Hiển thị chữ cái đầu của username làm placeholder
        String initial = UserSession.currentUser.isEmpty() ? "?" :
                         String.valueOf(UserSession.currentUser.charAt(0)).toUpperCase();
        javafx.scene.canvas.Canvas canvas = new javafx.scene.canvas.Canvas(110, 110);
        var gc = canvas.getGraphicsContext2D();
        gc.setFill(javafx.scene.paint.Color.web("#232941"));
        gc.fillOval(0, 0, 110, 110);
        gc.setFill(javafx.scene.paint.Color.WHITE);
        gc.setFont(javafx.scene.text.Font.font("Arial", javafx.scene.text.FontWeight.BOLD, 48));
        gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
        gc.setTextBaseline(javafx.geometry.VPos.CENTER);
        gc.fillText(initial, 55, 55);
        WritableImage wimg = new WritableImage(110, 110);
        canvas.snapshot(null, wimg);
        imgAvatar.setImage(wimg);
    }

    // ════════════════════════════════════════════
    // LOAD ACTIVITY (recent bids or products)
    // ════════════════════════════════════════════
    private void loadActivity(String username, String role) {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                String cmd = role.equals("SELLER") ? "GET_MY_PRODUCTS;" + username
                                                   : "GET_PARTICIPATED_AUCTIONS;" + username;
                out.println(cmd);
                String response = in.readLine();

                Platform.runLater(() -> {
                    vboxActivity.getChildren().clear();
                    if (response == null || !response.startsWith("SUCCESS;")) return;
                    String data = response.substring(8);
                    if (data.isEmpty()) {
                        Label lbl = new Label("Chưa có hoạt động nào.");
                        lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 12px; -fx-font-style: italic; -fx-padding: 10px;");
                        vboxActivity.getChildren().add(lbl);
                        return;
                    }

                    String[] items = data.split(";", -1);
                    int count = 0;
                    for (String item : items) {
                        if (item.trim().isEmpty() || count >= 10) break;
                        HBox row = role.equals("SELLER")
                                ? buildSellerActivityRow(item.split(",", -1), count)
                                : buildBidderActivityRow(item.split("#", -1), count);
                        if (row != null) { vboxActivity.getChildren().add(row); count++; }
                    }
                    if (lblActivitySub != null)
                        lblActivitySub.setText(count + " gần đây");
                });
            } catch (Exception e) { /* ignore */ }
        }).start();
    }

    private HBox buildSellerActivityRow(String[] info, int idx) {
        if (info.length < 7) return null;
        // id,name,endTimeMs,startPrice,currentPrice,bidder,status
        String bg = idx % 2 == 0 ? "#0a1130" : "#070c24";
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bg + "; -fx-border-color: #1a1a2e;" +
                     "-fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");

        Label lblId = new Label("#" + info[0]);
        lblId.setPrefWidth(45);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold; -fx-font-size: 11px;");

        Label lblName = new Label(info[1]);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12px;");

        String status = info[6];
        String statusTxt = status.equals("COMPLETED") ? "✅ XONG" :
                           status.equals("PENDING")   ? "🟡 CHỜ"  :
                           status.equals("ACTIVE")    ? "🟢 ĐANG" : "🟠 " + status;
        Label lblStatus = new Label(statusTxt);
        lblStatus.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 10px; -fx-font-weight: bold;");

        try {
            long price = Long.parseLong(info[4]);
            Label lblPrice = new Label(String.format("%,d đ", price).replace(",", "."));
            lblPrice.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900; -fx-font-size: 11px;");
            row.getChildren().addAll(lblId, lblName, lblPrice, lblStatus);
        } catch (Exception e) {
            row.getChildren().addAll(lblId, lblName, lblStatus);
        }
        return row;
    }

    private HBox buildBidderActivityRow(String[] info, int idx) {
        if (info.length < 8) return null;
        // id#name#image#category#details#start_price#end_time#my_bid#highest_bidder#status
        String bg = idx % 2 == 0 ? "#0a1130" : "#070c24";
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bg + "; -fx-border-color: #1a1a2e;" +
                     "-fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");

        Label lblId = new Label("#" + info[0]);
        lblId.setPrefWidth(45);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold; -fx-font-size: 11px;");

        Label lblName = new Label(info[1]);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12px;");

        String status = info.length > 9 ? info[9] : "";
        String winner = info.length > 8 ? info[8] : "";
        boolean won   = status.equals("COMPLETED") && winner.equals(UserSession.currentUser);
        Label lblResult = new Label(won ? "🏆 THẮNG" :
                                    status.equals("COMPLETED") ? "❌ THUA" : "⏳ ĐANG");
        lblResult.setStyle("-fx-text-fill: " + (won ? "#ffd700" : status.equals("COMPLETED") ? "#8c8c8c" : "#4ade80") +
                           "; -fx-font-size: 10px; -fx-font-weight: 900;");

        try {
            long myBid = Long.parseLong(info[7]);
            Label lblBid = new Label(String.format("%,d đ", myBid).replace(",", "."));
            lblBid.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");
            row.getChildren().addAll(lblId, lblName, lblBid, lblResult);
        } catch (Exception e) {
            row.getChildren().addAll(lblId, lblName, lblResult);
        }
        return row;
    }

    // ════════════════════════════════════════════
    // EDIT MODE TOGGLE
    // ════════════════════════════════════════════
    @FXML
    void handleEditToggle(ActionEvent event) {
        editMode = !editMode;
        setEditMode(editMode);
    }

    private void setEditMode(boolean on) {
        txtFullName.setEditable(on);
        txtPhone.setEditable(on);
        txtCity.setEditable(on);
        txtFullName.setStyle(on
                ? "-fx-background-color: #151a32; -fx-text-fill: white; -fx-border-color: #D00000; -fx-border-width: 2px; -fx-padding: 9px;"
                : "-fx-opacity: 0.7;");
        txtPhone.setStyle(on
                ? "-fx-background-color: #151a32; -fx-text-fill: white; -fx-border-color: #D00000; -fx-border-width: 2px; -fx-padding: 9px;"
                : "-fx-opacity: 0.7;");
        txtCity.setStyle(on
                ? "-fx-background-color: #151a32; -fx-text-fill: white; -fx-border-color: #D00000; -fx-border-width: 2px; -fx-padding: 9px;"
                : "-fx-opacity: 0.7;");
        btnSave.setVisible(on); btnSave.setManaged(on);
        btnCancel.setVisible(on); btnCancel.setManaged(on);
        btnEditToggle.setText(on ? "✏  ĐANG CHỈNH SỬA" : "✏  CHỈNH SỬA");
        btnEditToggle.setStyle(on
                ? "-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 11px; -fx-border-color: black; -fx-border-width: 2px; -fx-padding: 7 18; -fx-cursor: hand;"
                : "-fx-background-color: white; -fx-text-fill: #03071E; -fx-font-weight: 900; -fx-font-size: 11px; -fx-border-color: black; -fx-border-width: 2px; -fx-padding: 7 18; -fx-cursor: hand;");
    }

    @FXML
    void handleCancelEdit(ActionEvent event) {
        editMode = false;
        setEditMode(false);
        // Reload dữ liệu gốc
        loadProfile(UserSession.currentUser);
    }

    // ════════════════════════════════════════════
    // SAVE PROFILE
    // ════════════════════════════════════════════
    @FXML
    void handleSaveProfile(ActionEvent event) {
        String fullName = txtFullName.getText().trim();
        String phone    = txtPhone.getText().trim();
        String city     = txtCity.getText().trim();
        String username = UserSession.currentUser;

        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("UPDATE_PROFILE;" + username + ";" + fullName + ";" + phone + ";" + city);
                String response = in.readLine();
                boolean ok = response != null && response.startsWith("SUCCESS");
                Platform.runLater(() -> {
                    if (ok) {
                        lblDisplayName.setText(fullName.isEmpty() ? username : fullName);
                        editMode = false;
                        setEditMode(false);
                        showToast(true, "✔ Đã lưu thông tin cá nhân!");
                    } else {
                        showToast(false, "✕ Lỗi khi lưu thông tin.");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showToast(false, "✕ Không thể kết nối máy chủ."));
            }
        }).start();
    }

    // ════════════════════════════════════════════
    // CHANGE AVATAR
    // ════════════════════════════════════════════
    @FXML
    void handleChangeAvatar() { openAvatarPicker(); }

    private void openAvatarPicker() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn ảnh đại diện");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Hình ảnh", "*.png", "*.jpg", "*.jpeg"));
        java.io.File file = fc.showOpenDialog(rootStackPane.getScene().getWindow());
        if (file == null) return;

        // backgroundLoading=false → load ĐỒNG BỘ, đảm bảo width/height sẵn sàng ngay
        Image preview = new Image(file.toURI().toString(), false);
        if (preview.isError()) {
            showToast(false, "✕ Không thể đọc file ảnh!");
            return;
        }
        if (preview.getWidth() <= 0 || preview.getHeight() <= 0) {
            showToast(false, "✕ File ảnh không hợp lệ hoặc bị hỏng!");
            return;
        }
        showCropPopup(file, preview);
    }

    // ════════════════════════════════════════════════════════════
    // CROP POPUP — kéo để di chuyển, cuộn/nút để thu phóng
    // ════════════════════════════════════════════════════════════
    private void showCropPopup(java.io.File originalFile, Image original) {
        final int  CANVAS  = 420;          // kích thước canvas vuông
        final int  RADIUS  = 165;          // bán kính khung tròn
        final double CX    = CANVAS / 2.0; // tâm X
        final double CY    = CANVAS / 2.0; // tâm Y
        final double IW    = original.getWidth();
        final double IH    = original.getHeight();

        // Tỉ lệ ban đầu: ảnh vừa đủ phủ khung tròn
        double initScale = Math.max(RADIUS * 2.0 / IW, RADIUS * 2.0 / IH);
        double[] st = {
            initScale,
            CX - IW * initScale / 2.0,   // imgX
            CY - IH * initScale / 2.0    // imgY
        };

        // ── Canvas ──────────────────────────────────────────────
        javafx.scene.canvas.Canvas canvas =
                new javafx.scene.canvas.Canvas(CANVAS, CANVAS);
        canvas.setStyle("-fx-cursor: move;");

        Runnable redraw = () -> {
            var gc = canvas.getGraphicsContext2D();
            double s = st[0], ix = st[1], iy = st[2];

            // Nền tối
            gc.setFill(javafx.scene.paint.Color.web("#0d0d0d"));
            gc.fillRect(0, 0, CANVAS, CANVAS);

            // Vẽ ảnh theo offset/scale hiện tại
            gc.drawImage(original, ix, iy, IW * s, IH * s);

            // Lớp mờ che phần ngoài khung tròn (EVEN_ODD cut-out)
            gc.setFill(javafx.scene.paint.Color.color(0, 0, 0, 0.65));
            gc.setFillRule(javafx.scene.shape.FillRule.EVEN_ODD);
            // gc.arc(x, y, w, h, ...) — x,y là góc trên-trái bounding box, không phải tâm
            gc.beginPath();
            gc.rect(0, 0, CANVAS, CANVAS);
            gc.arc(CX - RADIUS, CY - RADIUS, RADIUS * 2, RADIUS * 2, 0, 360);
            gc.closePath();
            gc.fill();

            // Đường viền khung tròn (trắng)
            gc.setStroke(javafx.scene.paint.Color.WHITE);
            gc.setLineWidth(2.5);
            gc.setLineDashes();
            gc.strokeOval(CX - RADIUS, CY - RADIUS, RADIUS * 2, RADIUS * 2);

            // Lưới 3×3 bên trong khung (mờ nhẹ)
            gc.setStroke(javafx.scene.paint.Color.color(1, 1, 1, 0.22));
            gc.setLineWidth(1);
            double step = RADIUS * 2 / 3.0;
            for (int i = 1; i <= 2; i++) {
                double lx = CX - RADIUS + step * i;
                double ly = CY - RADIUS + step * i;
                gc.strokeLine(lx, CY - RADIUS, lx, CY + RADIUS);
                gc.strokeLine(CX - RADIUS, ly, CX + RADIUS, ly);
            }
        };
        redraw.run();

        // ── Mouse drag ─────────────────────────────────────────
        double[] drag = new double[4]; // [pressX, pressY, imgX0, imgY0]
        canvas.setOnMousePressed(e -> {
            drag[0] = e.getX(); drag[1] = e.getY();
            drag[2] = st[1];    drag[3] = st[2];
        });
        canvas.setOnMouseDragged(e -> {
            st[1] = drag[2] + (e.getX() - drag[0]);
            st[2] = drag[3] + (e.getY() - drag[1]);
            redraw.run();
        });

        // ── Scroll zoom (tâm = giữa khung) ────────────────────
        canvas.setOnScroll(e -> {
            double factor = e.getDeltaY() > 0 ? 1.08 : 0.93;
            double ns = Math.max(0.25, Math.min(st[0] * factor, 12));
            st[1] = CX - (CX - st[1]) * (ns / st[0]);
            st[2] = CY - (CY - st[2]) * (ns / st[0]);
            st[0] = ns;
            redraw.run();
        });

        // ── Popup VBox ─────────────────────────────────────────
        VBox popup = new VBox(0);
        popup.setMaxSize(480, javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black;" +
                       "-fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,10,10);");

        // Header
        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: #D00000;" +
                        "-fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 15px;");
        Label lblTitle = new Label("✂  CẮT ẢNH ĐẠI DIỆN");
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: 900;");
        Label lblHint = new Label("Kéo ảnh để căn chỉnh  •  Cuộn chuột để thu phóng");
        lblHint.setStyle("-fx-text-fill: rgba(255,255,255,0.65); -fx-font-size: 10px;");
        header.getChildren().addAll(lblTitle, lblHint);

        // Canvas wrapper
        HBox canvasWrap = new HBox(canvas);
        canvasWrap.setAlignment(Pos.CENTER);
        canvasWrap.setStyle("-fx-background-color: #0d0d0d;");

        // Zoom controls
        HBox zoomBar = new HBox(10);
        zoomBar.setAlignment(Pos.CENTER);
        zoomBar.setStyle("-fx-background-color: #0d1228;" +
                         "-fx-border-color: black; -fx-border-width: 1px 0; -fx-padding: 10px;");

        Label lblZoomTitle = new Label("THU PHÓNG:");
        lblZoomTitle.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 11px; -fx-font-weight: 900;");

        String btnStyle = "-fx-background-color: #232941; -fx-text-fill: white;" +
                          "-fx-font-size: 15px; -fx-font-weight: 900;" +
                          "-fx-border-color: #444; -fx-border-width: 2px;" +
                          "-fx-padding: 3 14; -fx-cursor: hand; -fx-min-width: 38px;";
        Button btnZoomOut = new Button("−"); btnZoomOut.setStyle(btnStyle);
        Button btnZoomIn  = new Button("+"); btnZoomIn.setStyle(btnStyle);
        Button btnReset   = new Button("⟳  RESET");
        btnReset.setStyle("-fx-background-color: #1a1a2e; -fx-text-fill: #b8b6d0;" +
                          "-fx-font-size: 11px; -fx-border-color: #555; -fx-border-width: 1px;" +
                          "-fx-padding: 5 14; -fx-cursor: hand;");

        zoomBar.getChildren().addAll(lblZoomTitle, btnZoomOut, btnZoomIn, btnReset);

        // Zoom handlers
        Runnable zoomIn  = () -> { double ns = Math.min(st[0] * 1.15, 12);
            st[1] = CX - (CX - st[1]) * (ns / st[0]);
            st[2] = CY - (CY - st[2]) * (ns / st[0]); st[0] = ns; redraw.run(); };
        Runnable zoomOut = () -> { double ns = Math.max(st[0] * 0.87, 0.25);
            st[1] = CX - (CX - st[1]) * (ns / st[0]);
            st[2] = CY - (CY - st[2]) * (ns / st[0]); st[0] = ns; redraw.run(); };
        Runnable reset   = () -> { st[0] = initScale;
            st[1] = CX - IW * initScale / 2.0;
            st[2] = CY - IH * initScale / 2.0; redraw.run(); };

        btnZoomIn.setOnAction(ev  -> zoomIn.run());
        btnZoomOut.setOnAction(ev -> zoomOut.run());
        btnReset.setOnAction(ev   -> reset.run());

        // Footer
        HBox footer = new HBox(14);
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-background-color: #070c24;" +
                        "-fx-border-color: black; -fx-border-width: 3px 0 0 0; -fx-padding: 14px;");
        Button btnConfirm = new Button("✔  XÁC NHẬN CẮT ẢNH");
        btnConfirm.setStyle("-fx-background-color: #4ade80; -fx-text-fill: #0d1f0d;" +
                            "-fx-font-weight: 900; -fx-font-size: 13px;" +
                            "-fx-border-color: black; -fx-border-width: 3px;" +
                            "-fx-padding: 10 24; -fx-cursor: hand;");
        Button btnCancel = new Button("✕  HỦY");
        btnCancel.setStyle("-fx-background-color: #232941; -fx-text-fill: white;" +
                           "-fx-font-weight: 900; -fx-font-size: 13px;" +
                           "-fx-border-color: #555; -fx-border-width: 2px;" +
                           "-fx-padding: 10 24; -fx-cursor: hand;");
        footer.getChildren().addAll(btnConfirm, btnCancel);

        popup.getChildren().addAll(header, canvasWrap, zoomBar, footer);

        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.85);");
        rootStackPane.getChildren().add(dimmer);

        btnCancel.setOnAction(ev -> rootStackPane.getChildren().remove(dimmer));
        dimmer.setOnMouseClicked(ev -> {
            if (ev.getTarget() == dimmer) rootStackPane.getChildren().remove(dimmer);
        });

        btnConfirm.setOnAction(ev -> {
            rootStackPane.getChildren().remove(dimmer);
            // Tính vùng crop trong tọa độ ảnh gốc
            double s = st[0], ix = st[1], iy = st[2];
            double cropX  = (CX - RADIUS - ix) / s;
            double cropY  = (CY - RADIUS - iy) / s;
            double cropSz = (RADIUS * 2.0)      / s;
            cropX  = Math.max(0, cropX);
            cropY  = Math.max(0, cropY);
            if (cropX + cropSz > IW) cropSz = IW - cropX;
            if (cropY + cropSz > IH) cropSz = IH - cropY;
            performCropAndUpload(originalFile, cropX, cropY, cropSz);
        });
    }

    // ════════════════════════════════════════════════════════════
    // CROP & UPLOAD — dùng AWT ImageIO (không cần JavaFX-Swing)
    // ════════════════════════════════════════════════════════════
    private void performCropAndUpload(java.io.File file,
                                      double cropX, double cropY, double cropSize) {
        new Thread(() -> {
            try {
                // 1. Đọc ảnh gốc bằng AWT
                java.awt.image.BufferedImage src =
                        javax.imageio.ImageIO.read(file);
                if (src == null) throw new IOException("Không đọc được file ảnh");

                // 2. Crop thành hình vuông
                int cx  = (int) Math.max(0, cropX);
                int cy  = (int) Math.max(0, cropY);
                int csz = (int) Math.min(cropSize,
                          Math.min(src.getWidth() - cx, src.getHeight() - cy));
                if (csz <= 0) csz = Math.min(src.getWidth(), src.getHeight());

                java.awt.image.BufferedImage cropped = src.getSubimage(cx, cy, csz, csz);

                // 3. Scale xuống 200×200 (chất lượng cao)
                java.awt.image.BufferedImage scaled =
                        new java.awt.image.BufferedImage(200, 200,
                                java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g2 = scaled.createGraphics();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                                    java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING,
                                    java.awt.RenderingHints.VALUE_RENDER_QUALITY);
                g2.drawImage(cropped, 0, 0, 200, 200, null);
                g2.dispose();

                // 4. Encode thành JPEG bytes
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                javax.imageio.ImageIO.write(scaled, "jpg", baos);
                byte[] bytes = baos.toByteArray();

                // 5. Preview ảnh đã crop
                Image preview = new Image(new java.io.ByteArrayInputStream(bytes));
                Platform.runLater(() -> imgAvatar.setImage(preview));

                // 6. Upload base64 lên server
                String b64 = java.util.Base64.getEncoder().encodeToString(bytes);
                try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                    out.println("UPLOAD_AVATAR;" + UserSession.currentUser + ";" + b64);
                    String response = in.readLine();
                    boolean ok = response != null && response.startsWith("SUCCESS");
                    Platform.runLater(() -> showToast(ok,
                            ok ? "✔ Đã cập nhật ảnh đại diện!" : "✕ Lỗi tải ảnh lên."));
                }
            } catch (Exception e) {
                Platform.runLater(() -> showToast(false, "✕ Lỗi xử lý ảnh: " + e.getMessage()));
            }
        }).start();
    }

    // ════════════════════════════════════════════
    // BACK BUTTON
    // ════════════════════════════════════════════
    @FXML
    void handleBack(ActionEvent event) {
        // Chế độ overlay — chỉ xóa node khỏi StackPane cha, không chuyển scene
        if (onCloseCallback != null) {
            onCloseCallback.run();
            return;
        }
        try {
            String fxml = previousDashboard.equals("SELLER")
                    ? "/com/uet/auction/client/view/SellerDashboard.fxml"
                    : "/com/uet/auction/client/view/Dashboard.fxml";
            String title = previousDashboard.equals("SELLER")
                    ? "BIDDINGXXX - Quản lý gian hàng (Seller)"
                    : "BIDDINGXXX - Sàn đấu giá (Bidder)";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            boolean maximized = stage.isMaximized();
            double w = stage.getWidth(), h = stage.getHeight();
            stage.setScene(new Scene(root, w, h));
            stage.setTitle(title);
            if (maximized) {
                Platform.runLater(() -> {
                    stage.setMaximized(false);
                    stage.setMaximized(true);
                });
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ════════════════════════════════════════════
    // TOAST
    // ════════════════════════════════════════════
    // NOTIFICATION POPUP — thành công / thất bại
    // ════════════════════════════════════════════
    private void showToast(boolean success, String message) {
        String accentColor = success ? "#4ade80" : "#D00000";
        String headerBg    = success ? "#0d1f0d" : "#2d0505";
        String textColor   = success ? "#0d1f0d" : "white";
        String iconText    = success ? "✔" : "✕";
        String titleText   = success ? "THÀNH CÔNG" : "THẤT BẠI";

        // Root popup
        VBox popup = new VBox(0);
        popup.setMaxSize(360, javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black;" +
                       "-fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        // Header
        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: " + headerBg +
                        "; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 20px;");
        Label lblIcon = new Label(iconText);
        lblIcon.setStyle("-fx-font-size: 36px; -fx-text-fill: " + accentColor + ";");
        Label lblTag = new Label(titleText);
        lblTag.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " + textColor +
                        "; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 3 12;");
        header.getChildren().addAll(lblIcon, lblTag);

        // Body
        VBox body = new VBox(0);
        body.setAlignment(Pos.CENTER);
        body.setStyle("-fx-padding: 18px 22px;");
        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;");
        lblMsg.setWrapText(true);
        lblMsg.setAlignment(Pos.CENTER);
        lblMsg.setMaxWidth(Double.MAX_VALUE);
        body.getChildren().add(lblMsg);

        // Footer
        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black;" +
                        "-fx-border-width: 3px 0 0 0; -fx-padding: 12px;");
        Button btnClose = new Button("✔  ĐÃ HIỂU");
        btnClose.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: " + textColor +
                          "; -fx-font-weight: 900; -fx-font-size: 12px;" +
                          "-fx-border-color: black; -fx-border-width: 3px;" +
                          "-fx-padding: 8 32; -fx-cursor: hand;");
        footer.getChildren().add(btnClose);

        // Bottom bar
        javafx.scene.layout.Region bar = new javafx.scene.layout.Region();
        bar.setPrefHeight(6);
        bar.setStyle("-fx-background-color: linear-gradient(to right, black, " + accentColor + ", black);");

        popup.getChildren().addAll(header, body, footer, bar);

        // Dimmer overlay
        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.6);");
        rootStackPane.getChildren().add(dimmer);

        // Đóng khi bấm nút hoặc tự đóng sau 3 giây
        btnClose.setOnAction(e -> rootStackPane.getChildren().remove(dimmer));
        javafx.animation.Timeline autoClose = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(3),
                        e -> rootStackPane.getChildren().remove(dimmer)));
        autoClose.play();
    }
}
