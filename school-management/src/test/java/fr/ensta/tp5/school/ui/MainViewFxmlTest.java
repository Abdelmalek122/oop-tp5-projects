package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class MainViewFxmlTest {

    @TempDir
    Path tempDir;

    @BeforeAll
    static void startJavaFx() throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            started.complete(null);
        });
        started.get(10, TimeUnit.SECONDS);
    }

    @AfterAll
    static void stopJavaFx() {
        Platform.exit();
    }

    @Test
    void mainShellLoadsAllIncludedViewsAndControllers() throws Exception {
        CompletableFuture<Parent> loaded = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                AppContext context = new AppContext(tempDir);
                FXMLLoader loader = new FXMLLoader(MainViewFxmlTest.class.getResource(
                        "/fr/ensta/tp5/school/main.fxml"));
                loader.setControllerFactory(type -> {
                    try {
                        Constructor<?> constructor = type.getDeclaredConstructor(AppContext.class);
                        return constructor.newInstance(context);
                    } catch (ReflectiveOperationException ex) {
                        throw new IllegalStateException(ex);
                    }
                });
                Parent root = loader.load();
                Scene scene = new Scene(root);
                ThemeManager.apply(scene, true);
                root.applyCss();
                ThemeManager.apply(scene, false);
                root.applyCss();
                loaded.complete(root);
            } catch (Throwable ex) {
                loaded.completeExceptionally(ex);
            }
        });

        assertNotNull(loaded.get(15, TimeUnit.SECONDS));
    }
}
