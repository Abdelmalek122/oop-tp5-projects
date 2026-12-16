package fr.ensta.tp5.calculator;

import fr.ensta.tp5.calculator.theme.ThemeManager;
import fr.ensta.tp5.calculator.view.CalculatorFrame;

import javax.swing.SwingUtilities;

/**
 * Entry point: applies text antialiasing settings, installs the theme, and
 * opens the calculator on the Swing event dispatch thread.
 */
public final class CalculatorApp {

    private CalculatorApp() {
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            ThemeManager.install();
            new CalculatorFrame().setVisible(true);
        });
    }
}
