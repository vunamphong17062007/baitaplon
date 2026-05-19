package com.uet.auction.client.controller;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.*;
import java.net.*;

/**
 * Tiện ích hiển thị popup Báo cáo.
 * Gửi report như tin nhắn lên chat hỗ trợ Admin.
 */
public class ReportUtils {

    // ═══════════════════════════════════════════════════════
    // Báo cáo SẢN PHẨM
    // ═══════════════════════════════════════════════════════
    public static void reportProduct(StackPane root, int productId, String productName) {
        String[] reasons = {
            "Sản phẩm giả mạo / không đúng mô tả",
            "Giá bất thường / bất hợp lệ",
            "Hình ảnh sai / không liên quan",
            "Vi phạm quy định sàn",
            "Nghi ngờ lừa đảo",
            "Lý do khác"
        };
        String subject  = "🚩 BÁO CÁO SẢN PHẨM";
        String subtitle = "SP #" + productId + " — \"" + productName + "\"";
        String msgPrefix = "[BÁO CÁO SẢN PHẨM] #" + productId + " \"" + productName + "\"";
        showDialog(root, subject, subtitle, reasons, msgPrefix);
    }

    // ═══════════════════════════════════════════════════════
    // Báo cáo TÀI KHOẢN
    // ═══════════════════════════════════════════════════════
    public static void reportUser(StackPane root, String targetUsername, String targetRole) {
        String[] reasons = {
            "Gian lận / Lừa đảo trong đấu giá",
            "Ngôn ngữ/hành vi không phù hợp",
            "Spam tin nhắn hỗ trợ",
            "Tài khoản giả mạo",
            "Thông tin sản phẩm sai lệch",
            "Lý do khác"
        };
        String subject  = "🚩 BÁO CÁO TÀI KHOẢN";
        String subtitle = "@" + targetUsername + " (" + targetRole + ")";
        String msgPrefix = "[BÁO CÁO TÀI KHOẢN] @" + targetUsername;
        showDialog(root, subject, subtitle, reasons, msgPrefix);
    }

    // ═══════════════════════════════════════════════════════
    // DIALOG DÙNG CHUNG
    // ═══════════════════════════════════════════════════════
    private static void showDialog(StackPane root, String subject, String subtitle,
                                   String[] reasons, String msgPrefix) {
        // Root popup
        VBox popup = new VBox(0);
        popup.setMaxSize(460, javafx.scene.layout.Region.USE_PREF_SIZE);
        popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black;" +
                       "-fx-border-width: 3px;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

        // Header
        VBox header = new VBox(5);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: #2d0505; -fx-border-color: black;" +
                        "-fx-border-width: 0 0 3px 0; -fx-padding: 18px 22px;");
        Label lblIcon = new Label("🚩");
        lblIcon.setStyle("-fx-font-size: 32px;");
        Label lblTitle = new Label(subject);
        lblTitle.setStyle("-fx-text-fill: #D00000; -fx-font-size: 16px; -fx-font-weight: 900;");
        Label lblSub = new Label(subtitle);
        lblSub.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");
        header.getChildren().addAll(lblIcon, lblTitle, lblSub);

        // Body
        VBox body = new VBox(12);
        body.setStyle("-fx-padding: 18px 22px;");

        // Lý do
        Label lblReasonTitle = new Label("CHỌN LÝ DO BÁO CÁO");
        lblReasonTitle.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");

        // Toggle group cho reason chips
        ToggleGroup tg = new ToggleGroup();
        VBox reasonBox = new VBox(6);
        for (String r : reasons) {
            ToggleButton btn = new ToggleButton(r);
            btn.setToggleGroup(tg);
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setStyle("-fx-background-color: #232941; -fx-text-fill: #b8b6d0;" +
                         "-fx-font-size: 11px; -fx-border-color: #444; -fx-border-width: 1px;" +
                         "-fx-padding: 8 12; -fx-cursor: hand; -fx-alignment: CENTER_LEFT;");
            btn.selectedProperty().addListener((obs, oldV, newV) -> {
                if (newV) {
                    btn.setStyle("-fx-background-color: #2d0505; -fx-text-fill: #D00000;" +
                                 "-fx-font-size: 11px; -fx-border-color: #D00000; -fx-border-width: 2px;" +
                                 "-fx-padding: 8 12; -fx-cursor: hand; -fx-font-weight: 900; -fx-alignment: CENTER_LEFT;");
                } else {
                    btn.setStyle("-fx-background-color: #232941; -fx-text-fill: #b8b6d0;" +
                                 "-fx-font-size: 11px; -fx-border-color: #444; -fx-border-width: 1px;" +
                                 "-fx-padding: 8 12; -fx-cursor: hand; -fx-alignment: CENTER_LEFT;");
                }
            });
            reasonBox.getChildren().add(btn);
        }

