package main.java.client.view.component;

import main.java.client.util.CardImageLoader;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;

public class CardNode extends StackPane {

    private final String code;
    private boolean selected = false;
    private final ImageView imageView;

    public CardNode(String code, double width, double height) {
        this.code = code.toUpperCase();

        Image frontImage = CardImageLoader.load(code);
        imageView = new ImageView(frontImage);
        imageView.setFitWidth(width);
        imageView.setFitHeight(height);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);

        getChildren().add(imageView);
        getStyleClass().add("card");

        setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                toggleSelected();
            }
        });
    }

    public void toggleSelected() {
        selected = !selected;
        updateVisual();
    }

    public void select() {
        if (!selected) {
            selected = true;
            updateVisual();
        }
    }

    public void unselect() {
        if (selected) {
            selected = false;
            updateVisual();
        }
    }

    private void updateVisual() {
        if (selected) {
            setTranslateY(-35); // Nổi lên cao hơn
//            getStyleClass().add("selected");
//            setEffect(new javafx.scene.effect.Glow(0.8));
            toFront(); // Đưa lên trên cùng
        } else {
            setTranslateY(0);
            getStyleClass().remove("selected");
            setEffect(null);
        }
    }

    public boolean isSelected() {
        return selected;
    }

    public String getCode() {
        return code;
    }
}