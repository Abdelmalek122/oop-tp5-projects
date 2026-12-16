package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.User;
import fr.ensta.tp5.school.service.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;


public class LoginController {

    private final AppContext context;

    @FXML private StackPane loginRoot;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button signInButton;

    public LoginController(AppContext context) {
        this.context = context;
    }

    @FXML
    private void initialize() {
        hideError();
        usernameField.textProperty().addListener((obs, old, value) -> hideError());
        passwordField.textProperty().addListener((obs, old, value) -> hideError());
    }

    @FXML
    private void handleUsernameEnter() {
        passwordField.requestFocus();
        passwordField.selectAll();
    }

    @FXML
    private void handleLogin() {
        try {
            User user = context.getAuthService().login(usernameField.getText(), passwordField.getText());
            passwordField.clear();
            hideError();
            context.showMain(user);
        } catch (ValidationException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
