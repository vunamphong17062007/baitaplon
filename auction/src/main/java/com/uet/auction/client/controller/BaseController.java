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

public abstract class BaseController implements Initializable {

    protected abstract StackPane getRootStackPane();

    protected abstract void stopAllTimers();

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

    protected final void showOverlay(Parent overlayRoot) {
        if (overlayRoot instanceof Region r) {
            r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            r.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        }
        getRootStackPane().getChildren().add(overlayRoot);
    }

    protected final void removeOverlay(Parent overlayRoot) {
        getRootStackPane().getChildren().remove(overlayRoot);
    }

    protected static String sendToServer(String command) {
        try (java.net.Socket socket = com.uet.auction.client.ServerConfig.connect();
             java.io.PrintWriter out = new java.io.PrintWriter(socket.getOutputStream(), true);
             java.io.BufferedReader in = new java.io.BufferedReader(
                     new java.io.InputStreamReader(socket.getInputStream()))) {
            out.println(command);
            String response = in.readLine();
            return response != null ? response : "";
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {

    }
}
