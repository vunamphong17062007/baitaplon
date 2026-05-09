package com.uet.auction.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ClientApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Dấu "/" ở đầu cực kỳ quan trọng để Maven tìm đúng file FXML
        Parent root = FXMLLoader.load(getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
        Scene scene = new Scene(root, 400, 300);
        primaryStage.setTitle("Hệ thống Đấu giá");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}