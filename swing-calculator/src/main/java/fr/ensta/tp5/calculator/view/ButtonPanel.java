package fr.ensta.tp5.calculator.view;

import fr.ensta.tp5.calculator.model.Operator;
import fr.ensta.tp5.calculator.theme.ButtonRole;
import fr.ensta.tp5.calculator.theme.ThemeManager;

import javax.swing.JPanel;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The 5 × 4 keypad. Layout is a {@link GridLayout}; every key fires a string
 * action command through an {@code ActionListener}, which the frame's
 * controller translates into engine calls. Keyboard shortcuts reuse the same
 * buttons through {@link #trigger(String)} so their press animation matches
 * mouse input.
 */
public final class ButtonPanel extends JPanel {

    public static final String DIGIT_PREFIX = "digit:";
    public static final String OPERATOR_PREFIX = "operator:";
    public static final String DECIMAL = "decimal";
    public static final String TOGGLE_SIGN = "toggle-sign";
    public static final String PERCENT = "percent";
    public static final String CLEAR = "clear";
    public static final String BACKSPACE = "backspace";
    public static final String EQUALS = "equals";

    private final Map<String, CalcButton> buttonsByCommand = new HashMap<>();

    public ButtonPanel(Consumer<String> onAction) {
        super(new GridLayout(5, 4, 10, 10));
        Objects.requireNonNull(onAction, "onAction");
        setOpaque(false);

        addKey("C", CLEAR, ButtonRole.DANGER, 21, Font.BOLD, "Clear", onAction);
        CalcButton backspace = addKey("⌫", BACKSPACE, ButtonRole.UTILITY, 22, Font.PLAIN, "Backspace", onAction);
        backspace.setFont(ThemeManager.symbol(Font.PLAIN, 22));
        addKey("%", PERCENT, ButtonRole.UTILITY, 21, Font.PLAIN, "Percent", onAction);
        addKey("÷", operatorCommand(Operator.DIVIDE), ButtonRole.OPERATOR, 27, Font.BOLD, "Divide", onAction);

        addKey("7", digitCommand(7), ButtonRole.DIGIT, 25, Font.PLAIN, "Seven", onAction);
        addKey("8", digitCommand(8), ButtonRole.DIGIT, 25, Font.PLAIN, "Eight", onAction);
        addKey("9", digitCommand(9), ButtonRole.DIGIT, 25, Font.PLAIN, "Nine", onAction);
        addKey("×", operatorCommand(Operator.MULTIPLY), ButtonRole.OPERATOR, 25, Font.BOLD, "Multiply", onAction);

        addKey("4", digitCommand(4), ButtonRole.DIGIT, 25, Font.PLAIN, "Four", onAction);
        addKey("5", digitCommand(5), ButtonRole.DIGIT, 25, Font.PLAIN, "Five", onAction);
        addKey("6", digitCommand(6), ButtonRole.DIGIT, 25, Font.PLAIN, "Six", onAction);
        addKey("−", operatorCommand(Operator.SUBTRACT), ButtonRole.OPERATOR, 27, Font.BOLD, "Subtract", onAction);

        addKey("1", digitCommand(1), ButtonRole.DIGIT, 25, Font.PLAIN, "One", onAction);
        addKey("2", digitCommand(2), ButtonRole.DIGIT, 25, Font.PLAIN, "Two", onAction);
        addKey("3", digitCommand(3), ButtonRole.DIGIT, 25, Font.PLAIN, "Three", onAction);
        addKey("+", operatorCommand(Operator.ADD), ButtonRole.OPERATOR, 27, Font.BOLD, "Add", onAction);

        addKey("±", TOGGLE_SIGN, ButtonRole.UTILITY, 22, Font.PLAIN, "Toggle sign", onAction);
        addKey("0", digitCommand(0), ButtonRole.DIGIT, 25, Font.PLAIN, "Zero", onAction);
        addKey(".", DECIMAL, ButtonRole.DIGIT, 26, Font.PLAIN, "Decimal point", onAction);
        addKey("=", EQUALS, ButtonRole.EQUALS, 28, Font.BOLD, "Equals", onAction);
    }

    public static String digitCommand(int digit) {
        return DIGIT_PREFIX + digit;
    }

    public static String operatorCommand(Operator operator) {
        return OPERATOR_PREFIX + operator.name();
    }

    /**
     * Simulates a press of the key mapped to {@code command} (used by the
     * keyboard dispatcher). The button's own ActionListener does the work.
     */
    public void trigger(String command) {
        CalcButton button = buttonsByCommand.get(command);
        if (button != null && button.isEnabled()) {
            button.doClick(0);
        }
    }

    private CalcButton addKey(String label, String command, ButtonRole role, int fontSize, int fontStyle,
                              String accessibleName, Consumer<String> onAction) {
        CalcButton button = new CalcButton(label, role, fontSize, fontStyle);
        button.setActionCommand(command);
        button.getAccessibleContext().setAccessibleName(accessibleName);
        button.addActionListener(event -> onAction.accept(command));
        buttonsByCommand.put(command, button);
        add(button);
        return button;
    }
}
