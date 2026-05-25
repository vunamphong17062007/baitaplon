package com.uet.auction.client.controller;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

public class ProductController implements Initializable {
    private static final String SERVER_IP   = com.uet.auction.client.ServerConfig.IP;
    private static final int    SERVER_PORT = com.uet.auction.client.ServerConfig.PORT;

    // --- Các biến cơ bản ---
    @FXML
    private TextField txtName;
    @FXML
    private TextField txtStartPrice;
    @FXML
    private TextField txtDuration;
    @FXML
    private Label lblMessage;
    @FXML
    private javafx.scene.layout.VBox paneUploadImage;

    // --- Các biến mở rộng cho form thiết kế mới ---
    @FXML
    private TextArea txtDescription;
    @FXML
    private TextField txtCeilingPrice;
    @FXML
    private ComboBox<String> cbCategory;

    // --- Biến cho Bảng hiển thị ---
    @FXML
    private TableView<Product> tableProducts;

    // 1. CHUẨN BỊ KHUÔN MẪU ĐỂ NHÉT VÀO BẢNG
    public static class Product {
        private int id;
        private String name;
        private long price;
        private String time;

        public Product(int id, String name, long price, String time) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.time = time;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public long getPrice() {
            return price;
        }

        public String getTime() {
            return time;
        }
    }

