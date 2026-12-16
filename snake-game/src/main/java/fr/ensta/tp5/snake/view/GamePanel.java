package fr.ensta.tp5.snake.view;

import fr.ensta.tp5.snake.model.Cell;
import fr.ensta.tp5.snake.model.Direction;
import fr.ensta.tp5.snake.model.Food;
import fr.ensta.tp5.snake.model.GameModel;
import fr.ensta.tp5.snake.model.GameState;
import fr.ensta.tp5.snake.model.Obstacle;
import fr.ensta.tp5.snake.model.Snake;
import fr.ensta.tp5.snake.theme.GameTheme;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Objects;

/**
 * Passive board view: paints the orchard grid, stones, fruit, snake and overlays with
 * Graphics2D, and forwards arrow/WASD/P/R key presses to an {@link InputListener}.
 */
public final class GamePanel extends JPanel {

    public static final int CELL_SIZE = 28;
    public static final int FRAME = 14;
    private static final int CARD_ARC = 26;
    private static final int BOARD_ARC = 18;
    private static final int OVERLAY_WIDTH = 380;

    /** Input events forwarded to the controller. */
    public interface InputListener {
        void directionRequested(Direction direction);

        void pauseRequested();

        void restartRequested();
    }

    private record KeyHint(String key, String label) {
    }

    private final GameModel model;
    private final InputListener listener;
    private final int boardX;
    private final int boardY;
    private final int boardWidth;
    private final int boardHeight;
    private final Timer pulseTimer;
    private int resultRank;

    private final Font kickerFont = GameTheme.monoFont(11.5f, Font.BOLD);
    private final Font titleFont = GameTheme.displayFont(28f, Font.BOLD);
    private final Font bodyFont = GameTheme.bodyFont(14f, Font.PLAIN);
    private final Font scoreFont = GameTheme.monoFont(15f, Font.BOLD);
    private final Font noteFont = GameTheme.bodyFont(13.5f, Font.BOLD);
    private final Font hintFont = GameTheme.bodyFont(13f, Font.PLAIN);
    private final Font keycapFont = GameTheme.bodyFont(13f, Font.BOLD);

