package main.java.client.network;

import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class NetworkClient {
    private String host;
    private int port;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Consumer<String> messageHandler;
    private Gson gson = new Gson();

    // Map type -> list handler
    private Map<String, List<java.util.function.Consumer<JsonObject>>> handlers = new ConcurrentHashMap<>();
    private java.util.function.Consumer<JsonObject> globalHandler;

    public NetworkClient(String host, int port) {
        this.host = host;
        this.port = port;
        connect();
    }

    private void connect() {
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 5000); // Timeout 5s
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            System.out.println("✓ Đã kết nối đến server: " + host + ":" + port);

            // Thread lắng nghe server
            new Thread(this::listen).start();

        } catch (Exception e) {
            System.err.println("✗ Không thể kết nối đến " + host + ":" + port);
            throw new RuntimeException("Kết nối thất bại: " + e.getMessage(), e);
        }
    }

    // SỬA HÀM listen() TRONG NetworkClient.java
    private void listen() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                System.out.println("RAW RECEIVED: " + line); // Debug cực kỳ quan trọng!

                // BƯỚC QUAN TRỌNG NHẤT: KIỂM TRA XEM CÓ PHẢI JSON KHÔNG
                if (line.trim().isEmpty()) continue;
                if (!line.trim().startsWith("{") || !line.trim().endsWith("}")) {
                    System.out.println("Bỏ qua tin nhắn không phải JSON: " + line);
                    continue; // BỎ QUA "phucdc", "Welcome", v.v.
                }

                try {
                    JsonObject msg = gson.fromJson(line, JsonObject.class);
                    if (!msg.has("type")) {
                        System.out.println("JSON thiếu 'type': " + line);
                        continue;
                    }

                    String type = msg.get("type").getAsString();

                    // Gọi handler theo type
                    if (handlers.containsKey(type)) {
                        for (var h : handlers.get(type)) {
                            h.accept(msg);
                        }
                    }

                    // Gọi global handler (AppController)
                    if (globalHandler != null) {
                        globalHandler.accept(msg);
                    }
                } catch (Exception e) {
                    System.err.println("Lỗi parse JSON: " + line);
                    e.printStackTrace();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Gửi message lên main.java.server
    public void send(String type, Object payload) {
        JsonObject msg = new JsonObject();
        msg.addProperty("type", type);
        msg.add("payload", gson.toJsonTree(payload));
        out.println(gson.toJson(msg));
    }

    // Đăng ký handler cho một type cụ thể
    public void addHandler(String type, java.util.function.Consumer<JsonObject> handler) {
        handlers.computeIfAbsent(type, k -> new ArrayList<>()).add(handler);
    }

    // Đăng ký handler tổng quát (AppController dùng)
    public void setOnMessage(java.util.function.Consumer<JsonObject> handler) {
        this.globalHandler = handler;
    }

    
}