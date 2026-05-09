package com.uet.auction.client.controller;

import java.net.URL;
import java.util.ResourceBundle;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

// Thêm "implements Initializable" để có thể chạy code ngay khi mở giao diện
public class DashboardController implements Initializable {

    @FXML private BorderPane mainBorderPane;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Tự động load trang chủ khi vừa đăng nhập vào
        loadView("Home.fxml");
    }

    private void loadView(String fxmlFileName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/uet/auction/client/view/" + fxmlFileName));
            Parent view = loader.load();
            mainBorderPane.setCenter(view);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void showHome(ActionEvent event) {
        loadView("Home.fxml");
    }

    @FXML
    void showProductManagement(ActionEvent event) {
        loadView("ProductManagement.fxml");
    }

    @FXML
    void showSettings(ActionEvent event) {
        loadView("Settings.fxml");
    }

    @FXML
    void handleLogout(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}