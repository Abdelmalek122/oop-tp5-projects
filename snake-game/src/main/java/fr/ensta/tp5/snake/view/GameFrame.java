package fr.ensta.tp5.snake.view;

import fr.ensta.tp5.snake.audio.SoundPlayer;
import fr.ensta.tp5.snake.model.Direction;
import fr.ensta.tp5.snake.model.GameModel;
import fr.ensta.tp5.snake.model.GameState;
import fr.ensta.tp5.snake.model.TickResult;
import fr.ensta.tp5.snake.score.HighScoreManager;
import fr.ensta.tp5.snake.theme.GameTheme;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Main window and controller: composes the header, board and sidebar, owns the Swing
 * timer loop, and coordinates the model with keyboard input, sound and high scores.
 */
public final class GameFrame extends JFrame {

    public static final int CONTENT_WIDTH = 1068;
    public static final int CONTENT_HEIGHT = 636;
    private static final int PAD = 16;
    private static final int HEADER_HEIGHT = 60;
    private static final int HEADER_GAP = 12;
    private static final int COLUMN_GAP = 14;

    private final GameModel model;
    private final HighScoreManager highScores;
    private final SoundPlayer sound;
    private final GamePanel gamePanel;
    private final SidebarPanel sidebar;
    private final HeaderPanel header;
    private final Timer timer;
    private boolean runRecorded;

    public GameFrame() {
        super("Orchard Snake | ENSTA OOP TP5");
        this.model = new GameModel();
        this.highScores = new HighScoreManager(resolveScoresPath());
        this.sound = new SoundPlayer();

        this.header = new HeaderPanel();
        this.gamePanel = new GamePanel(model, new GamePanel.InputListener() {
            @Override
            public void directionRequested(Direction direction) {
                handleDirection(direction);
            }

            @Override
            public void pauseRequested() {
                handlePause();
            }

            @Override
            public void restartRequested() {
                handleRestart();
            }
        });
        this.sidebar = new SidebarPanel();
        this.timer = new Timer(model.tickDelayMs(), event -> onTick());
        timer.setCoalesce(true);

        buildLayout();
        loadInitialScores();
        refresh();
        timer.start();
    }

    private static Path resolveScoresPath() {
        String override = System.getProperty("orchard.snake.scores");
        if (override != null && !override.isBlank()) {
            return Paths.get(override.trim());
        }
        return Paths.get("data", "highscores.csv");
    }

    private void buildLayout() {
        JPanel root = new JPanel(null);
        root.setBackground(GameTheme.NIGHT);
        root.setOpaque(true);
        root.setPreferredSize(new Dimension(CONTENT_WIDTH, CONTENT_HEIGHT));

        Dimension boardSize = gamePanel.getPreferredSize();
        int bodyTop = PAD + HEADER_HEIGHT + HEADER_GAP;
        int sidebarLeft = PAD + boardSize.width + COLUMN_GAP;

        header.setBounds(PAD, PAD, CONTENT_WIDTH - 2 * PAD, HEADER_HEIGHT);
        gamePanel.setBounds(PAD, bodyTop, boardSize.width, boardSize.height);
        sidebar.setBounds(sidebarLeft, bodyTop, SidebarPanel.WIDTH, SidebarPanel.HEIGHT);

        root.add(header);
        root.add(gamePanel);
        root.add(sidebar);
        setContentPane(root);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                gamePanel.requestFocusInWindow();
            }

            @Override
            public void windowGainedFocus(WindowEvent event) {
                gamePanel.requestFocusInWindow();
            }

