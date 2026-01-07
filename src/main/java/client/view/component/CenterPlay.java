package main.java.client.view.component;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.animation.*;
import javafx.scene.layout.*;

import java.util.List;

public class CenterPlay extends VBox {

    private final HBox cardBox = new HBox(15);
    private final Label status = new Label();

    public CenterPlay() {
        setAlignment(Pos.CENTER);
        setSpacing(25);

        cardBox.setAlignment(Pos.CENTER);
        cardBox.getStyleClass().add("center-card-box");

        status.getStyleClass().add("status-text");

        getChildren().addAll(cardBox, status);
        getStyleClass().add("center-stack");
    }

    /** HIỆN BÀI MỚI – CHỈ GỌI SAU KHI HIỆU ỨNG BAY XONG */
    public void showCards(List<String> codes) {
        cardBox.getChildren().clear();

        if (codes == null || codes.isEmpty()) {
            status.setText("Bàn mới – Đánh tự do!");
            return;
        }

        status.setText("");

        for (String code : codes) {
            CardNode card = new CardNode(code, 70, 100);
            card.setMouseTransparent(true);
            card.setEffect(null);
            cardBox.getChildren().add(card);
        }
    }

    public void showPassMessage(String message) {
        status.setText(message);
        status.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #ff9800; " +
                "-fx-effect: dropshadow(gaussian, #ff5722, 10, 0.8, 0, 0);");

        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(3), e -> {
            if (status.getText().equals(message)) {
                status.setText("");
            }
        }));
        timeline.play();
    }

    /**
     * HIỆN BÀI CÒN LẠI CỦA TẤT CẢ + BÀI THẮNG Ở GIỮA BÀN
     * @param hands - Danh sách bài của 4 người (p1, p2, p3, p4)
     * @param myIndex - Vị trí của mình (0-3)
     * @param winnerIndex - Vị trí người thắng (0-3)
     * @param winningCards - Bài cuối người thắng đã đánh
     */
    public void revealAllHands(List<List<String>> hands, int myIndex, int winnerIndex, List<String> winningCards) {
        clear();

        VBox revealContainer = new VBox(20);
        revealContainer.setAlignment(Pos.CENTER);
        revealContainer.setStyle("-fx-background-color: rgba(0,0,0,0.85); " +
                "-fx-background-radius: 20; -fx-padding: 30;");

        // TIÊU ĐỀ
        Label title = new Label("🎉 KẾT QUẢ VÁN ĐẤU 🎉");
        title.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; " +
                "-fx-text-fill: #FFD700; -fx-effect: dropshadow(gaussian, #000, 10, 0.8, 0, 0);");

        // BÀI THẮNG Ở GIỮA BÀN (NỔI BẬT)
        VBox winnerSection = new VBox(15);
        winnerSection.setAlignment(Pos.CENTER);

        Label winnerLabel = new Label("🏆 BÀI CHIẾN THẮNG - NGƯỜI CHƠI " + (winnerIndex + 1) + " 🏆");
        winnerLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; " +
                "-fx-text-fill: #00FF00; -fx-effect: dropshadow(gaussian, #FFD700, 15, 0.9, 0, 0);");

        HBox winningCardsBox = new HBox(20);
        winningCardsBox.setAlignment(Pos.CENTER);
        winningCardsBox.setStyle("-fx-background-color: rgba(255,215,0,0.2); " +
                "-fx-background-radius: 15; -fx-padding: 20; " +
                "-fx-border-color: #FFD700; -fx-border-width: 3; -fx-border-radius: 15;");

        if (winningCards != null && !winningCards.isEmpty()) {
            for (String code : winningCards) {
                CardNode card = new CardNode(code, 65, 100);
                card.setEffect(new javafx.scene.effect.Glow(0.9));

                // Hiệu ứng lấp lánh
                ScaleTransition pulse = new ScaleTransition(Duration.millis(800), card);
                pulse.setFromX(1.0);
                pulse.setFromY(1.0);
                pulse.setToX(1.15);
                pulse.setToY(1.15);
                pulse.setCycleCount(Timeline.INDEFINITE);
                pulse.setAutoReverse(true);
                pulse.play();

                winningCardsBox.getChildren().add(card);
            }
        }

        winnerSection.getChildren().addAll(winnerLabel, winningCardsBox);

        // BÀI CÒN LẠI CỦA NGƯỜI KHÁC (bỏ qua người thắng và mình nếu là người thắng)
        VBox othersSection = new VBox(20);
        othersSection.setAlignment(Pos.CENTER);

        Label othersLabel = new Label("📋 BÀI CÒN LẠI CỦA CÁC NGƯỜI CHƠI KHÁC");
        othersLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #FFA500;");

        for (int i = 0; i < 4; i++) {
            if (i == winnerIndex) continue; // Bỏ qua người thắng
            if (hands.get(i).isEmpty()) continue; // Bỏ qua nếu không có bài

            VBox playerSection = new VBox(10);
            playerSection.setAlignment(Pos.CENTER);

            String playerLabel = (i == myIndex) ? "BẠN" : ("Người chơi " + (i + 1));
            Label playerName = new Label(playerLabel);
            playerName.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; " +
                    "-fx-text-fill: " + (i == myIndex ? "#FF6B6B" : "#00D2FF") + ";");

            HBox playerCards = new HBox(12);
            playerCards.setAlignment(Pos.CENTER);
            playerCards.setStyle("-fx-background-color: rgba(255,255,255,0.05); " +
                    "-fx-background-radius: 10; -fx-padding: 15;");

            for (String code : hands.get(i)) {
                CardNode card = new CardNode(code, 60, 85);
                playerCards.getChildren().add(card);
            }

            playerSection.getChildren().addAll(playerName, playerCards);
            othersSection.getChildren().add(playerSection);
        }

        if (othersSection.getChildren().size() > 1) { // Có người khác còn bài
            revealContainer.getChildren().addAll(title, winnerSection, othersLabel, othersSection);
        } else {
            revealContainer.getChildren().addAll(title, winnerSection);
        }

        getChildren().add(revealContainer);

        // Tự động xóa sau 8 giây
        PauseTransition delay = new PauseTransition(Duration.seconds(8));
        delay.setOnFinished(e -> getChildren().remove(revealContainer));
        delay.play();
    }

    /** XÓA BÀI GIỮA BÀN – DÙNG TRƯỚC KHI CHẠY HIỆU ỨNG MỚI */
    public void clear() {
        cardBox.getChildren().clear();
        status.setText("");
    }

    public void prepareForNewPlay() {
        cardBox.getChildren().clear();
    }
}