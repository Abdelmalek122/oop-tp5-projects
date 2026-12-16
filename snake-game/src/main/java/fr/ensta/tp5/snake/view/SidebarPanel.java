package fr.ensta.tp5.snake.view;

import fr.ensta.tp5.snake.model.GameModel;
import fr.ensta.tp5.snake.score.HighScore;
import fr.ensta.tp5.snake.theme.GameTheme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Right-hand column: live run stats, top-five table and keycap controls. */
public final class SidebarPanel extends JPanel {

    public static final int WIDTH = 322;
    public static final int HEIGHT = 532;

    private final ScoreCard scoreCard = new ScoreCard();
    private final HighScoresCard highScoresCard = new HighScoresCard();
    private final ControlsCard controlsCard = new ControlsCard();

    public SidebarPanel() {
        setLayout(null);
        setOpaque(false);
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        scoreCard.setBounds(0, 0, WIDTH, 152);
        highScoresCard.setBounds(0, 164, WIDTH, 210);
        controlsCard.setBounds(0, 386, WIDTH, 146);
        add(scoreCard);
        add(highScoresCard);
        add(controlsCard);
    }

    /** Refreshes the score card from the model. */
    public void updateRun(GameModel model) {
        scoreCard.setRun(model.score(), model.level(), model.snake().length(),
                model.foodsEatenInLevel(), model.level() >= GameModel.MAX_LEVEL);
    }

    /** Refreshes the leaderboard card. */
    public void setScores(List<HighScore> scores) {
        highScoresCard.setScores(scores);
    }

