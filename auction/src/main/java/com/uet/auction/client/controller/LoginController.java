package com.uet.auction.client.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class LoginController {

    // --- CÁC BIẾN CHO PHẦN ĐĂNG NHẬP ---
    @FXML
    private RadioButton rbBidder;
    @FXML
    private RadioButton rbSeller;
    @FXML
    private ToggleGroup roleGroup;
    @FXML
    private TextField txtUsername;
    @FXML
    private PasswordField txtPassword;
    @FXML
    private Button btnLogin;
    @FXML
    private Label lblMessage;

    // --- CÁC BIẾN CHO PHẦN ĐĂNG KÝ ---
    @FXML
    private TextField txtRegEmail;
    @FXML
    private PasswordField txtRegPassword;
    @FXML
    private PasswordField txtRegConfirm;
    @FXML
    private Label lblRegMessage;

    // ==========================================
    // 1. XỬ LÝ SỰ KIỆN ĐĂNG NHẬP
    // ==========================================
    @FXML
    void handleLogin(ActionEvent event) {
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText().trim();
        if (username.contains(";") || password.contains(";")) {
            lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
            lblMessage.setText("Tài khoản hoặc mật khẩu không hợp lệ!");
            return;
        }

        if (username.isEmpty() || password.isEmpty()) {
            lblMessage.setStyle("-fx-text-fill: #ff4d4d;"); // Màu đỏ báo lỗi
            lblMessage.setText("Vui lòng nhập đủ thông tin!");
            return;
        }

        lblMessage.setStyle("-fx-text-fill: white;");
        lblMessage.setText("Đang kết nối đến Server...");

        // Chạy socket trên background thread, tránh block JavaFX UI thread
        new Thread(() -> {
            try (Socket socket = new Socket(com.uet.auction.client.ServerConfig.IP, com.uet.auction.client.ServerConfig.PORT);
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("LOGIN;" + username + ";" + password);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS")) {
                    UserSession.currentUser = username;
                    UserSession.role = response.split(";")[1];

                    Platform.runLater(() -> {
                        try {
                            String fxmlPath = "";
                            switch (UserSession.role) {
                                case "ADMIN":
                                    fxmlPath = "/com/uet/auction/client/view/AdminDashboard.fxml";
                                    break;
                                case "SELLER":
                                    fxmlPath = "/com/uet/auction/client/view/SellerDashboard.fxml";
                                    break;
                                case "BIDDER":
                                default:
                                    fxmlPath = "/com/uet/auction/client/view/Dashboard.fxml";
                                    break;
                            }
                            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
                            Parent root = loader.load();
                            Stage stage = (Stage) btnLogin.getScene().getWindow();
                            stage.setScene(new Scene(root));
                            stage.setTitle("BIDDINGXXX - Sàn đấu giá (Vai trò: " + UserSession.role + ")");
                            stage.centerOnScreen();
                        } catch (Exception ex) {
                            lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                            lblMessage.setText("Lỗi tải giao diện: " + ex.getMessage());
                            ex.printStackTrace();
                        }
                    });
                } else {
                    String errorMsg = (response != null && response.contains(";")) ? response.split(";")[1] : "Lỗi không xác định";
                    Platform.runLater(() -> {
                        lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                        lblMessage.setText("Lỗi: " + errorMsg);
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> {
                    lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                    lblMessage.setText("Không thể kết nối! Máy chủ chưa bật?");
                });
                System.out.println("Lỗi Client Socket: " + e.getMessage());
            }
        }).start();
    }

    // ==========================================
    // 2. XỬ LÝ SỰ KIỆN ĐĂNG KÝ
    // ==========================================
    @FXML
    void handleRegister(ActionEvent event) {
        String email = txtRegEmail.getText().trim();
        String pass = txtRegPassword.getText().trim();
        if (email.contains(";") || pass.contains(";")) {
            lblRegMessage.setStyle("-fx-text-fill: #ff4d4d;");
            lblRegMessage.setText("Tên và mật khẩu không được chứa dấu chấm phẩy (;)");
            return;
        }
        String confirm = txtRegConfirm.getText().trim();
        String role = rbBidder.isSelected() ? "BIDDER" : "SELLER";

        if (email.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
            lblRegMessage.setStyle("-fx-text-fill: #ff4d4d;");
            lblRegMessage.setText("Vui lòng nhập đủ thông tin!");
            return;
        }

        if (!pass.equals(confirm)) {
            lblRegMessage.setStyle("-fx-text-fill: #ff4d4d;");
            lblRegMessage.setText("Mật khẩu xác nhận không khớp!");
            return;
        }

        new Thread(() -> {
            try (Socket socket = new Socket(com.uet.auction.client.ServerConfig.IP, com.uet.auction.client.ServerConfig.PORT);
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("REGISTER;" + email + ";" + pass + ";" + role);
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS")) {
                    Platform.runLater(() -> {
                        lblRegMessage.setStyle("-fx-text-fill: #00A86B;");
                        lblRegMessage.setText("Đăng ký thành công! Hãy đăng nhập bên trái.");
                        txtRegEmail.clear();
                        txtRegPassword.clear();
                        txtRegConfirm.clear();
                    });
                } else {
                    String errorMsg = (response != null && response.contains(";")) ? response.split(";")[1] : "Lỗi không xác định";
                    Platform.runLater(() -> {
                        lblRegMessage.setStyle("-fx-text-fill: #ff4d4d;");
                        lblRegMessage.setText("Lỗi: " + errorMsg);
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> {
                    lblRegMessage.setStyle("-fx-text-fill: #ff4d4d;");
                    lblRegMessage.setText("Không thể kết nối máy chủ!");
                });
            }
        }).start();
    }
}