package com.uet.auction.client.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;

import java.io.*;
import java.net.URL;
import java.util.ResourceBundle;

public class PublicProfileController implements Initializable {

    @FXML private StackPane rootPane;
    @FXML private javafx.scene.control.Button btnReport;
    @FXML private ImageView imgAvatar;
    @FXML private Label     lblInitial;
    @FXML private Label     lblDisplayName;
    @FXML private Label     lblUsername;
    @FXML private Label     lblRoleBadge;
    @FXML private Label     lblCity;
    @FXML private Label     lblStat1Val, lblStat1Lbl;
    @FXML private Label     lblStat2Val, lblStat2Lbl;
    @FXML private Label     lblStat3Val, lblStat3Lbl;
    @FXML private VBox      vboxPublicInfo;
    @FXML private VBox      vboxActivity;
    @FXML private Label     lblActivityTitle;
    @FXML private Label     lblActivityIcon;
    @FXML private Label     lblActivityCount;

    private String targetUsername;
    private String viewerRole;
    private Runnable onCloseCallback;

    public void setTarget(String targetUsername, String viewerRole, Runnable onClose) {
        this.targetUsername   = targetUsername;
        this.viewerRole       = viewerRole;
        this.onCloseCallback  = onClose;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Data loads after setTarget() via loadPublicProfile()
    }

    public void loadPublicProfile() {
        if (targetUsername == null) return;
        lblUsername.setText("@" + targetUsername);
        lblInitial.setText(targetUsername.isEmpty() ? "?" :
                String.valueOf(targetUsername.charAt(0)).toUpperCase());
        loadAvatar();
        loadProfileData();
    }

