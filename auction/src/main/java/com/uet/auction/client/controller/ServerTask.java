package com.uet.auction.client.controller;

import com.uet.auction.client.ServerConfig;
import javafx.application.Platform;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.function.Consumer;

public class ServerTask {

    public static void run(String command, Consumer<String> onResult) {
        new Thread(() -> {
            try (Socket socket = ServerConfig.connect();
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out.println(command);
                String response = in.readLine();
                Platform.runLater(() -> onResult.accept(response != null ? response : ""));
            } catch (Exception e) {
                Platform.runLater(() -> onResult.accept(""));
            }
        }).start();
    }

    public static void run(String command) {
        run(command, r -> {});
    }
}
