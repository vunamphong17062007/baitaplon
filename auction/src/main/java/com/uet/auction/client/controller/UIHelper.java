package com.uet.auction.client.controller;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

/**
 * Tiện ích UI dùng chung — tránh copy-paste giữa các controller.
 */
public class UIHelper {

    // ─── Loading Spinner ─────────────────────────────────────────────────────

    /**
     * Tạo node "Đang tải..." với ProgressIndicator đỏ.
     * Dùng thay cho createLoadingNode() trong HomeController, SellerController, AdminController.
     */
    public static VBox createLoadingNode() {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-padding: 40px;");
        ProgressIndicator pi = new ProgressIndicator(-1.0);
        pi.setPrefSize(32, 32);
        pi.setStyle("-fx-accent: #D00000;");
        Label lbl = new Label("Đang tải dữ liệu...");
        lbl.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 12px; -fx-font-style: italic;");
        box.getChildren().addAll(pi, lbl);
        return box;
    }

    // ─── Empty State ─────────────────────────────────────────────────────────

    /**
     * Tạo node "Chưa có dữ liệu" dạng text xám nghiêng.
     * Dùng thay cho 6+ vị trí tạo Label rỗng thủ công.
     */
    public static VBox createEmptyState(String message) {
        Label lbl = new Label(message);
        lbl.setStyle("-fx-text-fill: #555; -fx-font-size: 12px; -fx-font-style: italic;");
        lbl.setWrapText(true);
        lbl.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(lbl);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-padding: 20px;");
        return box;
    }

    // ─── Price Formatting ─────────────────────────────────────────────────────

    /**
     * Format số tiền kiểu Việt Nam: 1.000.000 đ
     * Dùng thay cho 15+ String.format("%,d").replace(",",".")
     */
    public static String formatPrice(long price) {
        return String.format("%,d đ", price).replace(",", ".");
    }

    /** Overload nhận String — tự parse, trả "---" nếu không hợp lệ */
    public static String formatPrice(String raw) {
        if (raw == null || raw.isBlank()) return "---";
        try {
            return formatPrice(Long.parseLong(raw.trim()));
        } catch (NumberFormatException e) {
            return raw + " đ";
        }
    }

    /** Format VNĐ (không có đơn vị "đ") */
    public static String formatVND(long price) {
        return String.format("%,d VNĐ", price).replace(",", ".");
    }

    // ─── Dimmer Overlay ───────────────────────────────────────────────────────

    /**
     * Bọc popup trong StackPane dimmer rgba(0,0,0,0.75).
     * Dùng thay cho 10+ vị trí tạo thủ công.
     */
    public static StackPane createDimmer(Node popup) {
        return createDimmer(popup, 0.75);
    }

    public static StackPane createDimmer(Node popup, double opacity) {
        StackPane dimmer = new StackPane(popup);
        dimmer.setAlignment(Pos.CENTER);
        dimmer.setStyle("-fx-background-color: rgba(0,0,0," + opacity + ");");
        return dimmer;
    }

    // ─── Nav Button Toggle ────────────────────────────────────────────────────

