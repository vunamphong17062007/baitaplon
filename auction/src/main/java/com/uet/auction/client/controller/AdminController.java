package com.uet.auction.client.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class AdminController implements Initializable {

    // === ROOT ===
    @FXML private StackPane adminRootStackPane;

    // === PANELS ===
    @FXML private VBox panelOverview;
    @FXML private VBox panelAuctions;
    @FXML private VBox panelPayments;

    // === NAV BUTTONS ===
    @FXML private Button btnNavOverview;
    @FXML private Button btnNavUsers;
    @FXML private Button btnNavAuctions;
    @FXML private Button btnNavPayments;

    // === OVERVIEW PANEL ===
    @FXML private VBox vboxUserList;
    @FXML private Label lblStatUsers;
    @FXML private Label lblStatRevenue;
    @FXML private Label lblStatPending;

    // === USER DETAIL RIGHT PANEL ===
    @FXML private Label lblDetailId;
    @FXML private Label lblDetailUsername;
    @FXML private Label lblDetailEmail;
    @FXML private Label lblDetailRole;
    @FXML private Label lblDetailBalance;

    // === AUCTIONS PANEL ===
    @FXML private Label lblCatVehicle;
    @FXML private Label lblCatElectronics;
    @FXML private Label lblCatArt;
    @FXML private Label lblCatAntique;
    @FXML private Label lblCatOther;
    @FXML private VBox vboxCategoryList;
    @FXML private Button btnCatAll;
    @FXML private Button btnCatVehicle;
    @FXML private Button btnCatElec;
    @FXML private Button btnCatArt;
    @FXML private Button btnCatAntique;

    // === PAYMENTS PANEL ===
    @FXML private VBox vboxDepositRequests;
    @FXML private VBox vboxWithdrawRequests;
    @FXML private Label lblPendingDepositCount;
    @FXML private Label lblPendingWithdrawCount;

    private final String SERVER_IP = "192.168.1.7";
    private final int SERVER_PORT = 8080;
    private String lastUserData = "";
    private String selectedUsername = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (panelAuctions != null) { panelAuctions.setVisible(false); panelAuctions.setManaged(false); }
        if (panelPayments != null) { panelPayments.setVisible(false); panelPayments.setManaged(false); }

        System.out.println("Giao diện Quản trị viên (Admin) đã tải thành công!");
        loadAllUsers();

        Timeline autoRefresh = new Timeline(new KeyFrame(Duration.seconds(3), event -> loadAllUsers()));
        autoRefresh.setCycleCount(Timeline.INDEFINITE);
        autoRefresh.play();
    }

    // ==========================================
    // PANEL NAVIGATION
    // ==========================================
    @FXML void handleNavOverview(ActionEvent event) {
        showPanel(panelOverview);
        setNavActive(btnNavOverview);
    }

    @FXML void handleNavUsers(ActionEvent event) {
        showPanel(panelOverview);
        setNavActive(btnNavUsers);
    }

    @FXML void handleNavAuctions(ActionEvent event) {
        showPanel(panelAuctions);
        setNavActive(btnNavAuctions);
        loadCategoryData("");
    }

    @FXML void handleNavPayments(ActionEvent event) {
        showPanel(panelPayments);
        setNavActive(btnNavPayments);
        loadPendingRequests();
    }

    private void showPanel(VBox active) {
        for (VBox p : new VBox[]{panelOverview, panelAuctions, panelPayments}) {
            if (p == null) continue;
            p.setVisible(p == active);
            p.setManaged(p == active);
        }
    }

    private void setNavActive(Button active) {
        for (Button b : new Button[]{btnNavOverview, btnNavUsers, btnNavAuctions, btnNavPayments}) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add(b == active ? "neo-btn-red" : "neo-btn-dark");
        }
    }

    // ==========================================
    // LOAD USERS (OVERVIEW)
    // ==========================================
    private void loadAllUsers() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_USERS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String dataStr = response.substring(8);
                    if (dataStr.equals(lastUserData)) return;
                    lastUserData = dataStr;

                    Platform.runLater(() -> {
                        if (vboxUserList == null) return;
                        if (vboxUserList.getChildren().size() > 1) {
                            vboxUserList.getChildren().remove(1, vboxUserList.getChildren().size());
                        }
                        String[] users = dataStr.split(";");
                        int userCount = 0, pendingCount = 0;
                        for (String u : users) {
                            String[] info = u.split(",");
                            if (info.length >= 9) {
                                userCount++;
                                if (!info[6].equals("0")) pendingCount++;
                                if (!info[8].equals("0")) pendingCount++;
                                HBox row = createRow(info[0], info[1], info[2], info[3], info[4],
                                        info[5], info[6], info[7], info[8]);
                                vboxUserList.getChildren().add(row);
                            }
                        }
                        if (lblStatUsers != null) lblStatUsers.setText(String.valueOf(userCount));
                        if (lblStatPending != null) lblStatPending.setText(String.valueOf(pendingCount));
                    });
                } else {
                    System.out.println("Lỗi khi tải danh sách người dùng: " + response);
                }
            } catch (Exception e) {
                System.out.println("❌ Lỗi luồng ngầm Admin: " + e.getMessage());
            }
        }).start();
    }

    private HBox createRow(String id, String username, String email, String role, String balance,
                           String depAmt, String depId, String witAmt, String witId) {
        HBox row = new HBox(10);
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 15px 20px;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + id);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        Label lblName = new Label(username);
        lblName.setPrefWidth(150);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblEmail = new Label(email);
        lblEmail.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblEmail, Priority.ALWAYS);
        lblEmail.setStyle("-fx-text-fill: #aaa;");

        Label lblRole = new Label(role);
        lblRole.setPrefWidth(100);
        lblRole.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold;");

        HBox actionBox = new HBox(8);
        actionBox.setAlignment(Pos.CENTER_RIGHT);
        actionBox.setPrefWidth(350);

        Button btnView = new Button("XEM");
        btnView.setStyle("-fx-background-color: white; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-padding: 5 10; -fx-cursor: hand;");
        btnView.setOnAction(e -> showUserDetails(id, username, email, role, balance));

        Button btnDelete = new Button("XÓA");
        btnDelete.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-padding: 5 10; -fx-cursor: hand;");
        btnDelete.setOnAction(e -> handleDeleteUser(username));

        if (!depId.equals("0")) {
            Button btnApproveDep = new Button("NẠP(+" + depAmt + ")");
            btnApproveDep.setStyle("-fx-background-color: #4ade80; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnApproveDep.setOnAction(e -> handleProcessFinance("PROCESS_DEPOSIT", depId, "APPROVE",
                    "Cộng " + depAmt + " cho " + username));

            Button btnRejectDep = new Button("HỦY NẠP");
            btnRejectDep.setStyle("-fx-background-color: #ffb703; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnRejectDep.setOnAction(e -> handleProcessFinance("PROCESS_DEPOSIT", depId, "REJECT",
                    "Từ chối nạp tiền cho " + username));
            actionBox.getChildren().addAll(btnApproveDep, btnRejectDep);
        }

        if (!witId.equals("0")) {
            Button btnApproveWit = new Button("RÚT(-" + witAmt + ")");
            btnApproveWit.setStyle("-fx-background-color: #00b4d8; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnApproveWit.setOnAction(e -> handleProcessFinance("PROCESS_WITHDRAW", witId, "APPROVE",
                    "Xác nhận chuyển " + witAmt + " ra ngoài cho " + username));

            Button btnRejectWit = new Button("HỦY RÚT");
            btnRejectWit.setStyle("-fx-background-color: #ff4d4d; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 9px;");
            btnRejectWit.setOnAction(e -> handleProcessFinance("PROCESS_WITHDRAW", witId, "REJECT",
                    "Từ chối rút (hoàn tiền) cho " + username));
            actionBox.getChildren().addAll(btnApproveWit, btnRejectWit);
        }

        actionBox.getChildren().addAll(btnView, btnDelete);
        row.getChildren().addAll(lblId, lblName, lblEmail, lblRole, actionBox);
        return row;
    }

    private void showUserDetails(String id, String username, String email, String role, String balance) {
        selectedUsername = username;
        if (lblDetailId != null) lblDetailId.setText("#" + id);
        if (lblDetailUsername != null) lblDetailUsername.setText(username.toUpperCase());
        if (lblDetailEmail != null) lblDetailEmail.setText(email);
        if (lblDetailRole != null) lblDetailRole.setText(role);
        if (lblDetailBalance != null) {
            try {
                long bal = Long.parseLong(balance.trim());
                lblDetailBalance.setText(String.format("%,d VNĐ", bal));
            } catch (Exception e) {
                lblDetailBalance.setText(balance + " VNĐ");
            }
        }
    }

    // ==========================================
    // CATEGORY DATA (AUCTIONS PANEL)
    // ==========================================
    @FXML void handleFilterCatAll(ActionEvent event) {
        setCatNavActive(btnCatAll);
        loadCategoryData("");
    }

    @FXML void handleFilterCatVehicle(ActionEvent event) {
        setCatNavActive(btnCatVehicle);
        loadCategoryData("VEHICLE");
    }

    @FXML void handleFilterCatElec(ActionEvent event) {
        setCatNavActive(btnCatElec);
        loadCategoryData("ELECTRONICS");
    }

    @FXML void handleFilterCatArt(ActionEvent event) {
        setCatNavActive(btnCatArt);
        loadCategoryData("FINE_ART");
    }

    @FXML void handleFilterCatAntique(ActionEvent event) {
        setCatNavActive(btnCatAntique);
        loadCategoryData("ANTIQUE");
    }

    private void setCatNavActive(Button active) {
        for (Button b : new Button[]{btnCatAll, btnCatVehicle, btnCatElec, btnCatArt, btnCatAntique}) {
            if (b == null) continue;
            b.getStyleClass().removeAll("neo-btn-red", "neo-btn-dark");
            b.getStyleClass().add(b == active ? "neo-btn-red" : "neo-btn-dark");
        }
    }

    private void loadCategoryData(String filterCat) {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_AUCTIONS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String data = response.length() > 8 ? response.substring(8) : "";
                    Platform.runLater(() -> {
                        if (vboxCategoryList == null) return;
                        vboxCategoryList.getChildren().clear();
                        int vehicle = 0, electronics = 0, art = 0, antique = 0, other = 0;

                        if (!data.isEmpty()) {
                            String[] items = data.split(";", -1);
                            for (String item : items) {
                                if (item.trim().isEmpty()) continue;
                                String[] p = item.split("#", -1);
                                if (p.length < 6) continue;
                                String cat = p[5].toUpperCase();
                                switch (cat) {
                                    case "VEHICLE": vehicle++; break;
                                    case "ELECTRONICS": electronics++; break;
                                    case "FINE_ART": art++; break;
                                    case "ANTIQUE": antique++; break;
                                    default: other++; break;
                                }
                                boolean matches = filterCat.isEmpty() || cat.equals(filterCat.toUpperCase());
                                if (matches) {
                                    String price = p.length > 2 ? p[2] : "0";
                                    HBox row = createProductRow(p[0], p[1], p[5], price);
                                    vboxCategoryList.getChildren().add(row);
                                }
                            }
                        }
                        if (lblCatVehicle != null) lblCatVehicle.setText(vehicle + " phiên");
                        if (lblCatElectronics != null) lblCatElectronics.setText(electronics + " phiên");
                        if (lblCatArt != null) lblCatArt.setText(art + " phiên");
                        if (lblCatAntique != null) lblCatAntique.setText(antique + " phiên");
                        if (lblCatOther != null) lblCatOther.setText(other + " phiên");
                    });
                }
            } catch (Exception e) {
                System.out.println("❌ Lỗi tải danh mục: " + e.getMessage());
            }
        }).start();
    }

    private HBox createProductRow(String id, String name, String category, String price) {
        HBox row = new HBox();
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + id);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        Label lblName = new Label(name);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblCat = new Label(category);
        lblCat.setPrefWidth(100);
        lblCat.setStyle("-fx-text-fill: #b8b6d0; -fx-font-size: 11px;");

        Label lblPrice = new Label(formatPrice(price));
        lblPrice.setPrefWidth(120);
        lblPrice.setAlignment(Pos.CENTER_RIGHT);
        lblPrice.setStyle("-fx-text-fill: #ffd700; -fx-font-weight: 900;");

        Label lblStatus = new Label("ĐANG CHẠY");
        lblStatus.setPrefWidth(90);
        lblStatus.setAlignment(Pos.CENTER);
        lblStatus.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold; -fx-font-size: 10px;");

        row.getChildren().addAll(lblId, lblName, lblCat, lblPrice, lblStatus);
        return row;
    }

    // ==========================================
    // PENDING REQUESTS (PAYMENTS PANEL)
    // ==========================================
    private void loadPendingRequests() {
        new Thread(() -> {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("GET_ALL_USERS");
                String response = in.readLine();

                if (response != null && response.startsWith("SUCCESS;")) {
                    String dataStr = response.substring(8);
                    Platform.runLater(() -> {
                        if (vboxDepositRequests != null) vboxDepositRequests.getChildren().clear();
                        if (vboxWithdrawRequests != null) vboxWithdrawRequests.getChildren().clear();
                        int depCount = 0, witCount = 0;

                        String[] users = dataStr.split(";");
                        for (String u : users) {
                            String[] info = u.split(",");
                            if (info.length >= 9) {
                                String username = info[1];
                                String depAmt = info[5], depId = info[6];
                                String witAmt = info[7], witId = info[8];

                                if (!depId.equals("0") && vboxDepositRequests != null) {
                                    depCount++;
                                    vboxDepositRequests.getChildren().add(
                                            createRequestRow(depId, username, depAmt, "DEPOSIT"));
                                }
                                if (!witId.equals("0") && vboxWithdrawRequests != null) {
                                    witCount++;
                                    vboxWithdrawRequests.getChildren().add(
                                            createRequestRow(witId, username, witAmt, "WITHDRAW"));
                                }
                            }
                        }
                        if (lblPendingDepositCount != null) lblPendingDepositCount.setText("(" + depCount + ")");
                        if (lblPendingWithdrawCount != null) lblPendingWithdrawCount.setText("(" + witCount + ")");
                    });
                }
            } catch (Exception e) {
                System.out.println("❌ Lỗi tải yêu cầu thanh toán: " + e.getMessage());
            }
        }).start();
    }

    private HBox createRequestRow(String reqId, String username, String amount, String type) {
        HBox row = new HBox();
        row.setStyle("-fx-background-color: #1a1a2e; -fx-border-color: #333; -fx-border-width: 0 0 1px 0; -fx-padding: 12px 15px;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label lblId = new Label("#" + reqId);
        lblId.setPrefWidth(50);
        lblId.setStyle("-fx-text-fill: #D00000; -fx-font-weight: bold;");

        Label lblName = new Label(username);
        lblName.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lblName, Priority.ALWAYS);
        lblName.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Label lblAmt = new Label(formatPrice(amount));
        lblAmt.setPrefWidth(120);
        lblAmt.setAlignment(Pos.CENTER_RIGHT);
        lblAmt.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: 900;");

        HBox actions = new HBox(8);
        actions.setPrefWidth(150);
        actions.setAlignment(Pos.CENTER);
        String endpoint = type.equals("DEPOSIT") ? "PROCESS_DEPOSIT" : "PROCESS_WITHDRAW";

        Button btnApprove = new Button("DUYỆT");
        btnApprove.setStyle("-fx-background-color: #4ade80; -fx-text-fill: black; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand;");
        btnApprove.setOnAction(e -> {
            handleProcessFinance(endpoint, reqId, "APPROVE", "Duyệt " + amount + " cho " + username);
            loadPendingRequests();
        });

        Button btnReject = new Button("TỪ CHỐI");
        btnReject.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 10px; -fx-cursor: hand;");
        btnReject.setOnAction(e -> {
            handleProcessFinance(endpoint, reqId, "REJECT", "Từ chối " + amount + " của " + username);
            loadPendingRequests();
        });

        actions.getChildren().addAll(btnApprove, btnReject);
        row.getChildren().addAll(lblId, lblName, lblAmt, actions);
        return row;
    }

    // ==========================================
    // DELETE USER
    // ==========================================
    @FXML void handleDeleteSelectedUser(ActionEvent event) {
        if (selectedUsername.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Nhấn nút XEM ở danh sách để chọn người dùng trước!");
            return;
        }
        handleDeleteUser(selectedUsername);
    }

    private void handleDeleteUser(String username) {
        if (username.equals(UserSession.currentUser)) {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Bạn không thể tự xóa tài khoản của chính mình!");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Bạn có chắc chắn muốn xóa tài khoản: " + username + "?");
        confirm.setContentText("Dữ liệu về người dùng này sẽ bị xóa vĩnh viễn khỏi hệ thống!");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println("DELETE_USER;" + username);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa tài khoản: " + username);
                    selectedUsername = "";
                    lastUserData = "";
                    loadAllUsers();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Lỗi", "Server từ chối lệnh xóa!");
                }
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Lỗi kết nối", "Không thể liên lạc với máy chủ.");
            }
        }
    }

    // ==========================================
    // FINANCE PROCESSING
    // ==========================================
    private void handleProcessFinance(String endpoint, String reqId, String action, String message) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận Giao dịch");
        confirm.setHeaderText(message + "?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                out.println(endpoint + ";" + reqId + ";" + action);
                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    lastUserData = "";
                    loadAllUsers();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // ==========================================
    // AUCTION RESULT OVERLAY
    // ==========================================
    public void showAuctionResult(boolean success, String productName, long price, String extra) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/AuctionResultPopup.fxml"));
            VBox popupRoot = loader.load();

            Label lblIcon        = (Label)  popupRoot.lookup("#lblIcon");
            Label lblResultTag   = (Label)  popupRoot.lookup("#lblResultTag");
            Label lblResultTitle = (Label)  popupRoot.lookup("#lblResultTitle");
            Label lblResultSub   = (Label)  popupRoot.lookup("#lblResultSubtitle");
            Label lblResultProd  = (Label)  popupRoot.lookup("#lblResultProduct");
            Label lblResultPrice = (Label)  popupRoot.lookup("#lblResultPrice");
            Label lblResultExtra = (Label)  popupRoot.lookup("#lblResultExtra");
            VBox  headerBar      = (VBox)   popupRoot.lookup("#headerBar");
            Button btnClose      = (Button) popupRoot.lookup("#btnResultClose");
            Region bottomBar     = (Region) popupRoot.lookup("#bottomBar");

            if (!success) {
                if (headerBar != null) headerBar.setStyle(
                        "-fx-background-color: #2d0505; -fx-border-color: black; -fx-border-width: 0 0 3px 0; -fx-padding: 30px;");
                if (lblIcon != null) lblIcon.setText("❌");
                if (lblResultTag != null) {
                    lblResultTag.setText("THẤT BẠI");
                    lblResultTag.setStyle("-fx-background-color: #D00000; -fx-text-fill: white; -fx-font-weight: 900; -fx-font-size: 11px; -fx-padding: 4px 14px;");
                }
                if (lblResultTitle != null) {
                    lblResultTitle.setText("ĐÃ KẾT THÚC");
                    lblResultTitle.setStyle("-fx-text-fill: #D00000; -fx-font-size: 42px; -fx-font-weight: 900;");
                }
                if (lblResultSub != null) lblResultSub.setText("PHIÊN ĐẤU GIÁ ĐÃ ĐÓNG MÀ KHÔNG CÓ NGƯỜI THẮNG");
                if (bottomBar != null) bottomBar.setStyle(
                        "-fx-background-color: linear-gradient(to right, black, #D00000, black);");
            }

            if (lblResultProd != null) lblResultProd.setText(productName);
            if (lblResultPrice != null) lblResultPrice.setText(String.format("%,d VNĐ", price));
            if (lblResultExtra != null) lblResultExtra.setText(extra);

            StackPane dimmer = new StackPane(popupRoot);
            dimmer.setStyle("-fx-background-color: rgba(0,0,0,0.8);");
            if (btnClose != null) btnClose.setOnAction(e -> {
                if (adminRootStackPane != null) adminRootStackPane.getChildren().remove(dimmer);
            });
            if (adminRootStackPane != null) adminRootStackPane.getChildren().add(dimmer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==========================================
    // LOGOUT
    // ==========================================
    @FXML void handleLogout(ActionEvent event) {
        try {
            UserSession.currentUser = "";
            UserSession.role = "";
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/uet/auction/client/view/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("BIDDINGXXX - Đăng nhập hệ thống");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==========================================
    // UTILITIES
    // ==========================================
    private String formatPrice(String priceStr) {
        try {
            long price = Long.parseLong(priceStr.trim());
            return String.format("%,d đ", price);
        } catch (Exception e) {
            return priceStr + " đ";
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(content);
            alert.showAndWait();
        });
    }
}
