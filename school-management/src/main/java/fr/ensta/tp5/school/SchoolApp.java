package fr.ensta.tp5.school;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.User;
import fr.ensta.tp5.school.ui.ThemeManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Constructor;
import java.net.URL;

/**
 * JavaFX entry point: builds the AppContext, owns the single stage and swaps
 * between the login and main scenes. Controllers are created through a factory
 * that injects the shared AppContext.
 */
public class SchoolApp extends Application {

    public static final String TITLE = "ENSTA School Manager";
    public static final double SCENE_WIDTH = 1280;
    public static final double SCENE_HEIGHT = 780;

    private AppContext context;
    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        this.context = new AppContext();
        context.setNavigator(new AppContext.Navigator() {
            @Override
            public void showMain(User user) {
                SchoolApp.this.showMain();
            }

            @Override
            public void showLogin() {
                SchoolApp.this.showLogin();
            }
        });

        stage.setTitle(TITLE);
        stage.setMinWidth(1140);
        stage.setMinHeight(700);
        showLogin();
        stage.show();
        stage.centerOnScreen();
    }

    private void showLogin() {
        setScene("login.fxml");
    }

    private void showMain() {
        setScene("main.fxml");
    }

    private void setScene(String fxml) {
        Scene scene = new Scene(load(fxml), SCENE_WIDTH, SCENE_HEIGHT);
        ThemeManager.apply(scene, context.getThemePreferenceStore().isDark());
        stage.setScene(scene);
    }

    private Parent load(String fxml) {
        URL location = SchoolApp.class.getResource("/fr/ensta/tp5/school/" + fxml);
        if (location == null) {
            throw new IllegalStateException("Missing view resource: " + fxml);
        }
        FXMLLoader loader = new FXMLLoader(location);
        loader.setControllerFactory(this::createController);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load " + fxml, e);
        }
    }

    private Object createController(Class<?> type) {
        try {
            Constructor<?> constructor = type.getDeclaredConstructor(AppContext.class);
            return constructor.newInstance(context);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create controller " + type.getName(), e);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
