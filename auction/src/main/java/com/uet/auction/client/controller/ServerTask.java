package com.uet.auction.client.controller;

import javafx.application.Platform;
import java.util.function.Consumer;

/**
 * Chạy lệnh gửi lên Server trên luồng nền,
 * sau đó gọi callback trên JavaFX Application Thread.
 *
 * Dùng thay cho boilerplate "new Thread + Platform.runLater" lặp lại
 * trong tất cả các Controller.
 */
public class ServerTask {

    /**
     * @param command  Chuỗi lệnh gửi lên Server (VD: "GET_BALANCE;user1")
     * @param onResult Callback nhận chuỗi response, chạy trên FX thread
     */
    public static void run(String command, Consumer<String> onResult) {
        new Thread(() -> {
            String response = BaseController.sendToServer(command);
            Platform.runLater(() -> onResult.accept(response));
        }).start();
    }
}
