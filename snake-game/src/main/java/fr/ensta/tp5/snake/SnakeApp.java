package fr.ensta.tp5.snake;

import fr.ensta.tp5.snake.theme.GameTheme;
import fr.ensta.tp5.snake.view.GameFrame;

import javax.swing.SwingUtilities;

/** Entry point for Orchard Snake. */
public final class SnakeApp {

    private SnakeApp() {
    }

    public static void main(String[] args) {
        GameTheme.install();
        SwingUtilities.invokeLater(() -> {
            GameFrame frame = new GameFrame();
            frame.setVisible(true);
            frame.requestFocusInWindow();
        });
    }
}
