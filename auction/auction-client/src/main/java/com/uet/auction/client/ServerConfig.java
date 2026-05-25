package com.uet.auction.client;

import java.io.FileInputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Properties;

/**
 * Đọc cấu hình server từ file server.properties.
 * Thứ tự ưu tiên:
 *   1. server.properties trong thư mục chạy (có thể sửa không cần recompile)
 *   2. server.properties trong classpath (bundled trong JAR)
 *   3. Giá trị mặc định hardcode
 */
public class ServerConfig {

    public static final String IP;
    public static final int    PORT;
    /** Timeout kết nối và đọc dữ liệu (ms). Mặc định 5 giây. */
    public static final int    TIMEOUT;

    static {
        Properties props = new Properties();

        // Ưu tiên 1: file bên ngoài (thư mục làm việc)
        try (FileInputStream fis = new FileInputStream("server.properties")) {
            props.load(fis);
        } catch (Exception ignored) {
            // Ưu tiên 2: resource trong classpath (src/main/resources)
            try (InputStream is = ServerConfig.class.getResourceAsStream("/server.properties")) {
                if (is != null) props.load(is);
            } catch (Exception ignored2) { /* dùng mặc định */ }
        }

        IP      = props.getProperty("server.ip",      "192.168.1.13");
        PORT    = Integer.parseInt(props.getProperty("server.port",    "8080"));
        TIMEOUT = Integer.parseInt(props.getProperty("server.timeout", "5000"));
    }

    /**
     * Trích payload sau dấu ";" đầu tiên trong response.
     * An toàn hơn response.split(";")[1] vì không crash khi không có ";".
     * Ví dụ: "SUCCESS;dữ liệu;thêm" → "dữ liệu;thêm" (giữ nguyên ";" trong payload)
     */
    public static String payload(String response) {
        if (response == null) return "";
        int sep = response.indexOf(';');
        return (sep >= 0 && sep + 1 <= response.length()) ? response.substring(sep + 1) : "";
    }

    /**
     * Tạo socket đã kết nối tới server với connection timeout và read timeout.
     * Dùng thay cho new Socket(IP, PORT) ở mọi nơi.
     */
    public static Socket connect() throws java.io.IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(IP, PORT), TIMEOUT);
        socket.setSoTimeout(TIMEOUT);
        return socket;
    }
}
