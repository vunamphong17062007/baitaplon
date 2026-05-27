package com.uet.auction.client;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Launcher extends Application {

    private Process     serverProcess;
    private boolean     serverDetectedAlive = false;

    private TextArea    logArea;
    private Label       lblServerStatus;
    private Circle      statusDot;
    private Button      btnStartServer;
    private Button      btnStopServer;
    private Button      btnStartClient;
    private Button      btnRebuild;
    private Label       lblBuildStatus;

    private Timeline    statusChecker;

    private static final int SERVER_PORT = 8080;

    @Override
    public void start(Stage stage) {
        VBox root = buildUI();

        Scene scene = new Scene(root, 820, 640);
        stage.setTitle("BIDDINGXXX — Launcher");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.setMinWidth(700);
        stage.setMinHeight(500);
        stage.show();

        startStatusChecker();
        appendLog("Launcher khởi động. Nhấn ▶ KHỞI ĐỘNG SERVER trước, sau đó ▶ MỞ CLIENT.");

        stage.setOnCloseRequest(e -> {
            if (statusChecker != null) statusChecker.stop();
            stopServerProcess();
        });
    }

    private VBox buildUI() {
        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: #070c24;");

        root.getChildren().addAll(
                buildHeader(),
                buildStatusBar(),
                buildActionArea(),
                buildLogSection()
        );
        VBox.setVgrow(root.getChildren().get(3), Priority.ALWAYS);
        return root;
    }

    private VBox buildHeader() {
        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle(
                "-fx-background-color: #0a1130;" +
                        "-fx-border-color: black; -fx-border-width: 0 0 4px 0;" +
                        "-fx-padding: 24px 32px;");

        Label title = new Label("BIDDINGXXX");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 38px; -fx-font-weight: 900;");

        Label sub = new Label("HỆ THỐNG ĐẤU GIÁ TRỰC TUYẾN — LAUNCHER");
        sub.setStyle("-fx-text-fill: #444; -fx-font-size: 11px; -fx-font-weight: bold;");

        Region bar = new Region();
        bar.setPrefHeight(4);
        bar.setStyle("-fx-background-color: linear-gradient(to right, black, #D00000, black);");

        header.getChildren().addAll(title, sub, bar);
        return header;
    }

    private HBox buildStatusBar() {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle(
                "-fx-background-color: #0d1228;" +
                        "-fx-border-color: black; -fx-border-width: 0 0 2px 0;" +
                        "-fx-padding: 10px 24px;");

        statusDot = new Circle(7);
        statusDot.setFill(Color.web("#333"));

        lblServerStatus = new Label("Server: Chưa khởi động");
        lblServerStatus.setStyle("-fx-text-fill: #555; -fx-font-size: 12px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lblBuildStatus = new Label("");
        lblBuildStatus.setStyle("-fx-text-fill: #555; -fx-font-size: 11px;");

        Label portLabel = new Label("PORT: " + SERVER_PORT);
        portLabel.setStyle("-fx-text-fill: #333; -fx-font-size: 11px;");

        bar.getChildren().addAll(statusDot, lblServerStatus, spacer, lblBuildStatus, portLabel);
        return bar;
    }

    private HBox buildActionArea() {
        HBox area = new HBox(20);
        area.setAlignment(Pos.CENTER);
        area.setPadding(new Insets(24, 32, 16, 32));
        area.setStyle("-fx-background-color: #070c24;");

        area.getChildren().addAll(
                buildServerCard(),
                buildSeparator(),
                buildClientCard()
        );
        return area;
    }

    private VBox buildServerCard() {
        VBox card = new VBox(14);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(320);
        card.setStyle(
                "-fx-background-color: #0d1228;" +
                        "-fx-border-color: #1a1a2e; -fx-border-width: 3px;" +
                        "-fx-padding: 28px 32px;" +
                        "-fx-background-radius: 0;");

        Label icon = new Label("🖥");
        icon.setStyle("-fx-font-size: 38px;");

        Label title = new Label("MÁY CHỦ  (SERVER)");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: 900;");

        Label desc = new Label("Xử lý kết nối, logic đấu giá\nvà truy cập cơ sở dữ liệu MySQL");
        desc.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-text-alignment: center;");
        desc.setAlignment(Pos.CENTER);
        desc.setMaxWidth(Double.MAX_VALUE);

        btnStartServer = styledButton("▶   KHỞI ĐỘNG SERVER", "#D00000", "white");
        btnStartServer.setOnAction(e -> startServer());

        btnStopServer = styledButton("■   DỪNG SERVER", "#1a1a2e", "#555");
        btnStopServer.setDisable(true);
        btnStopServer.setOnAction(e -> stopServer());

        btnRebuild = styledButton("🔨   BIÊN DỊCH LẠI", "#1a1a2e", "#8c8c8c");
        btnRebuild.setStyle(btnRebuild.getStyle() +
                "-fx-border-color: #333; -fx-font-size: 11px; -fx-padding: 8 20;");
        btnRebuild.setOnAction(e -> rebuildProject());

        card.getChildren().addAll(icon, title, desc, btnStartServer, btnStopServer, btnRebuild);
        return card;
    }

    private Region buildSeparator() {
        Region sep = new Region();
        sep.setPrefWidth(2);
        sep.setPrefHeight(200);
        sep.setStyle("-fx-background-color: #1a1a2e;");
        return sep;
    }

    private VBox buildClientCard() {
        VBox card = new VBox(14);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(320);
        card.setStyle(
                "-fx-background-color: #0d1228;" +
                        "-fx-border-color: #1a1a2e; -fx-border-width: 3px;" +
                        "-fx-padding: 28px 32px;");

        Label icon = new Label("💻");
        icon.setStyle("-fx-font-size: 38px;");

        Label title = new Label("ỨNG DỤNG  (CLIENT)");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: 900;");

        Label desc = new Label("Giao diện người dùng cho\nBidder · Seller · Admin");
        desc.setStyle("-fx-text-fill: #555; -fx-font-size: 11px; -fx-text-alignment: center;");
        desc.setAlignment(Pos.CENTER);
        desc.setMaxWidth(Double.MAX_VALUE);

        btnStartClient = styledButton("▶   MỞ GIAO DIỆN CLIENT", "#1d4ed8", "white");
        btnStartClient.setOnAction(e -> startClient());

        Label tip = new Label("💡 Có thể mở nhiều cửa sổ client cùng lúc");
        tip.setStyle("-fx-text-fill: #334; -fx-font-size: 10px;");

        Label tip2 = new Label("⚠  Khởi động Server trước khi mở Client");
        tip2.setStyle("-fx-text-fill: #4a3300; -fx-font-size: 10px;");

        card.getChildren().addAll(icon, title, desc, btnStartClient, tip, tip2);
        return card;
    }

    private VBox buildLogSection() {
        VBox section = new VBox(8);
        section.setPadding(new Insets(8, 20, 20, 20));
        VBox.setVgrow(section, Priority.ALWAYS);

        HBox logHeader = new HBox(10);
        logHeader.setAlignment(Pos.CENTER_LEFT);

        Label lblTitle = new Label("SERVER LOG");
        lblTitle.setStyle("-fx-text-fill: #444; -fx-font-size: 10px; -fx-font-weight: 900;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnClear = new Button("XÓA LOG");
        btnClear.setStyle(
                "-fx-background-color: #0d1228; -fx-text-fill: #444;" +
                        "-fx-font-size: 9px; -fx-border-color: #1a1a2e; -fx-border-width: 1px;" +
                        "-fx-cursor: hand; -fx-padding: 3 10;");
        btnClear.setOnAction(e -> logArea.clear());
        logHeader.getChildren().addAll(lblTitle, spacer, btnClear);

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(false);
        logArea.setStyle(
                "-fx-background-color: #020408; -fx-text-fill: #4ade80;" +
                        "-fx-font-family: 'Courier New'; -fx-font-size: 11px;" +
                        "-fx-border-color: #1a1a2e; -fx-border-width: 2px;" +
                        "-fx-control-inner-background: #020408;");
        VBox.setVgrow(logArea, Priority.ALWAYS);

        section.getChildren().addAll(logHeader, logArea);
        return section;
    }

    private Button styledButton(String text, String bg, String fg) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle(
                "-fx-background-color: " + bg + "; -fx-text-fill: " + fg + ";" +
                        "-fx-font-weight: 900; -fx-font-size: 13px;" +
                        "-fx-border-color: black; -fx-border-width: 3px;" +
                        "-fx-padding: 12 20; -fx-cursor: hand;");
        return btn;
    }

    private void startServer() {
        btnStartServer.setDisable(true);
        btnStartServer.setText("⏳   ĐANG KHỞI ĐỘNG...");
        appendLog("▶ Đang khởi động Server...");

        new Thread(() -> {
            try {
                List<String> cmd = buildMvnCommand(
                        "compile", "exec:java@server",
                        "-Dfile.encoding=UTF-8"
                );

                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.directory(projectDir());
                pb.redirectErrorStream(true);
                serverProcess = pb.start();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(serverProcess.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String ln = line;
                        Platform.runLater(() -> {
                            logArea.appendText(ln + "\n");
                            logArea.setScrollTop(Double.MAX_VALUE);
                        });
                    }
                }

            } catch (Exception ex) {
                Platform.runLater(() ->
                        appendLog("❌ Lỗi khởi động server: " + ex.getMessage()));
            }

            Platform.runLater(() -> {
                serverProcess = null;
                setServerButtonsStopped();
                appendLog("■ Tiến trình server đã kết thúc.");
            });
        }).start();

        new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            btnStopServer.setDisable(false);
            btnStopServer.setStyle(
                    "-fx-background-color: #7c2d12; -fx-text-fill: white;" +
                            "-fx-font-weight: 900; -fx-font-size: 13px;" +
                            "-fx-border-color: black; -fx-border-width: 3px;" +
                            "-fx-padding: 12 20; -fx-cursor: hand;");
        })).play();
    }

    private void stopServer() {
        stopServerProcess();
        setServerButtonsStopped();
        appendLog("■ Đã gửi lệnh dừng server.");
    }

    private void stopServerProcess() {
        if (serverProcess != null) {
            serverProcess.descendants().forEach(ProcessHandle::destroy);
            serverProcess.destroy();
            serverProcess = null;
        }
    }

    private void setServerButtonsStopped() {
        btnStartServer.setDisable(false);
        btnStartServer.setText("▶   KHỞI ĐỘNG SERVER");
        btnStopServer.setDisable(true);
        btnStopServer.setStyle(
                "-fx-background-color: #1a1a2e; -fx-text-fill: #555;" +
                        "-fx-font-weight: 900; -fx-font-size: 13px;" +
                        "-fx-border-color: #333; -fx-border-width: 3px;" +
                        "-fx-padding: 12 20; -fx-cursor: hand;");
    }

    private void startClient() {
        appendLog("▶ Đang mở giao diện Client...");
        new Thread(() -> {
            try {
                // Tìm client.jar cạnh file đang chạy, hoặc trong thư mục target/
                File clientJar = findClientJar();
                if (clientJar == null) {
                    Platform.runLater(() ->
                            appendLog("❌ Không tìm thấy client.jar! Hãy chạy 'mvn package' trước."));
                    return;
                }
                // Dùng đúng java đang chạy Launcher này (Liberica)
                String javaExec = ProcessHandle.current().info().command()
                        .orElse(System.getProperty("java.home") + "/bin/java");
                List<String> cmd = new ArrayList<>();
                cmd.add(javaExec);
                cmd.add("-jar");
                cmd.add(clientJar.getAbsolutePath());
                new ProcessBuilder(cmd)
                        .redirectErrorStream(true)
                        .start();
                Platform.runLater(() -> appendLog("✔ Cửa sổ client đã mở: " + clientJar.getAbsolutePath()));
            } catch (Exception ex) {
                Platform.runLater(() ->
                        appendLog("❌ Lỗi mở client: " + ex.getMessage()));
            }
        }).start();
    }

    /** Tìm client.jar: cạnh launcher JAR, trong target/, hoặc thư mục hiện tại */
    private File findClientJar() {
        // 1. Cạnh file JAR đang chạy (server.jar và client.jar cùng thư mục)
        try {
            File selfJar = new File(Launcher.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            File sibling = new File(selfJar.getParent(), "client.jar");
            if (sibling.exists()) return sibling;
        } catch (Exception ignored) {}
        // 2. Trong target/ của project
        File target = new File(projectDir(), "target/client.jar");
        if (target.exists()) return target;
        // 3. Thư mục hiện tại
        File local = new File("client.jar");
        if (local.exists()) return local;
        return null;
    }

    private void rebuildProject() {
        btnRebuild.setDisable(true);
        btnRebuild.setText("⏳  ĐANG BIÊN DỊCH...");
        appendLog("🔨 Bắt đầu biên dịch dự án...");
        Platform.runLater(() -> lblBuildStatus.setText("⏳ Đang biên dịch..."));

        new Thread(() -> {
            try {
                List<String> cmd = buildMvnCommand("compile", "-q");
                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.directory(projectDir());
                pb.redirectErrorStream(true);
                Process p = pb.start();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(p.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String ln = line;
                        Platform.runLater(() -> {
                            logArea.appendText(ln + "\n");
                            logArea.setScrollTop(Double.MAX_VALUE);
                        });
                    }
                }

                int exitCode = p.waitFor();
                final boolean ok = exitCode == 0;
                Platform.runLater(() -> {
                    if (ok) {
                        appendLog("✅ Biên dịch thành công!");
                        lblBuildStatus.setText("✔ Build OK");
                        lblBuildStatus.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 11px;");
                    } else {
                        appendLog("❌ Biên dịch thất bại! Kiểm tra log ở trên.");
                        lblBuildStatus.setText("✕ Build FAILED");
                        lblBuildStatus.setStyle("-fx-text-fill: #D00000; -fx-font-size: 11px;");
                    }
                    btnRebuild.setDisable(false);
                    btnRebuild.setText("🔨   BIÊN DỊCH LẠI");
                });

            } catch (Exception ex) {
                Platform.runLater(() -> {
                    appendLog("❌ Lỗi biên dịch: " + ex.getMessage());
                    btnRebuild.setDisable(false);
                    btnRebuild.setText("🔨   BIÊN DỊCH LẠI");
                });
            }
        }).start();
    }

    private void startStatusChecker() {
        statusChecker = new Timeline(
                new KeyFrame(Duration.seconds(2), e -> pingServer()));
        statusChecker.setCycleCount(Timeline.INDEFINITE);
        statusChecker.play();
    }

    private void pingServer() {
        new Thread(() -> {
            boolean alive = isPortOpen("127.0.0.1", SERVER_PORT);
            Platform.runLater(() -> {
                if (alive != serverDetectedAlive) {
                    serverDetectedAlive = alive;
                    if (alive) {
                        statusDot.setFill(Color.web("#4ade80"));
                        lblServerStatus.setText("Server: Đang chạy  —  localhost:" + SERVER_PORT);
                        lblServerStatus.setStyle(
                                "-fx-text-fill: #4ade80; -fx-font-size: 12px; -fx-font-weight: bold;");
                        btnStartServer.setText("✔   SERVER ĐANG CHẠY");
                        appendLog("✅ Kết nối server thành công — cổng " + SERVER_PORT + " đang mở.");
                    } else {
                        statusDot.setFill(Color.web("#333"));
                        lblServerStatus.setText("Server: Chưa khởi động");
                        lblServerStatus.setStyle(
                                "-fx-text-fill: #555; -fx-font-size: 12px; -fx-font-weight: bold;");
                    }
                }
            });
        }).start();
    }

    private boolean isPortOpen(String host, int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), 300);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private List<String> buildMvnCommand(String... args) {
        List<String> cmd = new ArrayList<>();
        String mvn = findMaven();
        boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
        if (isWindows) {
            cmd.add("cmd.exe");
            cmd.add("/c");
            cmd.add(mvn);
        } else {
            cmd.add(mvn);
        }
        for (String a : args) cmd.add(a);
        return cmd;
    }

    private String findMaven() {
        boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");

        // 1. Thử mvn trong PATH (hoạt động nếu cài qua Homebrew trên Mac/Linux)
        try {
            String[] whichCmd = isWindows
                    ? new String[]{"cmd.exe", "/c", "where", "mvn"}
                    : new String[]{"sh", "-c", "which mvn"};
            Process p = new ProcessBuilder(whichCmd).start();
            if (p.waitFor() == 0) {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(p.getInputStream()))) {
                    String line = br.readLine();
                    if (line != null && !line.isBlank()) return line.trim();
                }
                return "mvn";
            }
        } catch (Exception ignored) {}

        // 2. Homebrew phổ biến trên Mac ARM (M1/M2/M3)
        String[] brewPaths = {
                "/opt/homebrew/bin/mvn",   // Mac ARM
                "/usr/local/bin/mvn"       // Mac Intel
        };
        for (String path : brewPaths) {
            if (new File(path).exists()) return path;
        }

        // 3. Maven wrapper trong .m2 (fallback cho Windows/IntelliJ)
        String home = System.getProperty("user.home", "");
        File m2Dists = new File(home, ".m2/wrapper/dists");
        if (m2Dists.isDirectory()) {
            for (File group : listDirs(m2Dists, "apache-maven-")) {
                for (File hash : listDirs(group, null)) {
                    for (File ver : listDirs(hash, "apache-maven-")) {
                        String mvnFile = isWindows ? "bin/mvn.cmd" : "bin/mvn";
                        File mvnCmd = new File(ver, mvnFile);
                        if (mvnCmd.exists()) return mvnCmd.getAbsolutePath();
                    }
                }
            }
        }

        return "mvn"; // fallback cuối
    }

    private File[] listDirs(File parent, String prefix) {
        File[] dirs = parent.listFiles(f ->
                f.isDirectory() && (prefix == null || f.getName().startsWith(prefix)));
        return dirs != null ? dirs : new File[0];
    }

    private File findFile(File dir, String name) {
        File[] files = dir.listFiles();
        if (files == null) return null;
        for (File f : files) {
            if (f.isFile() && f.getName().equals(name)) return f;
            if (f.isDirectory()) {
                File found = findFile(f, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private File projectDir() {

        File dir = new File(System.getProperty("user.dir", "."));

        File check = dir;
        for (int i = 0; i < 4; i++) {
            if (new File(check, "pom.xml").exists()) return check;
            File parent = check.getParentFile();
            if (parent == null) break;
            check = parent;
        }
        return dir;
    }

    private void appendLog(String msg) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        Platform.runLater(() -> {
            logArea.appendText("[" + time + "] " + msg + "\n");
            logArea.setScrollTop(Double.MAX_VALUE);
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}