        // Chi tiết thêm
        Label lblDetailTitle = new Label("CHI TIẾT THÊM (TÙY CHỌN)");
        lblDetailTitle.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");
        TextArea txtDetail = new TextArea();
        txtDetail.setPromptText("Mô tả chi tiết vấn đề bạn gặp phải...");
        txtDetail.setPrefRowCount(3);
        txtDetail.setWrapText(true);
        txtDetail.setStyle("-fx-background-color: #0d1228; -fx-text-fill: white;" +
                           "-fx-border-color: #444; -fx-border-width: 2px; -fx-font-size: 12px;");

        body.getChildren().addAll(lblReasonTitle, reasonBox, lblDetailTitle, txtDetail);

        // Footer
        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black;" +
                        "-fx-border-width: 3px 0 0 0; -fx-padding: 14px;");
        Button btnSubmit = new Button("🚩  GỬI BÁO CÁO");
        btnSubmit.setStyle("-fx-background-color: #D00000; -fx-text-fill: white;" +
                           "-fx-font-weight: 900; -fx-font-size: 13px;" +
                           "-fx-border-color: black; -fx-border-width: 3px;" +
                           "-fx-padding: 10 28; -fx-cursor: hand;");
        Button btnCancel = new Button("✕  HỦY");
        btnCancel.setStyle("-fx-background-color: #232941; -fx-text-fill: white;" +
                           "-fx-font-weight: 900; -fx-font-size: 13px;" +
                           "-fx-border-color: #555; -fx-border-width: 2px;" +
                           "-fx-padding: 10 28; -fx-cursor: hand;");
        footer.getChildren().addAll(btnSubmit, btnCancel);

        popup.getChildren().addAll(header, body, footer);

        // Dimmer
        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.82);");
        root.getChildren().add(dimmer);

        btnCancel.setOnAction(ev -> root.getChildren().remove(dimmer));
        dimmer.setOnMouseClicked(ev -> { if (ev.getTarget() == dimmer) root.getChildren().remove(dimmer); });

        btnSubmit.setOnAction(ev -> {
            Toggle sel = tg.getSelectedToggle();
            if (sel == null) {
                shake(popup);
                return;
            }
            String reason = ((ToggleButton) sel).getText();
            String detail = txtDetail.getText().trim();
            String message = msgPrefix + " | Lý do: " + reason
                    + (detail.isEmpty() ? "" : " | Chi tiết: " + detail);
            root.getChildren().remove(dimmer);
            sendReport(message, root);
        });
    }

    // ═══════════════════════════════════════════════════════
    // GỬI BÁO CÁO LÊN CHAT ADMIN
    // ═══════════════════════════════════════════════════════
    private static void sendReport(String message, StackPane root) {
        String reporter = UserSession.currentUser;
        new Thread(() -> {
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println("SEND_MESSAGE;" + reporter + ";" + message);
                String response = in.readLine();
                boolean ok = response != null && response.startsWith("SUCCESS");
                Platform.runLater(() -> showToast(root, ok,
                        ok ? "✔ Báo cáo đã được gửi tới Admin!" : "✕ Gửi báo cáo thất bại."));
            } catch (Exception e) {
                Platform.runLater(() -> showToast(root, false, "✕ Không thể kết nối máy chủ."));
            }
        }).start();
    }

    // ═══════════════════════════════════════════════════════
    // HIỆU ỨNG PHỤ
    // ═══════════════════════════════════════════════════════
    private static void shake(VBox node) {
        javafx.animation.TranslateTransition tt =
                new javafx.animation.TranslateTransition(javafx.util.Duration.millis(60), node);
        tt.setByX(8); tt.setCycleCount(4); tt.setAutoReverse(true); tt.play();
    }

    private static void showToast(StackPane root, boolean ok, String msg) {
        Label toast = new Label(msg);
        toast.setStyle("-fx-background-color: " + (ok ? "#0d1f0d" : "#2d0505") + ";" +
                       "-fx-text-fill: " + (ok ? "#4ade80" : "#D00000") + ";" +
                       "-fx-font-weight: 900; -fx-font-size: 13px;" +
                       "-fx-border-color: " + (ok ? "#4ade80" : "#D00000") + ";" +
                       "-fx-border-width: 3px; -fx-padding: 12 24;" +
                       "-fx-effect: dropshadow(one-pass-box,black,0,1.0,4,4);");
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new javafx.geometry.Insets(0, 0, 30, 0));
        root.getChildren().add(toast);
        javafx.animation.Timeline dismiss = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(4),
                        e -> root.getChildren().remove(toast)));
        dismiss.play();
    }
}
