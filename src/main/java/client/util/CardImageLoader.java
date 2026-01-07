package main.java.client.util;

import javafx.scene.image.Image;

public class CardImageLoader {

    // SỬA PATH ĐÚNG – BỎ /main/main.resources!
    private static final String CARD_PATH = "/card/%s.png";
    private static final String BACK_PATH = "/card/back.png";
    private static Image backImage;

    public static Image load(String code) {
        if (code == null || code.isEmpty()) return loadBack();

        String clean = code.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");

        String fileName = clean.startsWith("10") && clean.length() >= 3
                ? "10" + clean.charAt(2)
                : clean;

        String path = String.format(CARD_PATH, fileName);
        var stream = CardImageLoader.class.getResourceAsStream(path);

        System.out.println("Loading: " + path + " ← from: \"" + code + "\" → clean: \"" + clean + "\"");

        if (stream == null) {
            System.err.println("CANNOT FIND: " + path + " → dùng back");
            return loadBack();
        }
        return new Image(stream);
    }

    public static Image loadBack() {
        if (backImage == null) {
            var stream = CardImageLoader.class.getResourceAsStream(BACK_PATH);
            if (stream == null) {
                System.err.println("back.png NOT FOUND! Đặt vào src/main/java/resources/card/back.png");
                return null;
            }
            backImage = new Image(stream);
        }
        return backImage;
    }
}