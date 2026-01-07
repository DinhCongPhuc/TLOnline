package main.java.client;

import javafx.application.Application;
import javafx.stage.Stage;
import main.java.client.controller.AppController;
import main.java.client.network.*;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        // THAY ĐỔI "localhost" THÀNH ĐỊA CHỈ IP CỦA MÁY SERVER
        NetworkClient client = new NetworkClient("192.168.1.34", 12345); // Thay IP này
        AppController appController = new AppController(stage, client);
        appController.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}