    // 2. HÀM CHẠY NGAY KHI MỞ MÀN HÌNH QUẢN LÝ SẢN PHẨM
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Cài đặt các cột của bảng (Lấy theo thứ tự 0, 1, 2, 3 trong FXML)
        TableColumn<Product, Integer> colId = (TableColumn<Product, Integer>) tableProducts.getColumns().get(0);
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));

        TableColumn<Product, String> colName = (TableColumn<Product, String>) tableProducts.getColumns().get(1);
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<Product, Long> colPrice = (TableColumn<Product, Long>) tableProducts.getColumns().get(2);
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));

        TableColumn<Product, String> colTime = (TableColumn<Product, String>) tableProducts.getColumns().get(3);
        colTime.setCellValueFactory(new PropertyValueFactory<>("time"));
        MenuItem deleteMenu = new MenuItem("Xóa sản phẩm");

        // Gắn sự kiện khi bấm menu
        deleteMenu.setOnAction(event -> {
            Product selectedProduct = tableProducts.getSelectionModel().getSelectedItem();
            handleDeleteAction(selectedProduct);
        });

        // Tạo ContextMenu và thêm menu "Xóa" vào
        ContextMenu contextMenu = new ContextMenu(deleteMenu);

        // Gắn ContextMenu cho bảng TableView
        tableProducts.setContextMenu(contextMenu);
        // Nạp dữ liệu mẫu cho danh mục
        if (cbCategory != null) {
            cbCategory.setItems(FXCollections.observableArrayList(
                    "Đồng hồ & Trang sức", "Đồ điện tử", "Thời trang", "Khác"));
        }
        // Gắn sự kiện: Bất cứ khi nào bấm chuột vào cái hộp nét đứt, thì gọi hàm chọn
        // ảnh
        if (paneUploadImage != null) {
            paneUploadImage.setOnMouseClicked(event -> {
                handleUploadImageAction();
            });
        }
        loadMyProducts();
    }

    // 3. HÀM GỌI SOCKET ĐỂ LẤY DỮ LIỆU SẢN PHẨM CỦA TÔI
    private void loadMyProducts() {
        ObservableList<Product> list = FXCollections.observableArrayList();
        try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            // Xin dữ liệu từ Server
            out.println("GET_MY_ITEMS;" + UserSession.currentUser);
            String response = in.readLine();

            if (response != null && response.startsWith("SUCCESS;")) {
                String dataPart = response.substring(8); // Cắt bỏ chữ "SUCCESS;"
                if (!dataPart.isEmpty()) {
                    String[] items = dataPart.split("#"); // Tách từng sản phẩm
                    for (String itemStr : items) {
                        if (!itemStr.isEmpty()) {
                            String[] parts = itemStr.split("\\|"); // Tách từng thuộc tính
                            int id = Integer.parseInt(parts[0]);
                            String name = parts[1];
                            long price = Long.parseLong(parts[2]);

                            // Cắt bớt phần mili-giây của Datetime cho đẹp (nếu có)
                            String time = parts[3];
                            if (time.contains("."))
                                time = time.substring(0, time.indexOf("."));

                            list.add(new Product(id, name, price, time));
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Lỗi khi tải danh sách: " + e.getMessage());
        }

        // Đổ dữ liệu vào bảng
        tableProducts.setItems(list);
    }

    // 4. HÀM ĐĂNG BÁN SẢN PHẨM (Đã nâng cấp Đa hình)
    @FXML
    void handleAddProduct(ActionEvent event) {
        String name = txtName.getText().trim();
        String priceStr = txtStartPrice.getText().trim();
        String durationStr = txtDuration.getText().trim();

        // Lấy thêm dữ liệu từ các trường mới
        String categorySelection = cbCategory.getValue();
        String description = txtDescription.getText().trim();
        String ceilingPriceStr = txtCeilingPrice.getText().trim();

        if (name.isEmpty() || priceStr.isEmpty() || durationStr.isEmpty() || categorySelection == null) {
            lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
            lblMessage.setText("⚠ Vui lòng điền đủ thông tin và chọn Danh mục!");
            return;
        }

        try {
            long price = Long.parseLong(priceStr);
            int duration = Integer.parseInt(durationStr);
            String seller = UserSession.currentUser;
            String imageName = "NONE"; // Trong form này ảnh được up riêng sau, nên tạm để NONE

            // ---------------------------------------------------------
            // BƯỚC A: CHUYỂN ĐỔI DANH MỤC (TỪ TIẾNG VIỆT SANG MÃ CODE)
            // ---------------------------------------------------------
            String categoryCode = "GENERAL"; // Mặc định
            if (categorySelection.equals("Đồng hồ & Trang sức")) {
                categoryCode = "JEWELRY";
            } else if (categorySelection.equals("Đồ điện tử")) {
                categoryCode = "ELECTRONICS";
            } else if (categorySelection.equals("Thời trang")) {
                categoryCode = "FASHION";
            }

            // ---------------------------------------------------------
            // BƯỚC B: ĐÓNG GÓI CHI TIẾT ĐẶC THÙ (DÙNG DẤU | ĐỂ NGĂN CÁCH)
            // ---------------------------------------------------------
            // Nếu người dùng không nhập giá trần, mặc định là 0
            if (ceilingPriceStr.isEmpty())
                ceilingPriceStr = "0";

            // Ví dụ kết quả: "Hàng xách tay Mỹ nguyên seal|15000000"
            String specificDetails = description + "|" + ceilingPriceStr;

            // ---------------------------------------------------------
            // BƯỚC C: MỞ KẾT NỐI VÀ GỬI LỆNH 8 THÀNH PHẦN LÊN SERVER
            // ---------------------------------------------------------
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                // Gửi lệnh: ADD_PRODUCT ; Category ; Name ; Price ; Duration ; Seller ;
                // ImageName ; SpecificDetails
                String payload = "ADD_PRODUCT;" + categoryCode + ";" + name + ";" + price + ";" + duration + ";"
                        + seller + ";" + imageName + ";" + specificDetails;
                out.println(payload);

                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    lblMessage.setStyle("-fx-text-fill: #00A86B;");
                    lblMessage.setText("✔ Đăng bán thành công!");

                    // Xóa trắng form sau khi đăng
                    txtName.clear();
                    txtStartPrice.clear();
                    txtDuration.clear();
                    txtDescription.clear();
                    txtCeilingPrice.clear();
                    cbCategory.getSelectionModel().clearSelection();

                    // Tải lại bảng ngay lập tức!
                    loadMyProducts();

                } else {
                    lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                    lblMessage.setText("⚠ Lỗi: " + com.uet.auction.client.ServerConfig.payload(response));
                }
            }

        } catch (NumberFormatException e) {
            lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
            lblMessage.setText("⚠ Giá tiền và thời lượng phải là số!");
        } catch (Exception e) {
            lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
            lblMessage.setText("⚠ Lỗi kết nối đến máy chủ!");
        }
    }

    // --- HÀM XỬ LÝ KHI BẤM NÚT XÓA TRÊN MENU ---
    private void handleDeleteAction(Product selectedProduct) {
        if (selectedProduct == null)
            return;

        // 1. Hiện hộp thoại xác nhận
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xóa");
        alert.setHeaderText("Bạn có chắc chắn muốn xóa sản phẩm này?");
        alert.setContentText("Tên sản phẩm: " + selectedProduct.getName());

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            // 2. Gửi lệnh qua Socket
            try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                // Gửi: DELETE_ITEM;productId
                out.println("DELETE_ITEM;" + selectedProduct.getId());

                String response = in.readLine();
                if (response != null && response.startsWith("SUCCESS")) {
                    // Hiện thông báo thành công
                    Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                    successAlert.setTitle("Thành công");
                    successAlert.setHeaderText(null);
                    successAlert.setContentText(" ✔ Đã xóa sản phẩm thành công!");
                    successAlert.showAndWait();

                    // 3. Tải lại bảng ngay lập tức
                    loadMyProducts();
                } else {
                    lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                    lblMessage.setText("⚠ Lỗi: " + com.uet.auction.client.ServerConfig.payload(response));
                }
            } catch (Exception e) {
                lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                lblMessage.setText("⚠ Lỗi kết nối đến máy chủ!");
            }
        }
    }

    // --- HÀM XỬ LÝ UPLOAD ẢNH ---
    private void handleUploadImageAction() {
        // Kiểm tra xem người dùng đã chọn sản phẩm nào trong bảng chưa
        Product selectedProduct = tableProducts.getSelectionModel().getSelectedItem();
        if (selectedProduct == null) {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.WARNING);
            alert.setTitle("Nhắc nhở");
            alert.setHeaderText(null);
            alert.setContentText("⚠ Bạn phải bấm chọn một sản phẩm trong bảng bên trái trước khi up ảnh cho nó nhé!");
            alert.showAndWait();
            return;
        }

        // Mở cửa sổ chọn file của hệ điều hành
        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("Chọn ảnh cho " + selectedProduct.getName());
        // Lọc chỉ cho phép chọn file ảnh
        fileChooser.getExtensionFilters().addAll(
                new javafx.stage.FileChooser.ExtensionFilter("Ảnh (PNG, JPG)", "*.png", "*.jpg", "*.jpeg"));

        // Lấy ra cái "cửa sổ" hiện tại để hiển thị hộp thoại chọn file lên trên nó
        javafx.stage.Stage stage = (javafx.stage.Stage) paneUploadImage.getScene().getWindow();
        java.io.File selectedFile = fileChooser.showOpenDialog(stage);

        // Nếu người dùng có chọn file (không bấm Cancel)
        if (selectedFile != null) {
            try {
                // Đọc toàn bộ file ảnh thành mảng byte
                byte[] fileBytes = java.nio.file.Files.readAllBytes(selectedFile.toPath());
                // Bơm phép thuật Base64: Biến mảng byte thành chuỗi ký tự
                String fileContentBase64 = java.util.Base64.getEncoder().encodeToString(fileBytes);
                String fileName = selectedFile.getName(); // Lấy tên file gốc (ví dụ: avatar.jpg)

                // Mở Socket ném lên Server
                try (Socket socket = com.uet.auction.client.ServerConfig.connect();
                        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                    out.println("UPLOAD_IMAGE;" + selectedProduct.getId() + ";" + fileName + ";" + fileContentBase64);

                    String response = in.readLine();
                    if (response != null && response.startsWith("SUCCESS")) {
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                                javafx.scene.control.Alert.AlertType.INFORMATION);
                        alert.setTitle("Thành công");
                        alert.setHeaderText(null);
                        alert.setContentText("✔ Tải lên ảnh sản phẩm thành công!");
                        alert.showAndWait();
                    } else {
                        lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                        lblMessage.setText("⚠ Lỗi: " + com.uet.auction.client.ServerConfig.payload(response));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                lblMessage.setStyle("-fx-text-fill: #ff4d4d;");
                lblMessage.setText("⚠ Lỗi khi đọc file ảnh từ máy của bạn!");
            }
        }
    }
}