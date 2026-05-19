package com.uet.auction.client.controller;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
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
}