            @Override
            public void windowClosing(WindowEvent event) {
                timer.stop();
                sound.close();
                dispose();
                System.exit(0);
            }
        });
    }

    private void loadInitialScores() {
        try {
            sidebar.setScores(highScores.load());
        } catch (RuntimeException e) {
            sidebar.setScores(java.util.List.of());
        }
    }

    private void handleDirection(Direction direction) {
        GameState before = model.state();
        if (!model.requestDirection(direction)) {
            return;
        }
        if (before == GameState.READY) {
            sound.play(SoundPlayer.Effect.START);
            applyTimerDelay();
            timer.restart();
        }
        refresh();
    }

    private void handlePause() {
        GameState state = model.state();
        if (state != GameState.RUNNING && state != GameState.PAUSED) {
            return;
        }
        model.togglePause();
        sound.play(SoundPlayer.Effect.PAUSE);
        refresh();
    }

    private void handleRestart() {
        model.restart();
        runRecorded = false;
        gamePanel.setResultRank(0);
        sound.play(SoundPlayer.Effect.START);
        applyTimerDelay();
        timer.restart();
        refresh();
    }

    private void onTick() {
        if (model.state() != GameState.RUNNING) {
            return;
        }
        TickResult result = model.tick();
        if (result.ateFood()) {
            sound.play(SoundPlayer.Effect.EAT);
        }
        if (result.gameOver()) {
            timer.stop();
            sound.play(model.won() ? SoundPlayer.Effect.LEVEL_UP : SoundPlayer.Effect.GAME_OVER);
            recordRunOnce();
        } else if (result.leveledUp()) {
            sound.play(SoundPlayer.Effect.LEVEL_UP);
            applyTimerDelay();
        }
        refresh();
    }

    private void recordRunOnce() {
        if (runRecorded) {
            return;
        }
        runRecorded = true;
        try {
            HighScoreManager.RecordResult result = highScores.record(model.score(), model.level());
            gamePanel.setResultRank(result.rank());
            sidebar.setScores(result.scores());
        } catch (RuntimeException e) {
            // High scores are best-effort: a failed write must not break the game-over screen.
            gamePanel.setResultRank(0);
        }
    }

    private void applyTimerDelay() {
        int delay = model.tickDelayMs();
        timer.setDelay(delay);
        timer.setInitialDelay(delay);
    }

    private void refresh() {
        sidebar.updateRun(model);
        switch (model.state()) {
            case READY -> header.setStatus("Ready", GameTheme.GOLD);
            case RUNNING -> header.setStatus("Running", GameTheme.SNAKE_BODY);
            case PAUSED -> header.setStatus("Paused", GameTheme.GOLD);
            case GAME_OVER -> {
                if (model.won()) {
                    header.setStatus("Orchard full", GameTheme.GOLD);
                } else {
                    header.setStatus("Game over", GameTheme.FOOD);
                }
            }
        }
        gamePanel.repaint();
    }

    /** Header strip: logo mark, game title and the current state pill. */
    private static final class HeaderPanel extends JPanel {
        private String statusText = "Ready";
        private Color statusDot = GameTheme.GOLD;

        HeaderPanel() {
            setOpaque(false);
        }

        void setStatus(String text, Color dot) {
            if (text.equals(statusText) && dot.equals(statusDot)) {
                return;
            }
            statusText = text;
            statusDot = dot;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                GameTheme.antialias(g);

                // Logo mark
                RoundRectangle2D logo = new RoundRectangle2D.Double(0.75, 10.75, 39.5, 39.5, 13, 13);
                g.setColor(GameTheme.KEYCAP);
                g.fill(logo);
                g.setColor(GameTheme.LINE);
                g.setStroke(new BasicStroke(1.4f));
                g.draw(logo);
                g.setFont(GameTheme.displayFont(22f, Font.BOLD));
                g.setColor(GameTheme.GOLD);
                FontMetrics logoMetrics = g.getFontMetrics();
                String mark = "S";
                float markX = (float) (0.75 + (39.5 - logoMetrics.stringWidth(mark)) / 2.0);
                float markY = (float) (10.75 + (39.5 - logoMetrics.getHeight()) / 2.0 + logoMetrics.getAscent());
                g.drawString(mark, markX, markY);

                // Title and subtitle
                g.setFont(GameTheme.displayFont(24f, Font.BOLD));
                g.setColor(GameTheme.TEXT);
                g.drawString("Orchard Snake", 54, 29);
                g.setFont(GameTheme.bodyFont(12f, Font.PLAIN));
                g.setColor(GameTheme.MUTED);
                g.drawString("ENSTA OOP TP5", 55, 47);

                // State pill on the right
                g.setFont(GameTheme.bodyFont(13f, Font.BOLD));
                FontMetrics fm = g.getFontMetrics();
                double pillH = 30;
                double pillW = fm.stringWidth(statusText) + 36;
                double px = getWidth() - pillW;
                double py = 15;
                RoundRectangle2D pill = new RoundRectangle2D.Double(px, py, pillW, pillH, pillH, pillH);
                g.setColor(GameTheme.PANEL);
                g.fill(pill);
                g.setColor(GameTheme.LINE);
                g.setStroke(new BasicStroke(1.3f));
                g.draw(pill);
                g.setColor(statusDot);
                g.fill(new Ellipse2D.Double(px + 14, py + pillH / 2.0 - 4, 8, 8));
                g.setColor(GameTheme.TEXT);
                double baseline = py + (pillH - fm.getHeight()) / 2.0 + fm.getAscent();
                g.drawString(statusText, (float) (px + 27), (float) baseline);
            } finally {
                g.dispose();
            }
        }
    }
}