    /**
     * Đặt nút active = đỏ, các nút còn lại = dark.
     * Dùng thay cho 4+ setNavActive() pattern trong controllers.
     */
    public static void setNavActive(Button active, Button... inactives) {
        if (active != null) {
            active.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            active.getStyleClass().add("neo-btn-red");
        }
        for (Button b : inactives) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add("neo-btn-dark");
        }
    }

    // ─── Node Visibility ──────────────────────────────────────────────────────

    /** Đặt visible + managed cùng lúc (dùng thay cho 2 lệnh setVisible/setManaged lặp đi lặp lại). */
    public static void setVisible(Region node, boolean visible) {
        if (node == null) return;
        node.setVisible(visible);
        node.setManaged(visible);
    }

    // ─── Chat Bubble ─────────────────────────────────────────────────────────

    /**
     * Tạo bubble tin nhắn cho chat.
     * Dùng thay cho buildChatBubble() trong HomeController
     * và buildAdminChatBubble() trong AdminController.
     *
     * @param isSelf true nếu là tin nhắn của người dùng hiện tại (align phải, màu xanh dương)
     *               false nếu là tin nhắn phía kia (align trái, màu xanh lá)
     */
    public static VBox buildChatBubble(String sender, String message, String time, boolean isSelf) {
        VBox bubble = new VBox(2);
        bubble.setMaxWidth(500);
        bubble.setStyle("-fx-padding: 8 14; -fx-background-radius: 8;" +
                        (isSelf ? "-fx-background-color: #1a1a2e;" : "-fx-background-color: #1a3a1a;"));
        Label lblSender = new Label(sender);
        lblSender.setStyle("-fx-text-fill: " + (isSelf ? "#60a5fa" : "#4ade80") +
                           "; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblMsg = new Label(message);
        lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        lblMsg.setWrapText(true);
        lblMsg.setMaxWidth(460);
        Label lblTime = new Label(time);
        lblTime.setStyle("-fx-text-fill: #555; -fx-font-size: 9px;");
        bubble.getChildren().addAll(lblSender, lblMsg, lblTime);
        HBox wrapper = new HBox(bubble);
        wrapper.setAlignment(isSelf ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return new VBox(wrapper);
    }

    // ─── Avatar Loading ───────────────────────────────────────────────────────

    /**
     * Tải ảnh đại diện từ server không đồng bộ.
     * Dùng thay cho loadAvatar() trong ProfileController và PublicProfileController.
     *
     * @param username   Username cần lấy avatar
     * @param imgView    ImageView để hiển thị ảnh
     * @param lblInitial Label chữ cái đầu (ẩn khi có ảnh, hiện khi không có)
     * @param onFail     Runnable chạy trên FX thread khi không có avatar (có thể null)
     */
    public static void loadAvatarAsync(String username, ImageView imgView,
                                       Label lblInitial, Runnable onFail) {
        new Thread(() -> {
            try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
                 java.io.PrintWriter out = new java.io.PrintWriter(socket.getOutputStream(), true);
                 java.io.BufferedReader in = new java.io.BufferedReader(
                         new java.io.InputStreamReader(socket.getInputStream()))) {
                out.println("GET_AVATAR;" + username);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS;")) {
                    byte[] bytes = java.util.Base64.getDecoder()
                            .decode(com.uet.auction.client.ServerConfig.payload(response));
                    Image img = new Image(new java.io.ByteArrayInputStream(bytes));
                    Platform.runLater(() -> {
                        if (imgView != null) imgView.setImage(img);
                        if (lblInitial != null) lblInitial.setVisible(false);
                    });
                } else if (onFail != null) {
                    Platform.runLater(onFail);
                }
            } catch (Exception e) {
                if (onFail != null) Platform.runLater(onFail);
            }
        }).start();
    }

    // ─── Info Row (dùng trong popup chi tiết) ────────────────────────────────

    /** Tạo hàng label-value dùng trong popup chi tiết sản phẩm. */
    public static HBox createInfoRow(String label, String value, String bg, String valueColor) {
        return createInfoRow(label, value, bg, valueColor, null);
    }

    public static HBox createInfoRow(String label, String value, String bg, String valueColor, Runnable onClick) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: " + bg + "; -fx-border-color: #1a1a2e; -fx-border-width: 0 0 1px 0; -fx-padding: 14px 25px;");
        Label lblKey = new Label(label);
        lblKey.setPrefWidth(145);
        lblKey.setStyle("-fx-text-fill: #8c8c8c; -fx-font-size: 10px; -fx-font-weight: 900;");
        Label lblVal = new Label(value);
        lblVal.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblVal, javafx.scene.layout.Priority.ALWAYS);
        lblVal.setWrapText(true);
        String valStyle = "-fx-text-fill: " + valueColor + "; -fx-font-weight: bold; -fx-font-size: 13px;";
        if (onClick != null) { valStyle += " -fx-cursor: hand;"; lblVal.setOnMouseClicked(e -> onClick.run()); }
        lblVal.setStyle(valStyle);
        row.getChildren().addAll(lblKey, lblVal);
        return row;
    }

    // ─── Notification Popup ───────────────────────────────────────────────────

    /**
     * Hiện popup thông báo thành công / thất bại có nút đóng và tự đóng sau 3 giây.
     * Dùng thay cho showToast() trong ProfileController và ReportUtils.
     */
    public static void showNotificationPopup(StackPane root, boolean success, String message) {
        Platform.runLater(() -> {
            String accent  = success ? "#4ade80" : "#D00000";
            String headerBg= success ? "#0d1f0d"  : "#2d0505";
            String textColor = success ? "#0d1f0d"  : "white";
            String icon    = success ? "✔" : "✕";
            String title   = success ? "THÀNH CÔNG" : "THẤT BẠI";

            VBox popup = new VBox(0);
            popup.setMaxSize(380, Region.USE_PREF_SIZE);
            popup.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: black;" +
                           "-fx-border-width: 3px; -fx-effect: dropshadow(one-pass-box,black,0,1.0,8,8);");

            VBox header = new VBox(6);
            header.setAlignment(Pos.CENTER);
            header.setStyle("-fx-background-color: " + headerBg +
                            "; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 18px;");
            Label lblIcon = new Label(icon);
            lblIcon.setStyle("-fx-font-size: 36px; -fx-text-fill: " + accent + ";");
            Label lblTag  = new Label(title);
            lblTag.setStyle("-fx-background-color: " + accent + "; -fx-text-fill: " + textColor +
                            "; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 3 12;");
            header.getChildren().addAll(lblIcon, lblTag);

            VBox body = new VBox(0);
            body.setAlignment(Pos.CENTER);
            body.setStyle("-fx-padding: 18px 22px;");
            Label lblMsg = new Label(message);
            lblMsg.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;");
            lblMsg.setWrapText(true);
            lblMsg.setMaxWidth(Double.MAX_VALUE);
            body.getChildren().add(lblMsg);

            HBox footer = new HBox();
            footer.setAlignment(Pos.CENTER);
            footer.setStyle("-fx-background-color: #070c24; -fx-border-color: black;" +
                            "-fx-border-width: 3px 0 0 0; -fx-padding: 12px;");
            javafx.scene.control.Button btnClose = new javafx.scene.control.Button("✔  ĐÃ HIỂU");
            btnClose.setStyle("-fx-background-color: " + accent + "; -fx-text-fill: " + textColor +
                              "; -fx-font-weight: 900; -fx-font-size: 12px;" +
                              "-fx-border-color: black; -fx-border-width: 3px;" +
                              "-fx-padding: 8 32; -fx-cursor: hand;");
            footer.getChildren().add(btnClose);

            javafx.scene.layout.Region bar = new javafx.scene.layout.Region();
            bar.setPrefHeight(6);
            bar.setStyle("-fx-background-color: linear-gradient(to right,black," + accent + ",black);");

            popup.getChildren().addAll(header, body, footer, bar);
            StackPane dimmer = createDimmer(popup, 0.6);
            root.getChildren().add(dimmer);

            btnClose.setOnAction(e -> root.getChildren().remove(dimmer));
            new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(3),
                    e -> root.getChildren().remove(dimmer))).play();
        });
    }
}
