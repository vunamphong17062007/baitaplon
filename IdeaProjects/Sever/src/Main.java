import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;

public class Main {
    // Danh sách để lưu tất cả "đường dây" của người tham gia
    private static Set<PrintWriter> clientWriters = new HashSet<>();

    public static void main(String[] args) throws Exception {
        System.out.println("Server đấu giá đang chạy ở cổng 1706...");
        ServerSocket serverSocket = new ServerSocket(1706);

        while (true) {
            // Chấp nhận một người mới kết nối vào
            Socket socket = serverSocket.accept();
            PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);
            clientWriters.add(writer);

            // Tạo một luồng riêng để lắng nghe người này (để không làm server bị treo)
            new Thread(() -> {
                try (Scanner in = new Scanner(socket.getInputStream())) {
                    while (in.hasNextLine()) {
                        String price = in.nextLine();
                        System.out.println("Có người vừa đặt giá: " + price);
                        // Gửi giá này cho TẤT CẢ mọi người đang kết nối
                        for (PrintWriter pw : clientWriters) {
                            pw.println("Giá mới nhất là: " + price);
                        }
                    }
                } catch (Exception e) { }
            }).start();
        }
    }
}
