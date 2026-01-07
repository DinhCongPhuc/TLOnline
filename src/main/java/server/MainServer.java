package main.java.server;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import main.java.server.controller.ServerController;
import main.java.server.network.ClientHandler;

public class MainServer {
    private static final int PORT = 12345;

    public static void main(String[] args) throws Exception {
        ServerController controller = new ServerController();
        ExecutorService exec = Executors.newCachedThreadPool();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server listening on " + PORT);
            while (true) {
                Socket sock = serverSocket.accept();
                exec.submit(new ClientHandler(sock, controller));
            }
        }
    }
}
