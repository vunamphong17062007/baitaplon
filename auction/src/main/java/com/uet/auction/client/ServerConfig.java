package com.uet.auction.client;

import java.io.FileInputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Properties;

public class ServerConfig {

    public static final String IP;
    public static final int    PORT;

    public static final int    TIMEOUT;

    static {
        Properties props = new Properties();

        try (FileInputStream fis = new FileInputStream("server.properties")) {
            props.load(fis);
        } catch (Exception ignored) {

            try (InputStream is = ServerConfig.class.getResourceAsStream("/server.properties")) {
                if (is != null) props.load(is);
            } catch (Exception ignored2) {  }
        }

        IP      = props.getProperty("server.ip",      "192.168.0.143");
        PORT    = Integer.parseInt(props.getProperty("server.port",    "8080"));
        TIMEOUT = Integer.parseInt(props.getProperty("server.timeout", "5000"));
    }

    public static String payload(String response) {
        if (response == null) return "";
        int sep = response.indexOf(';');
        return (sep >= 0 && sep + 1 <= response.length()) ? response.substring(sep + 1) : "";
    }

    public static Socket connect() throws java.io.IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(IP, PORT), TIMEOUT);
        socket.setSoTimeout(TIMEOUT);
        return socket;
    }
}
