package com.uet.auction.client;

import java.io.FileInputStream;
import java.io.InputStream;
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
    public static final int PORT;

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

        IP   = props.getProperty("server.ip",   "192.168.1.13");
        PORT = Integer.parseInt(props.getProperty("server.port", "8080"));
    }
}
