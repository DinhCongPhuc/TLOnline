package main.java.client.view;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import main.java.client.controller.AppController;

public class LeaderboardView extends BorderPane {

    private AppController app;
    private ListView<HBox> leaderboardList = new ListView<>();
    private Label myRankLabel = new Label();
    private Label myStatsLabel = new Label();

    public LeaderboardView(AppController app) {
        this.app = app;
        buildUI();
        requestLeaderboard();
        requestMyStats();
    }

    private void buildUI() {
        setPadding(new Insets(30));
        setStyle("-fx-background-color: linear-gradient(to bottom, #0f2027, #203a43, #2c5364);");

        // ===== HEADER =====
        Label title = new Label("🏆 BẢNG XẾP HẠNG 🏆");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 36));
        title.setStyle("-fx-text-fill: #FFD700;");

        Button btnBack = new Button("← Quay lại");
        btnBack.setStyle("-fx-background-color: #4A90E2; -fx-text-fill: white; -fx-font-size: 16; -fx-padding: 10 20;");
        btnBack.setOnAction(e -> app.showDashboard(app.getCurrentUsername()));

        HBox header = new HBox(20, btnBack, title);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 20, 0));

        // ===== THÔNG TIN CÁ NHÂN =====
        VBox myStatsBox = new VBox(10);
        myStatsBox.setPadding(new Insets(20));
        myStatsBox.setAlignment(Pos.CENTER);
        myStatsBox.setStyle("-fx-background-color: rgba(255, 215, 0, 0.2); -fx-background-radius: 15; -fx-border-color: #FFD700; -fx-border-width: 2; -fx-border-radius: 15;");

        myRankLabel.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        myRankLabel.setStyle("-fx-text-fill: #FFD700;");

        myStatsLabel.setFont(Font.font("Arial", 16));
        myStatsLabel.setStyle("-fx-text-fill: white;");

        myStatsBox.getChildren().addAll(myRankLabel, myStatsLabel);

        // ===== DANH SÁCH XẾP HẠNG =====
        leaderboardList.setStyle("-fx-background-color: transparent;");
        leaderboardList.setPrefHeight(500);

        VBox mainContent = new VBox(20, myStatsBox, leaderboardList);
        mainContent.setPadding(new Insets(20));

        setTop(header);
        setCenter(mainContent);
    }

    private void requestLeaderboard() {
        JsonObject payload = new JsonObject();
        payload.addProperty("limit", 50);
        app.getClient().send("GET_LEADERBOARD", payload);

        // Lắng nghe response
        app.getClient().addHandler("LEADERBOARD", msg -> {
            JsonArray leaderboard = msg.getAsJsonObject("payload").getAsJsonArray("leaderboard");
            displayLeaderboard(leaderboard);
        });
    }

    private void requestMyStats() {
        app.getClient().send("GET_MY_STATS", new JsonObject());

        app.getClient().addHandler("MY_STATS", msg -> {
            JsonObject stats = msg.getAsJsonObject("payload");
            displayMyStats(stats);
        });
    }

    private void displayLeaderboard(JsonArray leaderboard) {
        javafx.application.Platform.runLater(() -> {
            leaderboardList.getItems().clear();

            for (JsonElement elem : leaderboard) {
                JsonObject player = elem.getAsJsonObject();

                int rank = player.get("ranking").getAsInt();
                String username = player.get("username").getAsString();
                int points = player.get("points").getAsInt();
                int wins = player.get("wins").getAsInt();
                int losses = player.get("losses").getAsInt();
                double winRate = player.get("winRate").getAsDouble();
                String tier = player.get("tier").getAsString();
                String tierIcon = player.get("tierIcon").getAsString();

                HBox row = createLeaderboardRow(rank, username, points, wins, losses, winRate, tier, tierIcon);
                leaderboardList.getItems().add(row);
            }
        });
    }

    private HBox createLeaderboardRow(int rank, String username, int points, int wins, int losses, double winRate, String tier, String tierIcon) {
        Label rankLabel = new Label("#" + rank);
        rankLabel.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        rankLabel.setStyle("-fx-text-fill: " + getRankColor(rank) + ";");
        rankLabel.setMinWidth(60);

        Label tierLabel = new Label(tierIcon + " " + tier);
        tierLabel.setFont(Font.font(16));
        tierLabel.setStyle("-fx-text-fill: gold;");
        tierLabel.setMinWidth(120);

        Label nameLabel = new Label(username);
        nameLabel.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        nameLabel.setStyle("-fx-text-fill: #D500F9; -fx-font-weight: bold; " +
                "-fx-effect: dropshadow(gaussian, rgba(255,140,0,0.6), 12, 0.5, 1, 1);");
        nameLabel.setMinWidth(200);

        Label pointsLabel = new Label(points + " điểm");
        pointsLabel.setFont(Font.font(16));
        pointsLabel.setStyle("-fx-text-fill: #00D2FF;");
        pointsLabel.setMinWidth(120);

        Label statsLabel = new Label(wins + "W - " + losses + "L (" + String.format("%.1f", winRate) + "%)");
        statsLabel.setFont(Font.font(14));
        statsLabel.setStyle("-fx-text-fill: #ff6347");

        HBox row = new HBox(20, rankLabel, tierLabel, nameLabel, pointsLabel, statsLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(15, 20, 15, 20));
        row.setStyle("-fx-background-color: rgba(255, 255, 255, 0.1); -fx-background-radius: 10;");

        return row;
    }

    private void displayMyStats(JsonObject stats) {
        javafx.application.Platform.runLater(() -> {
            String username = stats.get("username").getAsString();
            int points = stats.get("currentPoints").getAsInt();
            int wins = stats.get("wins").getAsInt();
            int losses = stats.get("losses").getAsInt();
            double winRate = stats.get("winRate").getAsDouble();
            String tier = stats.get("tier").getAsString();
            String tierIcon = stats.get("tierIcon").getAsString();
            int ranking = stats.has("ranking") && !stats.get("ranking").isJsonNull()
                    ? stats.get("ranking").getAsInt()
                    : 0;

            myRankLabel.setText(tierIcon + " " + tier + " - Hạng #" + ranking);
            myStatsLabel.setText(username + " | " + points + " điểm | " +
                    wins + "W - " + losses + "L (" +
                    String.format("%.1f", winRate) + "%)");
        });
    }

    private String getRankColor(int rank) {
        return switch (rank) {
            case 1 -> "#FFD700"; // Vàng
            case 2 -> "#C0C0C0"; // Bạc
            case 3 -> "#CD7F32"; // Đồng
            default -> "#FFFFFF"; // Trắng
        };
    }
}