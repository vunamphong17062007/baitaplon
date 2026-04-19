package com.uet.auction.server;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

// LƯU Ý: Tuyệt đối không import thư viện của Client (như UserSession) vào đây!
import com.uet.auction.server.dao.UserDAO;
import com.uet.auction.server.dao.ItemDAO;
import com.uet.auction.server.model.User;

public class ServerMain {
    public static void main(String[] args) {
        int port = 8080;
        UserDAO userDAO = new UserDAO();
        ItemDAO itemDAO = new ItemDAO();

        // KÍCH HOẠT ĐIỆP VIÊN TÀI CHÍNH: Quét và chia tiền mỗi 10 giây
        new Thread(() -> {
            while (true) {
                try {
                    userDAO.settleExpiredAuctions();
                    Thread.sleep(10000); // 10 giây quét một lần
                } catch (Exception e) { e.printStackTrace(); }
            }
        }).start();

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("=== SERVER ĐẤU GIÁ ĐANG CHẠY TẠI PORT " + port + " ===");

            while (true) {
                // 1. Chờ khách (Client) kết nối tới
                Socket clientSocket = serverSocket.accept();
                
                // 2. NGAY LẬP TỨC cấp cho khách này một "Luồng" (Thread) phục vụ riêng biệt
                new Thread(() -> {
                    try {
                        BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                        PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);

                        String request = in.readLine();
                        if (request != null) {
                            System.out.println("=> [SERVER ĐÃ NHẬN LỆNH]: " + request);
                    
                    // 1. ĐĂNG NHẬP
                    if (request.startsWith("LOGIN")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            User loggedInUser = userDAO.login(parts[1], parts[2]);
                            if (loggedInUser != null) out.println("SUCCESS;" + loggedInUser.getRole());
                            else out.println("FAIL;Sai tài khoản hoặc mật khẩu");
                        }
                    } 
                    
                    // 2. ĐĂNG KÝ
                    else if (request.startsWith("REGISTER")) {
                        String[] parts = request.split(";");
                        if (parts.length == 4) {
                            String email = parts[1];
                            String pass = parts[2];
                            String role = parts[3];
                            boolean isSuccess = userDAO.register(email, pass, role);
                            if (isSuccess) out.println("SUCCESS;Đăng ký thành công");
                            else out.println("FAIL;Tài khoản đã tồn tại");
                        }
                    } 
                    
                    // 3. ĐĂNG BÁN SẢN PHẨM (Đã bảo mật: Kiểm tra role từ Database)
                    else if (request.startsWith("ADD_ITEM")) {
                        String[] parts = request.split(";");
                        // Cú pháp: ADD_ITEM;name;price;duration;seller;imageName
                        if (parts.length >= 6) {
                            String name = parts[1];
                            long price = Long.parseLong(parts[2]);
                            int duration = Integer.parseInt(parts[3]);
                            String seller = parts[4];
                            String imageName = parts[5];
                            
                            // Hỏi DB xem tài khoản gửi lệnh này có đúng là SELLER không
                            String realRole = userDAO.getUserRole(seller);
                            
                            if (realRole.equals("SELLER") || realRole.equals("ADMIN")) {
                                String result = itemDAO.addItem(name, price, duration, seller, imageName);
                                out.println(result);
                                if (result.startsWith("SUCCESS")) {
                                    System.out.println("SẢN PHẨM MỚI: [" + realRole + "] " + seller + " vừa đăng bán " + name);
                                }
                            } else {
                                out.println("FAIL;Chỉ tài khoản người bán mới được đăng sản phẩm!");
                            }
                        } else {
                            out.println("FAIL;Thiếu dữ liệu gửi lên!");
                        }
                    }
                    // LẤY DANH SÁCH USER CHO ADMIN
                    else if (request.startsWith("GET_ALL_USERS")) {
                        out.println("SUCCESS;" + userDAO.getAllUsers());
                    } 
                    // ADMIN XÓA USER
                    else if (request.startsWith("DELETE_USER")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            String targetUser = parts[1];
                            boolean success = userDAO.deleteUser(targetUser);
                            if (success) {
                                out.println("SUCCESS;Đã xóa tài khoản " + targetUser);
                                System.out.println("[ADMIN] Đã xóa người dùng: " + targetUser);
                            } else {
                                out.println("FAIL;Không thể xóa tài khoản này!");
                            }
                        }
                    }
                    // 4. ĐẶT GIÁ (Đã bảo mật: Chặn Seller tự đặt giá)
                    else if (request.startsWith("PLACE_BID")) {
                        String[] parts = request.split(";");
                        if (parts.length == 4) {
                            int pId = Integer.parseInt(parts[1]);
                            long amount = Long.parseLong(parts[2]);
                            String bidder = parts[3];
                            
                            // Hỏi DB xem tài khoản gửi lệnh này có đúng là BIDDER không
                            String realRole = userDAO.getUserRole(bidder);
                            
                            if (realRole.equals("BIDDER") || realRole.equals("ADMIN")) {
                                String result = itemDAO.placeBid(pId, amount, bidder);
                                out.println(result);
                                if (result.startsWith("SUCCESS")) {
                                    System.out.println("Phiên " + pId + " có giá mới: " + amount + " từ " + bidder);
                                }
                            } else {
                                out.println("FAIL;Chỉ tài khoản người mua (Bidder) mới được quyền đặt giá!");
                            }
                        }
                    }
                    
                    // 5. LẤY DANH SÁCH SẢN PHẨM CỦA MÌNH
                    else if (request.startsWith("GET_MY_ITEMS")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            out.println("SUCCESS;" + itemDAO.getMyItems(parts[1]));
                        }
                    } 
                    
                    // 6. LẤY TOÀN BỘ SẢN PHẨM (Cho trang chủ)
                    else if (request.startsWith("GET_ALL_AUCTIONS")) {
                        out.println("SUCCESS;" + itemDAO.getAllActiveItems());
                    } 
                    
                    // 7. XÓA SẢN PHẨM
                    else if (request.startsWith("DELETE_ITEM")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) {
                            boolean isSuccess = itemDAO.deleteProduct(Integer.parseInt(parts[1]));
                            if (isSuccess) out.println("SUCCESS;Xóa thành công");
                            else out.println("FAIL;Lỗi khi xóa");
                        }
                    }
                    
                    // 8. TẢI ẢNH LÊN
                    else if (request.startsWith("UPLOAD_IMAGE")) {
                        String[] parts = request.split(";");
                        if (parts.length == 4) {
                            try {
                                int productId = Integer.parseInt(parts[1]);
                                String fileName = parts[2];
                                String fileContentBase64 = parts[3];

                                java.nio.file.Path uploadDir = java.nio.file.Paths.get("uploads");
                                if (!java.nio.file.Files.exists(uploadDir)) {
                                    java.nio.file.Files.createDirectories(uploadDir);
                                }

                                byte[] fileBytes = java.util.Base64.getDecoder().decode(fileContentBase64);
                                String newFileName = productId + "_" + fileName;
                                java.nio.file.Path filePath = uploadDir.resolve(newFileName);
                                
                                java.nio.file.Files.write(filePath, fileBytes);
                                
                                String imagePath = "uploads/" + newFileName; 
                                boolean isSuccess = itemDAO.updateImage(productId, imagePath);
                                
                                if (isSuccess) {
                                    out.println("SUCCESS;Tải lên thành công!");
                                    System.out.println("Đã lưu ảnh: " + imagePath);
                                } else {
                                    out.println("FAIL;Lỗi lưu đường dẫn vào database.");
                                }
                                
                            } catch (Exception e) {
                                e.printStackTrace();
                                out.println("FAIL;Lỗi hệ thống khi lưu ảnh: " + e.getMessage());
                            }
                        }
                    }
                    else if (request.startsWith("GET_BALANCE")) {
                        String[] parts = request.split(";");
                        if (parts.length == 2) out.println("SUCCESS;" + userDAO.getBalance(parts[1]));
                    }
                    // Xin nạp tiền
                    else if (request.startsWith("REQUEST_DEPOSIT")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            boolean ok = userDAO.requestDeposit(parts[1], Long.parseLong(parts[2]));
                            if (ok) out.println("SUCCESS;Yêu cầu nạp tiền đã được gửi tới Admin!");
                            else out.println("FAIL;Lỗi hệ thống khi gửi yêu cầu.");
                        }
                    }
                    // Lấy đơn xin nạp (Cho Admin)
                    else if (request.startsWith("GET_PENDING_DEPOSITS")) {
                        out.println("SUCCESS;" + userDAO.getPendingDeposits());
                    }
                    // Xử lý đơn (Cho Admin)
                    else if (request.startsWith("PROCESS_DEPOSIT")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            boolean isApproved = parts[2].equals("APPROVE"); // Nút bấm truyền chữ APPROVE hoặc REJECT
                            boolean ok = userDAO.processDeposit(Integer.parseInt(parts[1]), isApproved);
                            if (ok) out.println("SUCCESS;Đã xử lý đơn nạp tiền!");
                            else out.println("FAIL;Lỗi khi xử lý.");
                        }
                    }
                    // Gửi lệnh Xin rút
                    else if (request.startsWith("REQUEST_WITHDRAW")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            String result = userDAO.requestWithdraw(parts[1], Long.parseLong(parts[2]));
                            out.println(result);
                        }
                    }
                    // Admin xử lý lệnh Rút
                    else if (request.startsWith("PROCESS_WITHDRAW")) {
                        String[] parts = request.split(";");
                        if (parts.length == 3) {
                            boolean isApprove = parts[2].equals("APPROVE");
                            boolean ok = userDAO.processWithdraw(Integer.parseInt(parts[1]), isApprove);
                            if (ok) out.println("SUCCESS;Đã xử lý đơn rút tiền!");
                            else out.println("FAIL;Lỗi khi xử lý.");
                        }
                    }
                }
                clientSocket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }).start();
}

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}