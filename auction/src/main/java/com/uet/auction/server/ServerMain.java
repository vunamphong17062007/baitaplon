package com.uet.auction.server;
import com.uet.auction.server.model.Product;
import com.uet.auction.server.model.Vehicle;
import com.uet.auction.server.model.FineArt;
import com.uet.auction.server.model.Electronics;
import com.uet.auction.server.model.Antique;
import com.uet.auction.server.model.GeneralProduct;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.uet.auction.server.dao.UserDAO;
import com.uet.auction.server.dao.ProductDAO;
import com.uet.auction.server.dao.ChatDAO;
import com.uet.auction.server.model.User;

public class ServerMain {
    public static void main(String[] args) {
        int port = 8080;
        UserDAO userDAO = new UserDAO();
        ProductDAO productDAO = new ProductDAO();
        ChatDAO chatDAO = new ChatDAO();

        new Thread(() -> {
            while (true) {
                try {
                    userDAO.settleExpiredAuctions();
                    Thread.sleep(10000);
                } catch (Exception e) { e.printStackTrace(); }
            }
        }).start();

        // Thread pool: tối đa 200 thread xử lý request đồng thời thay vì tạo mới mỗi lần
        ExecutorService pool = Executors.newFixedThreadPool(200);

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("=== SERVER ĐẤU GIÁ ĐANG CHẠY TẠI PORT " + port + " ===");
            System.out.println("=== THREAD POOL: 200 threads ===");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                pool.submit(() -> {
                    try {
                        BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                        PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);

                        String request = in.readLine();
                        if (request != null) {
                            System.out.println("=> [SERVER ĐÃ NHẬN LỆNH]: " + request);

                    if (request.startsWith("LOGIN")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            User loggedInUser = userDAO.login(parts[1], parts[2]);
                            if (loggedInUser != null) out.println("SUCCESS;" + loggedInUser.getRole());
                            else out.println("FAIL;Sai tài khoản hoặc mật khẩu");
                        }
                    }
                    else if (request.startsWith("REGISTER")) {
                        String[] parts = request.split(";");
                        if (parts.length == 4) {
                            boolean isSuccess = userDAO.register(parts[1], parts[2], parts[3]);
                            if (isSuccess) out.println("SUCCESS;Đăng ký thành công");
                            else out.println("FAIL;Tài khoản đã tồn tại");
                        }
                    }

                    else if (request.startsWith("ADD_PRODUCT")) {
                        String[] parts = request.split(";");
                        if (parts.length >= 8) {
                            String category = parts[1];
                            String name = parts[2];
                            long price = Long.parseLong(parts[3]);
                            int duration = Integer.parseInt(parts[4]);
                            String seller = parts[5];
                            String imageName = parts[6];
                            String specificDetails = parts[7];

                            String realRole = userDAO.getUserRole(seller);
                            if (realRole.equals("SELLER") || realRole.equals("ADMIN")) {

                                Product newProduct = null;

                                String[] details = specificDetails.split("\\|", -1);
                                String d0 = details.length > 0 ? details[0].trim() : "";
                                String d1 = details.length > 1 ? details[1].trim() : "";

                                try {
                                    if (category.equals("VEHICLE")) {
                                        int mileage = d1.isEmpty() ? 0 : Integer.parseInt(d1);
                                        newProduct = new Vehicle(name, price, null, seller, d0, mileage);
                                    }
                                    else if (category.equals("ART")) {
                                        int year = d1.isEmpty() ? 0 : Integer.parseInt(d1);
                                        newProduct = new FineArt(name, price, null, seller, d0, year);
                                    }
                                    else if (category.equals("ELECTRONICS")) {
                                        int warranty = d1.isEmpty() ? 0 : Integer.parseInt(d1);
                                        newProduct = new Electronics(name, price, null, seller, d0, warranty);
                                    }
                                    else if (category.equals("ANTIQUE")) {
                                        newProduct = new Antique(name, price, null, seller, d0, d1);
                                    }
                                    else if (category.equals("GENERAL")) {
                                        newProduct = new GeneralProduct(name, price, null, seller, d0, d1);
                                    }
                                } catch (NumberFormatException e) {
                                    out.println("FAIL;Thông tin số (số km, năm, tháng bảo hành) phải là số nguyên!");
                                    return;
                                }

                                if (newProduct != null) {
                                    String result = productDAO.addProduct(newProduct, duration, imageName);
                                    out.println(result);
                                } else {
                                    out.println("FAIL;Danh mục '" + category + "' không hợp lệ!");
                                }

                            } else {
                                out.println("FAIL;Chỉ tài khoản người bán mới được đăng sản phẩm!");
                            }
                        }
                    }
                    else if (request.startsWith("GET_ALL_USERS")) {
                        out.println("SUCCESS;" + userDAO.getAllUsers());
                    }
                    else if (request.startsWith("SEND_MESSAGE")) {
                        String[] p = request.split(";", 3);
                        if (p.length == 3) {
                            boolean ok = chatDAO.sendMessage(p[1].trim(), "ADMIN", p[2].trim());
                            out.println(ok ? "SUCCESS;Đã gửi!" : "FAIL;Lỗi gửi tin.");
                        }
                    }
                    else if (request.startsWith("GET_MESSAGES")) {
                        String[] p = request.split(";");
                        if (p.length == 2) out.println("SUCCESS;" + chatDAO.getMessagesForUser(p[1].trim()));
                    }
                    else if (request.startsWith("GET_CHAT_USERS")) {
                        out.println("SUCCESS;" + chatDAO.getChatUserList());
                    }
                    else if (request.startsWith("SEND_ADMIN_REPLY")) {
                        String[] p = request.split(";", 3);
                        if (p.length == 3) {
                            boolean ok = chatDAO.sendMessage("ADMIN", p[1].trim(), p[2].trim());
                            out.println(ok ? "SUCCESS;Đã gửi!" : "FAIL;Lỗi gửi tin.");
                        }
                    }
                    else if (request.startsWith("GET_PUBLIC_PROFILE")) {

                        String[] p = request.split(";");
                        if (p.length >= 3) {
                            String result = userDAO.getPublicProfile(p[1].trim(), p[2].trim());

                            String targetRole = userDAO.getUserRole(p[1].trim());
                            String activity = productDAO.getPublicActivity(p[1].trim(), targetRole, p[2].trim());
                            out.println("SUCCESS;" + result + "§" + activity);
                        }
                    }
                    else if (request.startsWith("GET_PROFILE")) {
                        String[] p = request.split(";");
                        if (p.length == 2) out.println("SUCCESS;" + userDAO.getProfile(p[1].trim()));
                    }
                    else if (request.startsWith("UPDATE_PROFILE")) {
                        String[] p = request.split(";", 5);
                        if (p.length == 5) {
                            boolean ok = userDAO.updateProfile(p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim());
                            out.println(ok ? "SUCCESS;Đã cập nhật thông tin!" : "FAIL;Lỗi cập nhật.");
                        }
                    }
                    else if (request.startsWith("UPLOAD_AVATAR")) {
                        String[] p = request.split(";", 3);
                        if (p.length == 3) {
                            boolean ok = userDAO.saveAvatar(p[1].trim(), p[2].trim());
                            out.println(ok ? "SUCCESS;Đã cập nhật ảnh đại diện!" : "FAIL;Lỗi lưu ảnh.");
                        }
                    }
                    else if (request.startsWith("GET_AVATAR")) {
                        String[] p = request.split(";");
                        if (p.length == 2) {
                            String b64 = userDAO.getAvatarBase64(p[1].trim());
                            out.println(b64.isEmpty() ? "FAIL;Chưa có ảnh đại diện" : "SUCCESS;" + b64);
                        }
                    }
                    else if (request.startsWith("GET_USER_STATS")) {
                        String[] p = request.split(";");
                        if (p.length == 2) out.println("SUCCESS;" + userDAO.getUserStats(p[1].trim()));
                    }
                    else if (request.startsWith("GET_SYSTEM_REVENUE")) {
                        out.println("SUCCESS;" + userDAO.getSystemRevenue());
                    }
                    else if (request.startsWith("DELETE_USER")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            if (userDAO.deleteUser(parts[1])) out.println("SUCCESS;Đã xóa tài khoản");
                            else out.println("FAIL;Không thể xóa tài khoản này!");
                        }
                    }

                    else if (request.startsWith("PLACE_BID")) {
                        System.out.println("📦 Dữ liệu Đặt giá thô: [" + request + "]");
                        String[] parts = request.split(";");

                        if (parts.length >= 4) {
                            try {

                                int productId = Integer.parseInt(parts[1].trim());
                                String bidderUsername = parts[2].trim();

                                String rawPrice = parts[3].replaceAll("[^0-9]", "");
                                long bidAmount = Long.parseLong(rawPrice);

                                String result = productDAO.placeBid(productId, bidderUsername, bidAmount);
                                out.println(result);

                            } catch (NumberFormatException e) {
                                out.println("FAIL;Lỗi định dạng số. Dữ liệu thực tế Server nhận được là: " + parts[3]);
                            }
                        } else {
                            out.println("FAIL;Thiếu tham số đặt giá! Số lượng tham số gửi lên: " + parts.length);
                        }
                    }

                    else if (request.startsWith("GET_MY_PRODUCTS")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) out.println("SUCCESS;" + productDAO.getMyProducts(parts[1]));
                    }
                    else if (request.startsWith("GET_ALL_AUCTIONS")) {
                        out.println("SUCCESS;" + productDAO.getAllActiveProducts());
                    }
                    else if (request.startsWith("GET_PENDING_PRODUCTS")) {
                        out.println("SUCCESS;" + productDAO.getPendingProducts());
                    }
                    else if (request.startsWith("GET_ENDING_PRODUCTS")) {
                        out.println("SUCCESS;" + productDAO.getEndingRequestedProducts());
                    }
                    else if (request.startsWith("REQUEST_END_AUCTION")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            boolean ok = productDAO.requestEndAuction(Integer.parseInt(parts[1].trim()), parts[2].trim());
                            out.println(ok ? "SUCCESS;Yêu cầu kết thúc đã gửi tới Admin!" : "FAIL;Không thể gửi yêu cầu.");
                        }
                    }
                    else if (request.startsWith("APPROVE_END_AUCTION")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            boolean ok = productDAO.approveEndAuction(Integer.parseInt(parts[1].trim()));
                            out.println(ok ? "SUCCESS;Đã kết thúc phiên và thanh toán!" : "FAIL;Lỗi khi xử lý.");
                        }
                    }
                    else if (request.startsWith("REJECT_END_REQUEST")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            boolean ok = productDAO.rejectEndRequest(Integer.parseInt(parts[1].trim()));
                            out.println(ok ? "SUCCESS;Đã từ chối, phiên tiếp tục." : "FAIL;Lỗi khi xử lý.");
                        }
                    }
                    else if (request.startsWith("REVIEW_PRODUCT")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            boolean approve = parts[2].equals("APPROVE");
                            if (productDAO.reviewProduct(Integer.parseInt(parts[1].trim()), approve))
                                out.println("SUCCESS;" + (approve ? "Đã duyệt sản phẩm!" : "Đã từ chối sản phẩm!"));
                            else out.println("FAIL;Không thể xử lý yêu cầu.");
                        }
                    }

                    else if (request.startsWith("DELETE_PRODUCT")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            if (productDAO.deleteProduct(Integer.parseInt(parts[1]))) out.println("SUCCESS;Xóa thành công");
                            else out.println("FAIL;Lỗi khi xóa");
                        }
                    }
                    else if (request.startsWith("UPLOAD_IMAGE")) {
                        String[] parts = request.split(";");
                        if (parts.length == 4) {
                            try {
                                int productId = Integer.parseInt(parts[1]);
                                String fileName = parts[2];
                                String fileContentBase64 = parts[3];

                                java.nio.file.Path uploadDir = java.nio.file.Paths.get("uploads");
                                if (!java.nio.file.Files.exists(uploadDir)) java.nio.file.Files.createDirectories(uploadDir);

                                byte[] fileBytes = java.util.Base64.getDecoder().decode(fileContentBase64);
                                String newFileName = productId + "_" + fileName;
                                java.nio.file.Path filePath = uploadDir.resolve(newFileName);
                                java.nio.file.Files.write(filePath, fileBytes);

                                if (productDAO.updateImage(productId, "uploads/" + newFileName)) out.println("SUCCESS;Tải lên thành công!");
                                else out.println("FAIL;Lỗi lưu đường dẫn vào database.");

                            } catch (Exception e) { out.println("FAIL;Lỗi hệ thống khi lưu ảnh"); }
                        }
                    }
                    else if (request.startsWith("GET_BALANCE")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) out.println("SUCCESS;" + userDAO.getBalance(parts[1]));
                    }
                    else if (request.startsWith("REQUEST_DEPOSIT")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            if (userDAO.requestDeposit(parts[1], Long.parseLong(parts[2]))) out.println("SUCCESS;Yêu cầu nạp tiền đã được gửi!");
                            else out.println("FAIL;Lỗi hệ thống.");
                        }
                    }
                    else if (request.startsWith("GET_PENDING_DEPOSITS")) {
                        out.println("SUCCESS;" + userDAO.getPendingDeposits());
                    }
                    else if (request.startsWith("PROCESS_DEPOSIT")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            if (userDAO.processDeposit(Integer.parseInt(parts[1]), parts[2].equals("APPROVE"))) out.println("SUCCESS;Đã xử lý đơn nạp!");
                            else out.println("FAIL;Lỗi khi xử lý.");
                        }
                    }
                    else if (request.startsWith("REQUEST_WITHDRAW")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) out.println(userDAO.requestWithdraw(parts[1], Long.parseLong(parts[2])));
                    }
                    else if (request.startsWith("PROCESS_WITHDRAW")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            if (userDAO.processWithdraw(Integer.parseInt(parts[1]), parts[2].equals("APPROVE"))) out.println("SUCCESS;Đã xử lý đơn rút!");
                            else out.println("FAIL;Lỗi khi xử lý.");
                        }
                    }
                    else if (request.startsWith("GET_BID_HISTORY")) {
                            String[] p = request.split(";");
                            if (p.length >= 2) {
                                String history = productDAO.getBidHistory(Integer.parseInt(p[1]));
                                out.println("SUCCESS;" + history);
                            }
                        }

                    else if (request.startsWith("GET_SELLER_HISTORY")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            out.println("SUCCESS;" + productDAO.getSellerHistory(parts[1]));
                        }
                    }
                    else if (request.startsWith("GET_PRODUCT_DETAIL")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            out.println(productDAO.getProductDetail(Integer.parseInt(parts[1].trim())));
                        }
                    }
                    else if (request.startsWith("GET_PARTICIPATED_AUCTIONS")) {
                        String[] parts = request.split(";");
                        if (parts.length >= 2) {
                            String username = parts[1];
                            String historyData = productDAO.getParticipatedAuctions(username);
                            out.println("SUCCESS;" + historyData);
                        } else {
                            out.println("FAIL;Thiếu dữ liệu user");
                        }
                    }

                    // ── Auto-bid ──────────────────────────────────────────────
                    else if (request.startsWith("SET_AUTO_BID")) {
                        String[] p = request.split(";");
                        if (p.length == 5) {
                            out.println(productDAO.setAutoBid(
                                    Integer.parseInt(p[1].trim()), p[2].trim(),
                                    Long.parseLong(p[3].trim()), Long.parseLong(p[4].trim())));
                        } else out.println("FAIL;Thiếu tham số.");
                    }
                    else if (request.startsWith("CANCEL_AUTO_BID")) {
                        String[] p = request.split(";");
                        if (p.length == 3)
                            out.println(productDAO.cancelAutoBid(Integer.parseInt(p[1].trim()), p[2].trim()));
                        else out.println("FAIL;Thiếu tham số.");
                    }
                    else if (request.startsWith("GET_AUTO_BID")) {
                        String[] p = request.split(";");
                        if (p.length == 3)
                            out.println(productDAO.getAutoBid(Integer.parseInt(p[1].trim()), p[2].trim()));
                        else out.println("FAIL;Thiếu tham số.");
                    }
                }
                clientSocket.close();
        } catch (Exception e) { e.printStackTrace(); }
        });
}
        } catch (Exception e) { e.printStackTrace(); }
    }
}
