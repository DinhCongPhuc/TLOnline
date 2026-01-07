package main.java.client.view.component;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.*;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;
import main.java.client.controller.GameController;
import javafx.scene.control.Label;

import java.awt.*;

public class PlayerBox extends VBox {

    private final ImageView avatarView = new ImageView();
    private final Text nameText = new Text("Đang chờ...");
    private final Text cardCountText = new Text("0 lá");
    private final ImageView backCardView = new ImageView();
    private final Label timerLabel = new Label();

    // ⭐ THÊM LABEL ĐIỂM
    private final Text pointsText = new Text("0 điểm");

    private final Timeline turnTimeline;
    private final DropShadow glowEffect = new DropShadow();
    private boolean isMyTurn = false;
    private GameController controller;

    public void setControllerAndMyStatus(GameController controller, boolean isMe) {
        this.controller = controller;
        this.isMyTurn = isMe;
    }

    public PlayerBox() {
        setAlignment(Pos.CENTER);
        setSpacing(6);
        setPadding(new Insets(10));
        getStyleClass().add("player-box");

        // Avatar tròn - GIẢM KÍCH THƯỚC
        avatarView.setFitWidth(50);
        avatarView.setFitHeight(50);
        Circle clip = new Circle(25, 25, 25);
        avatarView.setClip(clip);

        // Tên người chơi
        nameText.setFont(Font.font("System", FontWeight.BOLD, 13));
        nameText.setFill(Color.WHITE);

        // Số lá bài còn lại
        cardCountText.setFont(Font.font("System", FontWeight.BOLD, 12));
        cardCountText.setFill(Color.CYAN);

        // ⭐ ĐIỂM NGƯỜI CHƠI
        pointsText.setFont(Font.font("System", FontWeight.BOLD, 11));
        pointsText.setFill(Color.GOLD);

        // Lá bài lật sau lưng (back.png) - GIẢM KÍCH THƯỚC
        Image backImage = new Image(getClass().getResource("/card/back.png").toExternalForm(), true);
        backCardView.setImage(backImage);
        backCardView.setFitWidth(32);
        backCardView.setFitHeight(46);
        backCardView.setRotate(-15);
        backCardView.setVisible(true);

        // HÀNG CHÍNH: back.png + avatar
        HBox mainRow = new HBox(6);
        mainRow.setAlignment(Pos.CENTER);
        mainRow.getChildren().addAll(backCardView, avatarView);

        // Timeline cho đếm ngược 30s
        turnTimeline = new Timeline();
        turnTimeline.setOnFinished(e -> {
            if (isMyTurn && controller != null) {
                Platform.runLater(() -> controller.pass());
            }
        });

        // Hàng phụ: tên + số lá + ĐIỂM
        VBox nameAndCount = new VBox(4, nameText, cardCountText, pointsText);
        nameAndCount.setAlignment(Pos.CENTER);

        StackPane timerContainer = new StackPane(timerLabel);
        timerContainer.setAlignment(Pos.TOP_RIGHT);
        timerContainer.setPadding(new Insets(5, 15, 0, 0));
        timerLabel.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #FFD700;");
        timerLabel.setVisible(false);

        glowEffect.setColor(Color.GOLD);
        glowEffect.setRadius(0);
        glowEffect.setSpread(0.7);

        // Gom tất cả: back + avatar ở trên, tên + số lá + điểm ở dưới
        getChildren().addAll(mainRow, nameAndCount);
        getChildren().add(0, timerContainer);
    }

    /** Cập nhật thông tin người chơi */
    public void setPlayer(String name, String avatarPath) {
        nameText.setText(name == null || name.isEmpty() ? "Trống" : name);

        if (avatarPath != null && !avatarPath.isEmpty()) {
            try {
                Image img = new Image(getClass().getResource(avatarPath).toExternalForm(), true);
                img.progressProperty().addListener((obs, old, newVal) -> {
                    if (newVal.doubleValue() == 1.0) avatarView.setImage(img);
                });
                avatarView.setImage(img);
            } catch (Exception e) {
                avatarView.setImage(new Image(getClass().getResource("/assets/avatar.jpg").toExternalForm()));
            }
        }
    }

    /** Cập nhật số lá bài còn lại (tự động hiện back.png nếu > 0) */
    public void updateCardCount(int count) {
        cardCountText.setText(count + (count <= 1 ? " lá" : " lá"));
        backCardView.setVisible(count > 0);

        // Hiệu ứng đặc biệt khi còn 1-2 lá (tùy chọn cực chất)
        if (count == 1) {
            cardCountText.setFill(Color.RED);
            cardCountText.setFont(Font.font("System", FontWeight.BOLD, 16));
        } else if (count == 2) {
            cardCountText.setFill(Color.ORANGE);
        } else {
            cardCountText.setFill(Color.CYAN);
            cardCountText.setFont(Font.font("System", FontWeight.BOLD, 13));
        }
    }

    // ⭐ CẬP NHẬT ĐIỂM
    public void updatePoints(int points) {
        pointsText.setText(points + " điểm");

        // Đổi màu theo điểm
        if (points > 100) {
            pointsText.setFill(Color.GOLD);
        } else if (points > 50) {
            pointsText.setFill(Color.LIGHTGREEN);
        } else if (points > 0) {
            pointsText.setFill(Color.LIGHTBLUE);
        } else {
            pointsText.setFill(Color.GRAY);
        }
    }

    public void startTurn(int seconds) {
        endTurn();

        // THÊM CSS CLASS thay vì setStyle()
        getStyleClass().add("my-turn");

        // Pulse animation vẫn giữ nguyên
        ScaleTransition pulse = new ScaleTransition(Duration.millis(700), this);
        pulse.setFromX(1.0);
        pulse.setToX(1.06);
        pulse.setFromY(1.0);
        pulse.setToY(1.06);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();

        // Timer logic giữ nguyên...
        timerLabel.setVisible(true);
        timerLabel.setText(String.valueOf(seconds));
        timerLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        // Đếm ngược + đổi màu khi còn 5s
        turnTimeline.stop();
        turnTimeline.getKeyFrames().clear();

        for (int i = seconds; i >= 0; i--) {
            final int time = i;
            turnTimeline.getKeyFrames().add(
                    new KeyFrame(Duration.seconds(seconds - i), e -> {
                        if (time > 0) {
                            timerLabel.setText(String.valueOf(time));
                            if (time <= 5) {
                                timerLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: red;");
                            } else if (time <= 10) {
                                timerLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: orange;");
                            }
                        } else {
                            timerLabel.setVisible(false);
                        }
                    })
            );
        }
        turnTimeline.play();
    }

    public void endTurn() {
        getStyleClass().remove("my-turn");
        setScaleX(1.0);
        setScaleY(1.0);
        timerLabel.setVisible(false);
        turnTimeline.stop();
    }

    /** Tô sáng khi đến lượt */
    public void highlight(boolean isTurn) {
        if (isTurn) {
            setStyle("-fx-background-color: rgba(rgba(255,255,0,0.3)); -fx-background-radius: 20; -fx-effect: dropshadow(gaussian, gold, 20, 0.8, 0, 0);");
        } else {
            setStyle("-fx-background-color: rgba(255,255,255,0.1); -fx-background-radius: 20;");
        }
    }
}