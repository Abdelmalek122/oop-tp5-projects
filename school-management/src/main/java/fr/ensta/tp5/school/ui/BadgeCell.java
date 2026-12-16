package fr.ensta.tp5.school.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

import java.util.function.Function;


class BadgeCell<T> extends TableCell<T, String> {

    private final Label badge = new Label();
    private final Function<String, String> extraStyleClass;

    BadgeCell(Function<String, String> extraStyleClass) {
        this.extraStyleClass = extraStyleClass;
        badge.getStyleClass().add("badge");
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("badge-cell");
    }

    @Override
    protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setGraphic(null);
            return;
        }
        badge.setText(item);
        badge.getStyleClass().removeAll("badge-level", "badge-pass", "badge-fail", "badge-neutral",
                "badge-present", "badge-absent", "badge-late");
        String extra = extraStyleClass.apply(item);
        if (extra != null) {
            badge.getStyleClass().add(extra);
        }
        setGraphic(badge);
    }
}