    /** Shared rounded panel painting for the three cards. */
    private abstract static class Card extends JPanel {
        Card() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                GameTheme.antialias(g);
                GameTheme.card(g, 0.75, 0.75, getWidth() - 1.5, getHeight() - 1.5, 22,
                        GameTheme.PANEL, GameTheme.LINE, 1.3f);
                paintContent(g);
            } finally {
                g.dispose();
            }
        }

        protected abstract void paintContent(Graphics2D g);
    }

    private static final class ScoreCard extends Card {
        private final Font labelFont = GameTheme.bodyFont(12.5f, Font.BOLD);
        private final Font scoreFont = GameTheme.displayFont(42f, Font.BOLD);
        private final Font badgeFont = GameTheme.monoFont(12f, Font.BOLD);
        private final Font statFont = GameTheme.bodyFont(13f, Font.PLAIN);
        private final Font statStrongFont = GameTheme.bodyFont(13f, Font.BOLD);

        private int score;
        private int level = 1;
        private int length = 3;
        private int foodsInLevel;
        private boolean maxLevel;

        void setRun(int score, int level, int length, int foodsInLevel, boolean maxLevel) {
            this.score = score;
            this.level = level;
            this.length = length;
            this.foodsInLevel = foodsInLevel;
            this.maxLevel = maxLevel;
            repaint();
        }

        @Override
        protected void paintContent(Graphics2D g) {
            int width = getWidth();

            g.setFont(labelFont);
            g.setColor(GameTheme.MUTED);
            g.drawString("Score", 18, 29);

            paintLevelBadge(g, width);

            g.setFont(scoreFont);
            g.setColor(GameTheme.GOLD);
            g.drawString(Integer.toString(score), 18, 82);

            g.setColor(GameTheme.alpha(GameTheme.LINE, 150));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(18, 93, width - 18, 93);

            // Stats row: length on the left, level progress on the right
            g.setFont(statFont);
            FontMetrics fm = g.getFontMetrics();
            g.setColor(GameTheme.MUTED);
            String lengthLabel = "Length ";
            g.drawString(lengthLabel, 18, 112);
            int labelWidth = fm.stringWidth(lengthLabel);
            g.setFont(statStrongFont);
            g.setColor(GameTheme.TEXT);
            g.drawString(Integer.toString(length), 18 + labelWidth, 112);

            String progress = maxLevel ? "Max level" : "Next level " + foodsInLevel + "/" + GameModel.FOODS_PER_LEVEL;
            FontMetrics strongMetrics = g.getFontMetrics();
            g.setColor(maxLevel ? GameTheme.GOLD : GameTheme.TEXT);
            g.drawString(progress, width - 18 - strongMetrics.stringWidth(progress), 112);

            // Progress bar toward the next level
            double trackX = 18;
            double trackY = 125;
            double trackW = width - 36;
            double trackH = 8;
            RoundRectangle2D track = new RoundRectangle2D.Double(trackX, trackY, trackW, trackH, trackH, trackH);
            g.setColor(GameTheme.KEYCAP);
            g.fill(track);
            double ratio = maxLevel ? 1.0 : Math.min(1.0, Math.max(0.0, foodsInLevel / (double) GameModel.FOODS_PER_LEVEL));
            if (ratio > 0) {
                double fillW = Math.max(trackH, trackW * ratio);
                RoundRectangle2D fill = new RoundRectangle2D.Double(trackX, trackY, fillW, trackH, trackH, trackH);
                g.setPaint(new GradientPaint((float) trackX, 0f, GameTheme.SNAKE_TAIL,
                        (float) (trackX + trackW), 0f, GameTheme.SNAKE_HEAD));
                g.fill(fill);
            }
        }

        private void paintLevelBadge(Graphics2D g, int width) {
            String text = "Lv " + level;
            g.setFont(badgeFont);
            FontMetrics fm = g.getFontMetrics();
            double badgeW = fm.stringWidth(text) + 22;
            double badgeH = 24;
            double x = width - 18 - badgeW;
            double y = 14;
            RoundRectangle2D pill = new RoundRectangle2D.Double(x, y, badgeW, badgeH, badgeH, badgeH);
            g.setColor(GameTheme.KEYCAP);
            g.fill(pill);
            g.setColor(GameTheme.GOLD);
            g.setStroke(new BasicStroke(1.2f));
            g.draw(pill);
            double baseline = y + (badgeH - fm.getHeight()) / 2.0 + fm.getAscent();
            g.drawString(text, (float) (x + 11), (float) baseline);
        }
    }

    private static final class HighScoresCard extends Card {
        private static final DateTimeFormatter DATE_FORMAT =
                DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

        private final Font titleFont = GameTheme.displayFont(16f, Font.BOLD);
        private final Font tagFont = GameTheme.monoFont(11f, Font.BOLD);
        private final Font rankFont = GameTheme.monoFont(12.5f, Font.BOLD);
        private final Font scoreFont = GameTheme.monoFont(13.5f, Font.BOLD);
        private final Font metaFont = GameTheme.monoFont(11.5f, Font.PLAIN);
        private final Font emptyTitleFont = GameTheme.bodyFont(13.5f, Font.BOLD);
        private final Font emptyBodyFont = GameTheme.bodyFont(12.5f, Font.PLAIN);

        private List<HighScore> scores = List.of();

        void setScores(List<HighScore> scores) {
            this.scores = List.copyOf(scores);
            repaint();
        }

        @Override
        protected void paintContent(Graphics2D g) {
            int width = getWidth();
            g.setFont(titleFont);
            g.setColor(GameTheme.TEXT);
            g.drawString("High scores", 18, 30);

            g.setFont(tagFont);
            g.setColor(GameTheme.MUTED);
            FontMetrics tagMetrics = g.getFontMetrics();
            g.drawString("TOP 5", width - 18 - tagMetrics.stringWidth("TOP 5"), 29);

            if (scores.isEmpty()) {
                paintEmptyState(g, width);
                return;
            }

            double rowHeight = 29;
            double firstBaseline = 66;
            for (int i = 0; i < scores.size(); i++) {
                HighScore entry = scores.get(i);
                double baseline = firstBaseline + i * rowHeight;

                if (i == 0) {
                    RoundRectangle2D highlight = new RoundRectangle2D.Double(
                            12, baseline - 18.5, width - 24, 25, 10, 10);
                    g.setColor(GameTheme.alpha(GameTheme.GOLD, 22));
                    g.fill(highlight);
                }

                g.setFont(rankFont);
                g.setColor(i == 0 ? GameTheme.GOLD : GameTheme.MUTED);
                g.drawString(Integer.toString(i + 1), 20, (float) baseline);

                g.setFont(scoreFont);
                g.setColor(GameTheme.TEXT);
                FontMetrics scoreMetrics = g.getFontMetrics();
                String scoreText = Integer.toString(entry.score());
                g.drawString(scoreText, (float) (98 - scoreMetrics.stringWidth(scoreText)), (float) baseline);

                g.setFont(metaFont);
                g.setColor(GameTheme.MUTED);
                g.drawString("Level " + entry.level(), 116, (float) baseline);

                String dateText = DATE_FORMAT.format(entry.date());
                FontMetrics metaMetrics = g.getFontMetrics();
                g.drawString(dateText, (float) (width - 20 - metaMetrics.stringWidth(dateText)), (float) baseline);
            }
        }

        private void paintEmptyState(Graphics2D g, int width) {
            g.setFont(emptyTitleFont);
            g.setColor(GameTheme.TEXT);
            FontMetrics titleMetrics = g.getFontMetrics();
            String line1 = "No runs yet";
            g.drawString(line1, (width - titleMetrics.stringWidth(line1)) / 2f, 112f);

            g.setFont(emptyBodyFont);
            g.setColor(GameTheme.MUTED);
            FontMetrics bodyMetrics = g.getFontMetrics();
            String line2 = "Your best five will land here.";
            g.drawString(line2, (width - bodyMetrics.stringWidth(line2)) / 2f, 134f);
        }
    }

    private static final class ControlsCard extends Card {
        private final Font titleFont = GameTheme.displayFont(16f, Font.BOLD);
        private final Font keycapFont = GameTheme.bodyFont(12f, Font.BOLD);
        private final Font labelFont = GameTheme.bodyFont(12.5f, Font.PLAIN);

        @Override
        protected void paintContent(Graphics2D g) {
            g.setFont(titleFont);
            g.setColor(GameTheme.TEXT);
            g.drawString("Controls", 18, 28);

            drawControlLabel(g, "Move · arrows work too", drawKeys(g, 42, "W", "A", "S", "D"), 42);
            drawControlLabel(g, "Pause or resume", drawKeys(g, 72, "P"), 72);
            drawControlLabel(g, "Restart run", drawKeys(g, 102, "R"), 102);
        }

        private double drawKeys(Graphics2D g, double top, String... keys) {
            double x = 18;
            for (String key : keys) {
                x += GameTheme.keycap(g, keycapFont, key, x, top, 23) + 3;
            }
            return x + 5;
        }

        private void drawControlLabel(Graphics2D g, String text, double x, double top) {
            g.setFont(labelFont);
            g.setColor(GameTheme.TEXT);
            FontMetrics fm = g.getFontMetrics();
            double baseline = top + (23 - 3 - fm.getHeight()) / 2.0 + fm.getAscent();
            g.drawString(text, (float) x, (float) baseline);
        }
    }
}
