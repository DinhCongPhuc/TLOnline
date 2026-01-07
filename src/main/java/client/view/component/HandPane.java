package main.java.client.view.component;

import javafx.geometry.Insets;
import javafx.scene.layout.Pane;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class HandPane extends Pane {

    private static final double CARD_WIDTH = 70;
    private static final double CARD_HEIGHT = 100;
    private static final double BASE_OVERLAP = 90;

    // ⭐ LƯU THỨ TỰ BÀI CHÍNH XÁC
    private final List<String> cardOrder = new ArrayList<>();

    public HandPane() {
        setMinHeight(180);
        setMaxHeight(220);
        setPrefHeight(200);
        setPadding(new Insets(15, 30, 15, 30));
        getStyleClass().add("hand-pane");
    }

    /** Hiển thị bài trên tay - GIỮ NGUYÊN THỨ TỰ */
    public void setHand(List<String> codes) {
        // ⭐ CẬP NHẬT THỨ TỰ CHUẨN
        cardOrder.clear();
        if (codes != null) {
            cardOrder.addAll(codes);
        }

        // Render lại toàn bộ
        renderCards();
    }

    /** ⭐ XÓA BÀI - GIỮ NGUYÊN THỨ TỰ */
    public void removeCards(List<String> codes) {
        if (codes == null || codes.isEmpty()) return;

        System.out.println("🗑️  Đang xóa: " + codes);

        // ⭐ XÓA KHỎI DANH SÁCH THỨ TỰ
        cardOrder.removeAll(codes);

        // ⭐ RENDER LẠI TOÀN BỘ
        renderCards();
    }

    /** ⭐ RENDER LẠI TOÀN BỘ BÀI THEO THỨ TỰ ĐÚNG */
    private void renderCards() {
        getChildren().clear();

        if (cardOrder.isEmpty()) {
            return;
        }

        int cardCount = cardOrder.size();

        // Tính overlap động
        double overlap = BASE_OVERLAP;
        double totalWidth = CARD_WIDTH + (cardCount - 1) * overlap;

        double availableWidth = 1200;
        if (totalWidth > availableWidth) {
            overlap = (availableWidth - CARD_WIDTH) / (cardCount - 1);
            totalWidth = CARD_WIDTH + (cardCount - 1) * overlap;
        }

        // Căn giữa
        double containerWidth = getWidth() > 0 ? getWidth() : 1400;
        double startX = (containerWidth - totalWidth) / 2;
        if (startX < 30) startX = 30;

        System.out.println("📐 Render: " + cardCount + " lá, overlap=" + overlap + ", startX=" + startX);

        // ⭐ TẠO LẠI TẤT CẢ CÁC LÁ BÀI THEO THỨ TỰ cardOrder
        for (int i = 0; i < cardOrder.size(); i++) {
            String code = cardOrder.get(i);
            CardNode card = new CardNode(code, CARD_WIDTH, CARD_HEIGHT);

            double posX = startX + i * overlap;
            card.setLayoutX(posX);
            card.setLayoutY(10);

            card.setOnMouseEntered(e -> card.toFront());
            card.setOnMouseClicked(e -> {
                card.toggleSelected();
                card.toFront();
            });

            getChildren().add(card);
        }
    }

    /** Lấy danh sách bài đã chọn - ĐÚNG THỨ TỰ */
    public List<String> getSelected() {
        // ⭐ TRẢ VỀ THEO THỨ TỰ TRONG cardOrder
        return cardOrder.stream()
                .filter(code -> {
                    // Tìm CardNode tương ứng
                    for (var node : getChildren()) {
                        if (node instanceof CardNode card &&
                                card.getCode().equals(code) &&
                                card.isSelected()) {
                            return true;
                        }
                    }
                    return false;
                })
                .collect(Collectors.toList());
    }

    /** Bỏ chọn tất cả bài */
    public void clearSelection() {
        getChildren().forEach(node -> {
            if (node instanceof CardNode card) {
                card.unselect();
            }
        });
    }

    /** Hiệu ứng khi đến lượt */
    public void highlightMyTurn(boolean myTurn) {
        if (myTurn) {
            getStyleClass().add("my-turn");
        } else {
            getStyleClass().remove("my-turn");
        }
    }

    /** ⭐ LẤY THỨ TỰ HIỆN TẠI (để debug) */
    public List<String> getCurrentOrder() {
        return new ArrayList<>(cardOrder);
    }
}