package main.java.client;

import javafx.application.Application;
import javafx.stage.Stage;
import main.java.client.controller.AppController;
import main.java.client.network.*;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        NetworkClient client = new NetworkClient("localhost", 12345);
        AppController appController = new AppController(stage, client);
        appController.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
