package fr.ensta.tp5.calculator.theme;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Single source of truth for the calculator's palette, typography, and shared
 * painting helpers. The look is a late-night desk instrument: ink-blue
 * surfaces, warm apricot operators, periwinkle equals, and mint live accents.
 */
public final class ThemeManager {

    public static final Color INK = new Color(0x0F1420);
    public static final Color PANEL = new Color(0x171E2D);
    public static final Color RAISED = new Color(0x212A3D);
    public static final Color LINE = new Color(0x303B52);
    public static final Color TEXT = new Color(0xF4F1E8);
    public static final Color MUTED = new Color(0x96A3BA);
    public static final Color APRICOT = new Color(0xF3A35C);
    public static final Color ON_APRICOT = new Color(0x1B1308);
    public static final Color PERIWINKLE = new Color(0x8B80F9);
    public static final Color ON_PERIWINKLE = new Color(0x0D0B24);
    public static final Color CORAL = new Color(0xF27D8A);
    public static final Color MINT = new Color(0x6FE3C1);
    public static final Color FOCUS_RING = new Color(0xC9C4FF);

    public static final Color UTILITY_SURFACE = new Color(0x2A354D);
    public static final Color UTILITY_TEXT = new Color(0xE2E8F5);
    public static final Color DANGER_SURFACE = new Color(0x3B2230);

    public static final Color ROW = new Color(0x1E2739);
    public static final Color ROW_HOVER = new Color(0x26324A);
    public static final Color ROW_SELECTED = new Color(0x2D2D5C);
    public static final Color SCROLL_THUMB = new Color(0x3A4763);

    private static final String UI_FAMILY = firstAvailable(
            "Segoe UI", "SF Pro Text", "Inter", "DejaVu Sans", "SansSerif");
    private static final String MONO_FAMILY = firstAvailable(
            "Cascadia Mono", "Consolas", "JetBrains Mono", "DejaVu Sans Mono", "Monospaced");
    private static final String SYMBOL_FAMILY = firstAvailable(
            "Segoe UI Symbol", "Segoe UI Emoji", "DejaVu Sans", "SansSerif");

    private ThemeManager() {
    }

    /** Installs base Swing defaults before any component is created. */
    public static void install() {
        UIManager.put("Panel.background", INK);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Label.font", ui(Font.PLAIN, 13));
        UIManager.put("Button.font", ui(Font.BOLD, 13));
        UIManager.put("Button.background", RAISED);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("ScrollPane.background", PANEL);
        UIManager.put("Viewport.background", PANEL);
        UIManager.put("List.background", PANEL);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", ROW_SELECTED);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("ToolTip.background", RAISED);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.font", ui(Font.PLAIN, 12));
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", ui(Font.PLAIN, 14));
        UIManager.put("OptionPane.buttonFont", ui(Font.BOLD, 13));
        UIManager.put("ScrollBar.width", 8);
        UIManager.put("ScrollBar.background", PANEL);
        UIManager.put("ScrollBar.foreground", SCROLL_THUMB);
    }

    public static Font ui(int style, int size) {
        return new Font(UI_FAMILY, style, size);
    }

    public static Font mono(int style, int size) {
        return new Font(MONO_FAMILY, style, size);
    }

    /** Font used for symbols that the UI family may not contain (for example ⌫). */
    public static Font symbol(int style, int size) {
        return new Font(SYMBOL_FAMILY, style, size);
    }

    public static Color roleBackground(ButtonRole role) {
        return switch (role) {
            case DIGIT -> RAISED;
            case UTILITY -> UTILITY_SURFACE;
            case DANGER -> DANGER_SURFACE;
            case OPERATOR -> APRICOT;
            case EQUALS -> PERIWINKLE;
        };
    }

    public static Color roleForeground(ButtonRole role) {
        return switch (role) {
            case DIGIT -> TEXT;
            case UTILITY -> UTILITY_TEXT;
            case DANGER -> CORAL;
            case OPERATOR -> ON_APRICOT;
            case EQUALS -> ON_PERIWINKLE;
        };
    }

    public static Color mix(Color from, Color to, float ratio) {
        float clamped = Math.max(0f, Math.min(1f, ratio));
        int red = Math.round(from.getRed() + (to.getRed() - from.getRed()) * clamped);
        int green = Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * clamped);
        int blue = Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * clamped);
        return new Color(red, green, blue);
    }

    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static void enableAntialiasing(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /** Paints a rounded card background; components call this before their children. */
    public static void paintCard(Graphics2D graphics, int width, int height, int radius, Color fill, Color border) {
        enableAntialiasing(graphics);
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.setColor(fill);
        graphics.fillRoundRect(0, 0, width - 1, height - 1, radius, radius);
        graphics.setColor(border);
        graphics.drawRoundRect(0, 0, width - 1, height - 1, radius, radius);
    }

    private static String firstAvailable(String... candidates) {
        String fallback = candidates[candidates.length - 1];
        try {
            Set<String> available = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (int i = 0; i < candidates.length - 1; i++) {
                if (available.contains(candidates[i])) {
                    return candidates[i];
                }
            }
        } catch (RuntimeException ignored) {
            // Headless or restricted environment: the logical fallback always exists.
        }
        return fallback;
    }
}
