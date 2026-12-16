package fr.ensta.tp5.snake.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** "Orchard After Dark" palette, font fallbacks and shared painting helpers. */
public final class GameTheme {

    public static final Color NIGHT = new Color(0x0D1A18);
    public static final Color PANEL = new Color(0x132823);
    public static final Color BOARD_A = new Color(0x0F231F);
    public static final Color BOARD_B = new Color(0x112621);
    public static final Color LINE = new Color(0x26483F);
    public static final Color TEXT = new Color(0xF3E9D2);
    public static final Color MUTED = new Color(0x8FA99F);
    public static final Color SNAKE_HEAD = new Color(0xD8F3A3);
    public static final Color SNAKE_BODY = new Color(0x7BC98C);
    public static final Color SNAKE_TAIL = new Color(0x3E8F70);
    public static final Color FOOD = new Color(0xF26D5B);
    public static final Color FOOD_DARK = new Color(0xB84A3F);
    public static final Color LEAF = new Color(0x9BD17A);
    public static final Color OBSTACLE = new Color(0x47566B);
    public static final Color OBSTACLE_LIGHT = new Color(0x66758F);
    public static final Color OBSTACLE_DARK = new Color(0x2F3B4C);
    public static final Color GOLD = new Color(0xF2C14E);
    public static final Color KEYCAP = new Color(0x1B3A33);

    private GameTheme() {
    }

    /** Enables text antialiasing; call once before building the first Swing component. */
    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
    }

    public static Font displayFont(float size, int style) {
        return new Font(pick("Bahnschrift", "Trebuchet MS", "Segoe UI", Font.SANS_SERIF), style, Math.round(size));
    }

    public static Font displayFont(int size, int style) {
        return displayFont((float) size, style);
    }

    public static Font bodyFont(float size, int style) {
        return new Font(pick("Segoe UI", "DejaVu Sans", Font.SANS_SERIF), style, Math.round(size));
    }

    public static Font bodyFont(int size, int style) {
        return bodyFont((float) size, style);
    }

    public static Font monoFont(float size, int style) {
        return new Font(pick("Cascadia Mono", "Consolas", Font.MONOSPACED), style, Math.round(size));
    }

    public static Font monoFont(int size, int style) {
        return monoFont((float) size, style);
    }

    public static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    public static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static Color mix(Color from, Color to, double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * clamped);
        int g = (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * clamped);
        int b = (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * clamped);
        return new Color(r, g, b);
    }

    /** Paints a rounded card with a thin border. */
    public static void card(Graphics2D g, double x, double y, double w, double h, double arc,
                            Color fill, Color border, float borderWidth) {
        RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, h, arc, arc);
        g.setColor(fill);
        g.fill(shape);
        if (border != null) {
            g.setColor(border);
            g.setStroke(new java.awt.BasicStroke(borderWidth));
            g.draw(shape);
        }
    }

    /**
     * Paints a small two-tone keycap and returns its total width. The label is centred
     * in the chosen font; {@code height} includes the little drop shadow.
     */
    public static double keycap(Graphics2D g, Font font, String label, double x, double y, double height) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        double width = Math.max(height, fm.stringWidth(label) + height * 0.62);
        double baseHeight = height - 3.0;

        // drop shadow
        g.setColor(alpha(NIGHT, 230));
        g.fill(new RoundRectangle2D.Double(x, y + 3.0, width, baseHeight, 8, 8));
        // cap
        RoundRectangle2D cap = new RoundRectangle2D.Double(x, y, width, baseHeight, 8, 8);
        g.setColor(KEYCAP);
        g.fill(cap);
        g.setColor(alpha(TEXT, 26));
        g.fill(new RoundRectangle2D.Double(x + 2.0, y + 1.5, width - 4.0, baseHeight * 0.42, 6, 6));
        g.setColor(LINE);
        g.setStroke(new java.awt.BasicStroke(1.2f));
        g.draw(cap);

        g.setColor(TEXT);
        double baseline = y + (baseHeight - fm.getHeight()) / 2.0 + fm.getAscent();
        g.drawString(label, (float) (x + (width - fm.stringWidth(label)) / 2.0), (float) baseline);
        return width;
    }

    private static String pick(String... candidates) {
        Set<String> available = AvailableFamilies.HOLDER;
        for (String name : candidates) {
            if (available.contains(name)) {
                return name;
            }
        }
        return candidates[candidates.length - 1];
    }

    /** Lazy holder so font discovery only happens when a view actually needs it. */
    private static final class AvailableFamilies {
        static final Set<String> HOLDER = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
    }
}
