package fr.ensta.tp5.calculator.view;

import fr.ensta.tp5.calculator.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Objects;

/**
 * Calculator readout card: the live expression, a non-editable
 * {@link JTextField} for the main display, and a status line with a coloured
 * indicator dot. The display font shrinks automatically so long results and
 * error messages never get clipped.
 */
public final class DisplayPanel extends JPanel {

    private static final int CARD_RADIUS = 26;
    private static final int[] DISPLAY_FONT_SIZES = {46, 42, 38, 34, 30, 26, 22, 20};
    private static final int FALLBACK_MEASURE_WIDTH = 520;

    private final JLabel expressionLabel = new JLabel(" ");
    private final JTextField displayField = new JTextField("0");
    private final JLabel statusLabel = new JLabel("Ready");
    private final StatusDot statusDot = new StatusDot(ThemeManager.MINT);
    private boolean error;

    public DisplayPanel() {
        super(new BorderLayout(0, 4));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 14, 24));

        expressionLabel.setFont(ThemeManager.mono(Font.PLAIN, 16));
        expressionLabel.setForeground(ThemeManager.MUTED);
        expressionLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        expressionLabel.setPreferredSize(new Dimension(10, 24));

        displayField.setEditable(false);
        displayField.setFocusable(false);
        displayField.setOpaque(false);
        displayField.setBorder(null);
        displayField.setHorizontalAlignment(SwingConstants.RIGHT);
        displayField.setForeground(ThemeManager.TEXT);
        displayField.setFont(ThemeManager.mono(Font.BOLD, 46));
        displayField.setHighlighter(null);
        displayField.setCursor(null);
        displayField.getAccessibleContext().setAccessibleName("Calculator display");

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statusRow.setOpaque(false);
        statusRow.add(statusDot);
        statusLabel.setFont(ThemeManager.ui(Font.PLAIN, 13));
        statusLabel.setForeground(ThemeManager.MUTED);
        statusRow.add(statusLabel);

        add(expressionLabel, BorderLayout.NORTH);
        add(displayField, BorderLayout.CENTER);
        add(statusRow, BorderLayout.SOUTH);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                fitDisplayFont();
            }
        });
    }

    /**
     * Updates every visual part of the readout in one call.
     */
    public void showState(String displayText, String expressionText, String statusText, boolean isError) {
        Objects.requireNonNull(displayText, "displayText");
        this.error = isError;

        displayField.setText(displayText);
        expressionLabel.setText(expressionText == null || expressionText.isBlank() ? " " : expressionText);
        statusLabel.setText(statusText == null ? "" : statusText);

        displayField.setForeground(error ? ThemeManager.CORAL : ThemeManager.TEXT);
        expressionLabel.setForeground(error ? ThemeManager.CORAL : ThemeManager.MUTED);
        statusLabel.setForeground(error ? ThemeManager.CORAL : ThemeManager.MUTED);
        statusDot.setDotColor(error ? ThemeManager.CORAL : ThemeManager.MINT);
        fitDisplayFont();
        repaint();
    }

    private void fitDisplayFont() {
        String text = displayField.getText();
        if (text == null || text.isEmpty()) {
            text = "0";
        }
        int availableWidth = displayField.getWidth() - 8;
        if (availableWidth < 80) {
            availableWidth = FALLBACK_MEASURE_WIDTH;
        }
        Font chosen = ThemeManager.mono(Font.BOLD, DISPLAY_FONT_SIZES[DISPLAY_FONT_SIZES.length - 1]);
        for (int size : DISPLAY_FONT_SIZES) {
            Font candidate = ThemeManager.mono(Font.BOLD, size);
            if (displayField.getFontMetrics(candidate).stringWidth(text) <= availableWidth) {
                chosen = candidate;
                break;
            }
        }
        if (!chosen.equals(displayField.getFont())) {
            displayField.setFont(chosen);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        Color border = error ? ThemeManager.mix(ThemeManager.LINE, ThemeManager.CORAL, 0.55f) : ThemeManager.LINE;
        ThemeManager.paintCard(g2, getWidth(), getHeight(), CARD_RADIUS, ThemeManager.PANEL, border);
        g2.dispose();
        super.paintComponent(graphics);
    }

    /** Small coloured dot used as the live status indicator. */
    private static final class StatusDot extends JComponent {

        private Color dotColor;

        private StatusDot(Color dotColor) {
            this.dotColor = dotColor;
            setPreferredSize(new Dimension(8, 18));
            setMinimumSize(new Dimension(8, 18));
            setMaximumSize(new Dimension(8, 18));
        }

        private void setDotColor(Color dotColor) {
            this.dotColor = dotColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            ThemeManager.enableAntialiasing(g2);
            g2.setColor(dotColor);
            int dot = 8;
            g2.fillOval(0, (getHeight() - dot) / 2, dot, dot);
            g2.dispose();
        }
    }
}
