package fr.ensta.tp5.school.ui;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.Region;
import javafx.stage.Modality;

import java.util.Objects;
import java.util.Optional;


public final class Dialogs {

    private static final String STYLESHEET =
            Objects.requireNonNull(Dialogs.class.getResource("/fr/ensta/tp5/school/app.css")).toExternalForm();

    private Dialogs() {
    }

    
    public static void error(Node owner, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setGraphic(null);
        prepare(alert, owner, header, message);
        alert.getDialogPane().getStyleClass().add("error-dialog");
        Button ok = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        if (ok != null) {
            ok.getStyleClass().add("primary-button");
        }
        alert.showAndWait();
    }

    
    public static boolean confirmDelete(Node owner, String header, String message, String confirmLabel) {
        Alert alert = new Alert(Alert.AlertType.NONE);
        ButtonType deleteType = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(cancelType, deleteType);
        prepare(alert, owner, header, message);

        Button deleteButton = (Button) alert.getDialogPane().lookupButton(deleteType);
        Button cancelButton = (Button) alert.getDialogPane().lookupButton(cancelType);
        deleteButton.getStyleClass().add("danger-button");
        cancelButton.getStyleClass().add("ghost-button");
        deleteButton.setDefaultButton(false);
        cancelButton.setDefaultButton(true);
        Platform.runLater(cancelButton::requestFocus);

        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == deleteType;
    }

    private static void prepare(Alert alert, Node owner, String header, String message) {
        alert.initModality(Modality.WINDOW_MODAL);
        if (owner != null && owner.getScene() != null && owner.getScene().getWindow() != null) {
            alert.initOwner(owner.getScene().getWindow());
        }
        alert.setTitle("ENSTA School Manager");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.setResizable(false);

        DialogPane pane = alert.getDialogPane();
        pane.getStylesheets().add(STYLESHEET);
        pane.getStyleClass().add("app-dialog");
        ThemeManager.apply(pane, ThemeManager.isDark(owner));
        pane.setPrefWidth(470);
        pane.setMinHeight(Region.USE_PREF_SIZE);
    }
}
