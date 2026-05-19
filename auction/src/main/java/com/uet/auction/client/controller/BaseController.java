package com.uet.auction.client.controller;

import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Base controller dùng Template Method Pattern.
 *
 * Chứa logic CHUNG (logout, openPublicProfile, showOverlay)
 * mà mọi controller đều có nhưng đang bị copy-paste.
 *
 * Subclass phải implement:
 *   - getRootStackPane()  → trả về StackPane gốc của màn hình
 *   - stopAllTimers()     → dừng tất cả Timeline/Timer của controller đó
 */
public abstract class BaseController implements Initializable {

    // ═══════════════════════════════════════════
    // ABSTRACT — Subclass phải cung cấp
    // ═══════════════════════════════════════════

    /** Trả về StackPane root để add/remove overlay. */
    protected abstract StackPane getRootStackPane();

    /** Dừng tất cả Timeline/Timer của controller. */
    protected abstract void stopAllTimers();

    // ═══════════════════════════════════════════
    // TEMPLATE METHOD — Logic chung, không override
    // ═══════════════════════════════════════════

    /**
     * Đăng xuất: dừng timers → xóa session → chuyển về Login.
     * Gọi từ @FXML handleLogout() trong mỗi subclass.
     */
    protected final void doLogout(Node source) {
        try {
            stopAllTimers();
            UserSession.currentUser = "";
            UserSession.role = "";
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) source.getScene().getWindow();
            stage.setMaximized(false);
            stage.setScene(new Scene(root));
            stage.setTitle("BIDDINGXXX - Đăng nhập hệ thống");
            stage.centerOnScreen();
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ═══════════════════════════════════════════
    // HOOK — Subclass có thể override nếu cần
    // ═══════════════════════════════════════════

    /**
     * Mở trang cá nhân CÔNG KHAI của người dùng khác dưới dạng overlay.
     * AdminController override để dùng ProfilePage.fxml thay vì PublicProfilePage.fxml.
     */
    protected void openPublicProfile(String targetUsername) {
        if (targetUsername == null || targetUsername.isEmpty()
                || targetUsername.equals("---") || targetUsername.equals("Không có")) return;
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/PublicProfilePage.fxml"));
            Parent profileRoot = loader.load();
            PublicProfileController pc = loader.getController();
            pc.setTarget(targetUsername, UserSession.role,
                    () -> removeOverlay(profileRoot));
            showOverlay(profileRoot);
            pc.loadPublicProfile();
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ═══════════════════════════════════════════
    // UTILITY — Helper overlay dùng chung
    // ═══════════════════════════════════════════

    /**
     * Thêm node vào StackPane root dưới dạng overlay (fill toàn màn hình).
     * Dùng cho profile overlay, chat overlay, v.v.
     */
    protected final void showOverlay(Parent overlayRoot) {
        if (overlayRoot instanceof Region r) {
            r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            r.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        }
        getRootStackPane().getChildren().add(overlayRoot);
    }

    /** Xóa overlay khỏi StackPane root. */
    protected final void removeOverlay(Parent overlayRoot) {
        getRootStackPane().getChildren().remove(overlayRoot);
    }

    // ═══════════════════════════════════════════
    // SERVER COMMUNICATION
    // ═══════════════════════════════════════════

    /**
     * Gửi lệnh lên server và trả về response string.
     * Dùng từ bên trong Thread (blocking).
     * Trả về "" nếu lỗi kết nối hoặc server không phản hồi.
     *
     * Thay thế boilerplate 3-dòng Socket+PrintWriter+BufferedReader
     * lặp lại 50+ lần trong các controller.
     */
    protected static String sendToServer(String command) {
        try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
             java.io.PrintWriter out = new java.io.PrintWriter(socket.getOutputStream(), true);
             java.io.BufferedReader in = new java.io.BufferedReader(
                     new java.io.InputStreamReader(socket.getInputStream()))) {
            out.println(command);
            String response = in.readLine();
            return response != null ? response : "";
        } catch (Exception e) {
            return ""; // empty = thất bại, caller kiểm tra startsWith("SUCCESS")
        }
    }

    // ═══════════════════════════════════════════
    // DEFAULT INITIALIZE — Subclass override khi cần
    // ═══════════════════════════════════════════

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Mỗi subclass override với logic khởi tạo riêng
    }
}