    public GamePanel(GameModel model, InputListener listener) {
        this.model = Objects.requireNonNull(model, "model");
        this.listener = Objects.requireNonNull(listener, "listener");
        this.boardX = FRAME;
        this.boardY = FRAME;
        this.boardWidth = model.cols() * CELL_SIZE;
        this.boardHeight = model.rows() * CELL_SIZE;

        setPreferredSize(new Dimension(boardWidth + FRAME * 2, boardHeight + FRAME * 2));
        setOpaque(false);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                handleKey(event);
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                requestFocusInWindow();
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                repaint();
            }
        });

        // Smooth fruit pulse and tongue flicker, independent of the game tick.
        pulseTimer = new Timer(40, event -> repaint());
        pulseTimer.setCoalesce(true);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        pulseTimer.start();
    }

    @Override
    public void removeNotify() {
        pulseTimer.stop();
        super.removeNotify();
    }

    /** Shows the leaderboard placement on the Game Over card; 0 hides the note. */
    public void setResultRank(int rank) {
        this.resultRank = Math.max(0, rank);
        repaint();
    }

    private void handleKey(KeyEvent event) {
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
            return;
        }
        // Key codes cover arrows and both QWERTY WASD and AZERTY ZQSD physical positions.
        Direction direction = switch (event.getKeyCode()) {
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_Z -> Direction.UP;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> Direction.DOWN;
            case KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_Q -> Direction.LEFT;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> Direction.RIGHT;
            default -> null;
        };
        if (direction != null) {
            listener.directionRequested(direction);
            event.consume();
            return;
        }
        switch (event.getKeyCode()) {
            case KeyEvent.VK_P -> {
                listener.pauseRequested();
                event.consume();
            }
            case KeyEvent.VK_R -> {
                listener.restartRequested();
                event.consume();
            }
            default -> {
                // Other keys are ignored.
            }
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            GameTheme.antialias(g);
            paintFrame(g);
            Shape outerClip = g.getClip();
            RoundRectangle2D boardShape = new RoundRectangle2D.Double(
                    boardX, boardY, boardWidth, boardHeight, BOARD_ARC, BOARD_ARC);
            g.clip(boardShape);
            paintBoard(g);
            paintFoodAndObstacles(g);
            paintSnake(g, System.currentTimeMillis());
            paintOverlay(g);
            g.setClip(outerClip);
        } finally {
            g.dispose();
        }
    }

    private void paintFrame(Graphics2D g) {
        double inset = 0.75;
        RoundRectangle2D frame = new RoundRectangle2D.Double(
                inset, inset, getWidth() - inset * 2, getHeight() - inset * 2, CARD_ARC, CARD_ARC);
        g.setColor(GameTheme.PANEL);
        g.fill(frame);
        boolean focused = hasFocus();
        g.setColor(focused ? GameTheme.GOLD : GameTheme.LINE);
        g.setStroke(new BasicStroke(focused ? 2.2f : 1.4f));
        g.draw(frame);
    }

    private void paintBoard(Graphics2D g) {
        for (int row = 0; row < model.rows(); row++) {
            for (int col = 0; col < model.cols(); col++) {
                g.setColor(((col + row) & 1) == 0 ? GameTheme.BOARD_A : GameTheme.BOARD_B);
                g.fillRect(boardX + col * CELL_SIZE, boardY + row * CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }
    }

    private void paintFoodAndObstacles(Graphics2D g) {
        for (Obstacle obstacle : model.obstacles()) {
            paintObstacle(g, obstacle.cell());
        }
        Food food = model.food();
        if (food != null) {
            paintFood(g, food.cell(), System.currentTimeMillis());
        }
    }

    private void paintObstacle(Graphics2D g, Cell cell) {
        double x = boardX + cell.col() * CELL_SIZE;
        double y = boardY + cell.row() * CELL_SIZE;
        g.setColor(GameTheme.alpha(GameTheme.NIGHT, 150));
        g.fill(new RoundRectangle2D.Double(x + 4.5, y + 5.5, 21, 21, 14, 14));
        RoundRectangle2D stone = new RoundRectangle2D.Double(x + 3.5, y + 3.0, 21, 21, 14, 14);
        g.setColor(GameTheme.OBSTACLE);
        g.fill(stone);
        g.setColor(GameTheme.OBSTACLE_DARK);
        g.setStroke(new BasicStroke(1.3f));
        g.draw(stone);
        g.setColor(GameTheme.alpha(GameTheme.OBSTACLE_LIGHT, 235));
        g.fill(new RoundRectangle2D.Double(x + 6.5, y + 6.0, 9.5, 3.6, 4, 4));
        g.setColor(GameTheme.alpha(GameTheme.OBSTACLE_DARK, 220));
        g.fill(new RoundRectangle2D.Double(x + 13.0, y + 18.3, 8.5, 2.6, 3, 3));
    }

    private void paintFood(Graphics2D g, Cell cell, long now) {
        double cx = boardX + cell.col() * CELL_SIZE + CELL_SIZE / 2.0;
        double cy = boardY + cell.row() * CELL_SIZE + CELL_SIZE / 2.0;
        double pulse = 0.5 + 0.5 * Math.sin(now / 260.0);

        // Pulsing halo
        double haloRadius = 10.0 + pulse * 3.6;
        g.setColor(GameTheme.alpha(GameTheme.FOOD, (int) Math.round(26 + pulse * 32)));
        g.fill(new Ellipse2D.Double(cx - haloRadius, cy - haloRadius, haloRadius * 2, haloRadius * 2));

        // Leaf, slightly rotated, behind the berry
        AffineTransform saved = g.getTransform();
        g.rotate(Math.toRadians(-35), cx + 3.2, cy - 8.2 - pulse * 0.5);
        g.setColor(GameTheme.LEAF);
        g.fill(new Ellipse2D.Double(cx - 0.2, cy - 10.4 - pulse * 0.5, 7.0, 3.8));
        g.setTransform(saved);

        // Berry body
        double radius = 7.7;
        double berryCy = cy + 1.0;
        Ellipse2D berry = new Ellipse2D.Double(cx - radius, berryCy - radius, radius * 2, radius * 2);
        g.setColor(GameTheme.FOOD);
        g.fill(berry);
        Shape savedClip = g.getClip();
        g.clip(berry);
        g.setColor(GameTheme.FOOD_DARK);
        g.fill(new Ellipse2D.Double(cx - 2.5, berryCy + 1.0, radius * 1.7, radius * 1.5));
        g.setColor(GameTheme.alpha(Color.WHITE, 135));
        g.fill(new Ellipse2D.Double(cx - 4.6, berryCy - 5.0, 4.4, 3.0));
        g.setClip(savedClip);
    }

    private void paintSnake(Graphics2D g, long now) {
        Snake snake = model.snake();
        List<Cell> body = snake.body();
        int count = body.size();
        for (int i = count - 1; i >= 0; i--) {
            Cell cell = body.get(i);
            double t = count == 1 ? 0.0 : i / (double) (count - 1);
            double inset = i == 0 ? 1.2 : 2.2 + t * 2.8;
            double size = CELL_SIZE - inset * 2;
            double arc = i == 0 ? 26 : Math.max(12, 22 - t * 8);
            double x = boardX + cell.col() * CELL_SIZE + inset;
            double y = boardY + cell.row() * CELL_SIZE + inset;

            g.setColor(GameTheme.alpha(GameTheme.NIGHT, 110));
            g.fill(new RoundRectangle2D.Double(x, y + 1.8, size, size, arc, arc));

            RoundRectangle2D segment = new RoundRectangle2D.Double(x, y, size, size, arc, arc);
            g.setColor(segmentColor(t));
            g.fill(segment);
            g.setColor(GameTheme.alpha(Color.WHITE, i == 0 ? 55 : 26));
            g.fill(new RoundRectangle2D.Double(x + 3.2, y + 2.6, size - 6.4, Math.max(2.5, size * 0.22), 8, 8));
        }
        paintHeadDetails(g, body.get(0), snake.direction(), now);
    }

    private void paintHeadDetails(Graphics2D g, Cell head, Direction direction, long now) {
        double cx = boardX + head.col() * CELL_SIZE + CELL_SIZE / 2.0;
        double cy = boardY + head.row() * CELL_SIZE + CELL_SIZE / 2.0;
        double dx = direction.dx();
        double dy = direction.dy();
        double px = -dy;
        double py = dx;

        // Flicking coral tongue while running
        if (model.state() == GameState.RUNNING && (now / 130) % 3 != 0) {
            double sx = cx + dx * 11.5;
            double sy = cy + dy * 11.5;
            double ex = cx + dx * 19.0;
            double ey = cy + dy * 19.0;
            g.setColor(GameTheme.FOOD);
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(sx, sy, ex, ey));
            g.draw(new Line2D.Double(ex, ey, ex + dx * 4.2 + px * 3.0, ey + dy * 4.2 + py * 3.0));
            g.draw(new Line2D.Double(ex, ey, ex + dx * 4.2 - px * 3.0, ey + dy * 4.2 - py * 3.0));
        }

        // Eyes oriented to the travel direction
        double forward = 4.6;
        double side = 5.0;
        double eyeRadius = 2.7;
        for (int sign : new int[]{-1, 1}) {
            double ex = cx + dx * forward + px * side * sign;
            double ey = cy + dy * forward + py * side * sign;
            g.setColor(GameTheme.NIGHT);
            g.fill(new Ellipse2D.Double(ex - eyeRadius, ey - eyeRadius, eyeRadius * 2, eyeRadius * 2));
            g.setColor(GameTheme.alpha(Color.WHITE, 215));
            double glintRadius = 0.95;
            double gx = ex + dx * 0.9 + px * 0.35 * sign;
            double gy = ey + dy * 0.9 + py * 0.35 * sign - 0.35;
            g.fill(new Ellipse2D.Double(gx - glintRadius, gy - glintRadius, glintRadius * 2, glintRadius * 2));
        }
    }

    private static Color segmentColor(double t) {
        if (t <= 0.5) {
            return GameTheme.mix(GameTheme.SNAKE_HEAD, GameTheme.SNAKE_BODY, t / 0.5);
        }
        return GameTheme.mix(GameTheme.SNAKE_BODY, GameTheme.SNAKE_TAIL, (t - 0.5) / 0.5);
    }

    private void paintOverlay(Graphics2D g) {
        GameState state = model.state();
        if (state == GameState.RUNNING) {
            return;
        }
        g.setColor(GameTheme.alpha(GameTheme.NIGHT, 180));
        g.fillRect(boardX, boardY, boardWidth, boardHeight);
        switch (state) {
            case READY -> paintReady(g);
            case PAUSED -> paintPaused(g);
            case GAME_OVER -> paintGameOver(g);
            default -> {
                // RUNNING already returned.
            }
        }
    }

    private double overlayCenterX() {
        return boardX + boardWidth / 2.0;
    }

    private double overlayTop(double height) {
        return boardY + (boardHeight - height) / 2.0;
    }

    private void paintOverlayCard(Graphics2D g, double top, double height) {
        double x = overlayCenterX() - OVERLAY_WIDTH / 2.0;
        g.setColor(GameTheme.alpha(Color.BLACK, 95));
        g.fill(new RoundRectangle2D.Double(x, top + 8, OVERLAY_WIDTH, height, 24, 24));
        GameTheme.card(g, x + 0.75, top + 0.75, OVERLAY_WIDTH - 1.5, height - 1.5, 24,
                GameTheme.PANEL, GameTheme.LINE, 1.4f);
    }

    private void paintReady(Graphics2D g) {
        double height = 176;
        double top = overlayTop(height);
        double cx = overlayCenterX();
        paintOverlayCard(g, top, height);
        drawCentered(g, "READY", kickerFont, GameTheme.GOLD, cx, top + 36);
        drawCentered(g, "Ready when you are", titleFont, GameTheme.TEXT, cx, top + 76);
        drawCentered(g, "Press an arrow key or WASD to start.", bodyFont, GameTheme.MUTED, cx, top + 104);
        drawKeycapHints(g, cx, top + 128, new String[]{"↑", "↓", "←", "→"}, new String[]{"W", "A", "S", "D"});
    }

    private void paintPaused(Graphics2D g) {
        double height = 190;
        double top = overlayTop(height);
        double cx = overlayCenterX();
        paintOverlayCard(g, top, height);
        drawCentered(g, "PAUSED", kickerFont, GameTheme.GOLD, cx, top + 36);
        drawCentered(g, "Paused", titleFont, GameTheme.TEXT, cx, top + 76);
        drawCentered(g, "Press P to resume your run.", bodyFont, GameTheme.MUTED, cx, top + 104);
        drawHintGroups(g, cx, top + 130, new KeyHint("P", "Resume"), new KeyHint("R", "Restart"));
    }

    private void paintGameOver(Graphics2D g) {
        boolean won = model.won();
        boolean hasNote = resultRank > 0;
        double height = hasNote ? 208 : 184;
        double top = overlayTop(height);
        double cx = overlayCenterX();

        paintOverlayCard(g, top, height);
        drawCentered(g, won ? "ORCHARD CLEARED" : "RUN ENDED", kickerFont,
                won ? GameTheme.GOLD : GameTheme.FOOD, cx, top + 36);
        drawCentered(g, won ? "Orchard full!" : "Game over", titleFont, GameTheme.TEXT, cx, top + 76);
        drawCentered(g, "Score " + model.score() + "  ·  Level " + model.level(),
                scoreFont, GameTheme.TEXT, cx, top + 105);
        if (hasNote) {
            String note = resultRank == 1 ? "New best score!" : "Top-5 score — #" + resultRank;
            drawCentered(g, note, noteFont, GameTheme.GOLD, cx, top + 128);
        }
        drawHintGroups(g, cx, top + height - 24 - 27, new KeyHint("R", "Play again"));
    }

    private void drawKeycapHints(Graphics2D g, double centerX, double top, String[]... groups) {
        g.setFont(keycapFont);
        FontMetrics fm = g.getFontMetrics();
        double keyGap = 4;
        double groupGap = 16;
        double total = groupGap * (groups.length - 1);
        for (String[] group : groups) {
            for (int i = 0; i < group.length; i++) {
                total += keycapWidth(fm, group[i], 27) + (i > 0 ? keyGap : 0);
            }
        }
        double x = centerX - total / 2.0;
        for (String[] group : groups) {
            for (String key : group) {
                x += GameTheme.keycap(g, keycapFont, key, x, top, 27) + keyGap;
            }
            x += groupGap - keyGap;
        }
    }

    private void drawHintGroups(Graphics2D g, double centerX, double top, KeyHint... hints) {
        g.setFont(keycapFont);
        FontMetrics capMetrics = g.getFontMetrics();
        g.setFont(hintFont);
        FontMetrics labelMetrics = g.getFontMetrics();
        double capHeight = 27;
        double labelGap = 8;
        double groupGap = 20;
        double total = groupGap * (hints.length - 1);
        for (KeyHint hint : hints) {
            total += keycapWidth(capMetrics, hint.key(), capHeight);
            if (!hint.label().isEmpty()) {
                total += labelGap + labelMetrics.stringWidth(hint.label());
            }
        }
        double x = centerX - total / 2.0;
        for (KeyHint hint : hints) {
            x += GameTheme.keycap(g, keycapFont, hint.key(), x, top, capHeight);
            if (!hint.label().isEmpty()) {
                x += labelGap;
                g.setFont(hintFont);
                g.setColor(GameTheme.TEXT);
                double baseline = top + (capHeight - 3 - labelMetrics.getHeight()) / 2.0 + labelMetrics.getAscent();
                g.drawString(hint.label(), (float) x, (float) baseline);
                x += labelMetrics.stringWidth(hint.label());
            }
            x += groupGap;
        }
    }

    private static double keycapWidth(FontMetrics metrics, String key, double height) {
        return Math.max(height, metrics.stringWidth(key) + height * 0.62);
    }

    private static void drawCentered(Graphics2D g, String text, Font font, Color color,
                                     double centerX, double baseline) {
        g.setFont(font);
        g.setColor(color);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (float) (centerX - metrics.stringWidth(text) / 2.0), (float) baseline);
    }
}
