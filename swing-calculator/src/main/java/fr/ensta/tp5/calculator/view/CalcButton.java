package fr.ensta.tp5.calculator.view;

import fr.ensta.tp5.calculator.theme.ButtonRole;
import fr.ensta.tp5.calculator.theme.ThemeManager;

import javax.swing.JButton;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * Hand-painted rounded button. States are drawn explicitly (rest, hover,
 * pressed, disabled, keyboard focus) and a short Swing {@link Timer} drives a
 * flash-plus-scale press animation. Keyboard presses animate too because the
 * animation listens to the button model rather than only to the mouse.
 */
public final class CalcButton extends JButton {

    private static final int ARC = 22;
    private static final int ANIMATION_FRAMES = 12;
    private static final int FRAME_DELAY_MS = 15;

    private final ButtonRole role;
    private final Timer animationTimer;
    private int animationFrame = ANIMATION_FRAMES;
    private boolean wasPressed;

    public CalcButton(String text, ButtonRole role, int fontSize, int fontStyle) {
        super(text);
        this.role = role;
        this.animationTimer = new Timer(FRAME_DELAY_MS, event -> advanceAnimation());

        setFont(ThemeManager.ui(fontStyle, fontSize));
        setForeground(ThemeManager.roleForeground(role));
        setBorder(null);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(96, 64));

        getModel().addChangeListener(event -> {
            boolean pressed = getModel().isPressed();
            if (pressed && !wasPressed) {
                startPressAnimation();
            }
            wasPressed = pressed;
            repaint();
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
    }

    public ButtonRole role() {
        return role;
    }

    private void startPressAnimation() {
        if (animationTimer.isRunning()) {
            animationTimer.stop();
        }
        animationFrame = 0;
        animationTimer.start();
        repaint();
    }

    private void advanceAnimation() {
        animationFrame++;
        if (animationFrame >= ANIMATION_FRAMES) {
            animationFrame = ANIMATION_FRAMES;
            animationTimer.stop();
        }
        repaint();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(enabled
                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                : Cursor.getDefaultCursor());
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        ThemeManager.enableAntialiasing(g2);

        int width = getWidth();
        int height = getHeight();
        float progress = animationFrame / (float) ANIMATION_FRAMES;
        float flash = 1f - progress;
        float scale = 1f - 0.055f * (float) Math.sin(Math.PI * progress);

        Color base = ThemeManager.roleBackground(role);
        Color foreground = ThemeManager.roleForeground(role);
        Color surface;

        if (!isEnabled()) {
            surface = ThemeManager.mix(base, ThemeManager.PANEL, 0.60f);
            foreground = ThemeManager.mix(foreground, ThemeManager.PANEL, 0.55f);
        } else if (getModel().isPressed()) {
            surface = ThemeManager.mix(base, Color.BLACK, 0.16f);
        } else if (getModel().isRollover()) {
            surface = ThemeManager.mix(base, Color.WHITE, 0.11f);
        } else {
            surface = base;
        }
        if (isEnabled() && flash > 0f) {
            surface = ThemeManager.mix(surface, Color.WHITE, 0.34f * flash);
        }

        double centerX = width / 2.0;
        double centerY = height / 2.0;
        g2.translate(centerX, centerY);
        g2.scale(scale, scale);
        g2.translate(-centerX, -centerY);

        int inset = 3;
        int buttonWidth = width - inset * 2;
        int buttonHeight = height - inset * 2;
        if (buttonWidth <= 0 || buttonHeight <= 0) {
            g2.dispose();
            return;
        }

        // Soft resting shadow gives the key a little physical depth.
        if (isEnabled() && !getModel().isPressed()) {
            g2.setColor(ThemeManager.withAlpha(Color.BLACK, 55));
            g2.fillRoundRect(inset, inset + 2, buttonWidth, buttonHeight, ARC, ARC);
        }

        g2.setColor(surface);
        g2.fillRoundRect(inset, inset, buttonWidth, buttonHeight, ARC, ARC);

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(ThemeManager.withAlpha(Color.WHITE, isEnabled() ? 34 : 14));
        g2.drawRoundRect(inset, inset, buttonWidth, buttonHeight, ARC, ARC);

        if (isFocusOwner()) {
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(ThemeManager.FOCUS_RING);
            g2.drawRoundRect(1, 1, width - 3, height - 3, ARC + 4, ARC + 4);
        }

        g2.setFont(getFont());
        FontMetrics metrics = g2.getFontMetrics();
        String text = getText();
        int textX = (width - metrics.stringWidth(text)) / 2;
        int textY = (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(foreground);
        g2.drawString(text, textX, textY);

        g2.dispose();
    }

    @Override
    public void removeNotify() {
        animationTimer.stop();
        super.removeNotify();
    }
}