    // ════════════════════════════════════════════
    // LOAD AVATAR
    // ════════════════════════════════════════════
    private void loadAvatar() {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_AVATAR;" + targetUsername);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    byte[] bytes = java.util.Base64.getDecoder()
                            .decode(com.uet.auction.client.ServerConfig.payload(response));
                    Image img = new Image(new ByteArrayInputStream(bytes));
                    Platform.runLater(() -> { imgAvatar.setImage(img); lblInitial.setVisible(false); });
                }
            } catch (Exception ignored) {}
        }).start();
    }

    // ════════════════════════════════════════════
    // LOAD PROFILE + ACTIVITY
    // ════════════════════════════════════════════
    private void loadProfileData() {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("GET_PUBLIC_PROFILE;" + targetUsername + ";" + viewerRole);
                String response = in.readLine();
                if (response == null || !response.startsWith("SUCCESS;")) return;

                // Format: SUCCESS;fullName|city|role|s1|s2|s3|extra§activityData
                String payload = response.substring(8);
                String[] sections = payload.split("§", 2);
                String[] fields   = sections[0].split("\\|", -1);
                String actData    = sections.length > 1 ? sections[1] : "";

                if (fields.length < 3) return;
                String fullName = fields[0];
                String city     = fields[1];
                String role     = fields[2];
                String s1 = fields.length > 3 ? fields[3] : "0";
                String s2 = fields.length > 4 ? fields[4] : "0";
                String s3 = fields.length > 5 ? fields[5] : "0";
                String extra = fields.length > 6 ? fields[6] : "";

                final String fFullName = fullName.isEmpty() ? targetUsername : fullName;
                final String fCity = city;
                final String fRole = role;
                final String fS1=s1, fS2=s2, fS3=s3, fExtra=extra;
                final String fActivityData = actData;

                Platform.runLater(() -> {
                    // Header
                    lblDisplayName.setText(fFullName);
                    lblCity.setText(fCity.isEmpty() ? "" : "📍 " + fCity);

                    // Role badge
                    String badgeBg = fRole.equals("SELLER") ? "#fb923c" : fRole.equals("ADMIN") ? "#c084fc" : "#4C6EF5";
                    lblRoleBadge.setText(fRole);
                    lblRoleBadge.setStyle("-fx-background-color: " + badgeBg +
                            "; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px;" +
                            "-fx-padding: 3 10; -fx-background-radius: 20;");

                    // Stats
                    if (fRole.equals("SELLER")) {
                        lblStat1Val.setText(fS1); lblStat1Lbl.setText("Sản phẩm đăng");
                        lblStat2Val.setText(fS2); lblStat2Lbl.setText("Phiên thành công");
                        // Doanh thu chỉ hiện với Admin, còn lại hiện tỷ lệ thành công
                        if (viewerRole.equals("ADMIN")) {
                            long rev = 0;
                            try { rev = (long)(Long.parseLong(fS3) * 0.99); } catch (Exception ignored) {}
                            lblStat3Val.setText(String.format("%,d đ", rev).replace(",", "."));
                            lblStat3Lbl.setText("Doanh thu");
                        } else {
                            long total = 0, done = 0;
                            try { total = Long.parseLong(fS1); done = Long.parseLong(fS2); } catch (Exception ignored) {}
                            lblStat3Val.setText(total > 0 ? (done * 100 / total) + "%" : "—");
                            lblStat3Lbl.setText("Tỷ lệ thành công");
                        }
                        lblActivityTitle.setText("SẢN PHẨM ĐÃ BÁN");
                        lblActivityIcon.setText("🛒");
                    } else {
                        lblStat1Val.setText(fS1); lblStat1Lbl.setText("Phiên tham gia");
                        lblStat2Val.setText(fS2); lblStat2Lbl.setText("Phiên thắng");
                        lblStat3Val.setText(fS2.equals("0") || fS1.equals("0") ? "0%"
                                : (Long.parseLong(fS2)*100/Long.parseLong(fS1)) + "%");
                        lblStat3Lbl.setText("Tỷ lệ thắng");
                        lblActivityTitle.setText("LỊCH SỬ ĐẤU GIÁ");
                        lblActivityIcon.setText("🏆");
                    }

                    // Public info panel
                    buildPublicInfoPanel(fRole, fExtra);

                    // Activity
                    buildActivityPanel(fRole, fActivityData);
                });
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    // ════════════════════════════════════════════
    // BUILD LEFT PANEL
    // ════════════════════════════════════════════
    private void buildPublicInfoPanel(String role, String extra) {
        vboxPublicInfo.getChildren().clear();
        addInfoRow("VAI TRÒ", role, "#8c8c8c",
                role.equals("SELLER") ? "#fb923c" : role.equals("ADMIN") ? "#c084fc" : "#4C6EF5");
        if (viewerRole.equals("ADMIN") && !extra.isEmpty()) {
            try {
                long bal = Long.parseLong(extra.trim());
                addInfoRow("SỐ DƯ VÍ", String.format("%,d VNĐ", bal).replace(",", "."), "#8c8c8c", "#4ade80");
            } catch (Exception ignored) {}
        }
        if (role.equals("SELLER")) {
            addInfoRow("LOẠI TÀI KHOẢN", "Người bán hàng", "#8c8c8c", "#fb923c");
        } else if (role.equals("BIDDER")) {
            addInfoRow("LOẠI TÀI KHOẢN", "Người đấu giá", "#8c8c8c", "#4C6EF5");
        }
        // Note về quyền riêng tư
        Label note = new Label("ℹ️ Một số thông tin được ẩn để bảo vệ quyền riêng tư.");
        note.setStyle("-fx-text-fill: #444; -fx-font-size: 10px; -fx-font-style: italic; -fx-wrap-text: true;");
        note.setMaxWidth(Double.MAX_VALUE);
        vboxPublicInfo.getChildren().add(note);
    }

    private void addInfoRow(String key, String value, String keyColor, String valColor) {
        VBox row = new VBox(3);
        row.setStyle("-fx-border-color: #1a1a2e; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 10 0;");
        Label k = new Label(key);
        k.setStyle("-fx-text-fill: " + keyColor + "; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: " + valColor + "; -fx-font-size: 13px; -fx-font-weight: bold;");
        row.getChildren().addAll(k, v);
        vboxPublicInfo.getChildren().add(row);
    }

    // ════════════════════════════════════════════
    // BUILD ACTIVITY PANEL
    // ════════════════════════════════════════════
    private void buildActivityPanel(String role, String actData) {
        vboxActivity.getChildren().clear();
        if (actData.isEmpty()) {
            Label lbl = new Label("Chưa có hoạt động nào công khai.");
            lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-font-style: italic;");
            vboxActivity.getChildren().add(lbl);
            return;
        }

        String[] items = actData.split(";", -1);
        int count = 0;
        for (String item : items) {
            if (item.trim().isEmpty()) continue;
            String[] p = item.split("#", -1);
            HBox row = buildActivityRow(role, p, count);
            if (row != null) { vboxActivity.getChildren().add(row); count++; }
        }
        lblActivityCount.setText(count + " gần đây");
    }

    private HBox buildActivityRow(String role, String[] p, int idx) {
        String bg = idx % 2 == 0 ? "#0a1130" : "#070c24";
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bg +
                     "; -fx-border-color: #1a1a2e; -fx-border-width: 0 0 1px 0; -fx-padding: 11px 14px;");

        if (role.equals("SELLER") && p.length >= 5) {
            // id#name#price#winner#date
            Label lblId = new Label("#" + p[0]);
            lblId.setPrefWidth(45);
            lblId.setStyle("-fx-text-fill: #fb923c; -fx-font-weight: bold; -fx-font-size: 11px;");

            Label lblName = new Label(p[1]);
            lblName.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(lblName, Priority.ALWAYS);
            lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12px;");

            boolean sold = !p[3].equals("Không có");
            long price = 0; try { price = Long.parseLong(p[2].trim()); } catch (Exception ignored) {}
            Label lblPrice = new Label(price > 0 ? String.format("%,d đ", price).replace(",", ".") : "---");
            lblPrice.setStyle("-fx-text-fill: " + (sold?"#4ade80":"#555") + "; -fx-font-weight: 900; -fx-font-size: 11px;");
            lblPrice.setPrefWidth(110);

            Label lblResult = new Label(sold ? "✅ BÁN ĐƯỢC" : "❌ KHÔNG BÁN");
            lblResult.setStyle("-fx-text-fill: " + (sold?"#4ade80":"#D00000") +
                               "; -fx-font-size: 10px; -fx-font-weight: 900;");
            lblResult.setPrefWidth(95);

            Label lblDate = new Label(p[4]);
            lblDate.setStyle("-fx-text-fill: #555; -fx-font-size: 10px;");
            row.getChildren().addAll(lblId, lblName, lblPrice, lblResult, lblDate);
        } else if (role.equals("BIDDER") && p.length >= 4) {
            // id#name#result#date
            Label lblId = new Label("#" + p[0]);
            lblId.setPrefWidth(45);
            lblId.setStyle("-fx-text-fill: #4C6EF5; -fx-font-weight: bold; -fx-font-size: 11px;");

            Label lblName = new Label(p[1]);
            lblName.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(lblName, Priority.ALWAYS);
            lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12px;");

            String result = p[2];
            String rColor = result.equals("THẮNG") ? "#ffd700" : result.equals("THUA") ? "#8c8c8c" : "#4ade80";
            Label lblResult = new Label(result.equals("THẮNG") ? "🏆 THẮNG" :
                                        result.equals("THUA")  ? "❌ THUA"   : "⏳ ĐANG");
            lblResult.setStyle("-fx-text-fill: " + rColor + "; -fx-font-size: 10px; -fx-font-weight: 900;");
            lblResult.setPrefWidth(80);

            Label lblDate = new Label(p[3]);
            lblDate.setStyle("-fx-text-fill: #555; -fx-font-size: 10px;");
            row.getChildren().addAll(lblId, lblName, lblResult, lblDate);
        } else {
            return null;
        }
        return row;
    }

    // ════════════════════════════════════════════
    // BACK
    // ════════════════════════════════════════════
    @FXML
    void handleBack(ActionEvent event) {
        if (onCloseCallback != null) onCloseCallback.run();
    }

    // ════════════════════════════════════════════
    // REPORT
    // ════════════════════════════════════════════
    @FXML
    void handleReport(ActionEvent event) {
        if (targetUsername == null) return;
        // Ẩn nút report khi admin xem (admin không cần báo cáo)
        ReportUtils.reportUser(rootPane, targetUsername,
                lblRoleBadge != null ? lblRoleBadge.getText() : "USER");
    }

    /** Ẩn nút Báo cáo cho Admin (admin không cần báo cáo user) */
    public void hideReportButton() {
        if (btnReport != null) { btnReport.setVisible(false); btnReport.setManaged(false); }
    }
}
