package fr.ensta.tp5.school.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

import java.util.Objects;

public final class ThemeManager {

    public static final String DARK_CLASS = "dark-theme";
    private static final String DARK_STYLESHEET = Objects.requireNonNull(
            ThemeManager.class.getResource("/fr/ensta/tp5/school/dark.css")).toExternalForm();

    private ThemeManager() {
    }

    public static void apply(Scene scene, boolean dark) {
        Parent root = scene.getRoot();
        root.getStyleClass().remove(DARK_CLASS);
        scene.getStylesheets().remove(DARK_STYLESHEET);
        if (dark) {
            root.getStyleClass().add(DARK_CLASS);
            scene.getStylesheets().add(DARK_STYLESHEET);
        }
    }

    public static boolean isDark(Node owner) {
        return owner != null && owner.getScene() != null
                && owner.getScene().getRoot().getStyleClass().contains(DARK_CLASS);
    }

    public static void apply(DialogPane pane, boolean dark) {
        if (dark) {
            pane.getStyleClass().add(DARK_CLASS);
            pane.getStylesheets().add(DARK_STYLESHEET);
        }
    }
}
