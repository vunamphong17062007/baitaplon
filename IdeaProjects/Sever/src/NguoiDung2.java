import java.io.*;
import java.net.*;
import java.util.Scanner;

public class NguoiDung2 {
    public static void main(String[] args) throws Exception {

        Socket socket = new Socket("10.11.86.229", 1706);
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
        new Thread(() -> {
            try (Scanner in = new Scanner(socket.getInputStream())) {
                while (in.hasNextLine()) {
                    System.out.println("\n[THÔNG BÁO] " + in.nextLine());
                    System.out.print("Nhập giá của bạn: ");
                }
            } catch (Exception e) { }
        }).start();

        Scanner console = new Scanner(System.in);
        while (true) {
            String myPrice = console.nextLine();
            out.println(myPrice);
        }
    }
}
