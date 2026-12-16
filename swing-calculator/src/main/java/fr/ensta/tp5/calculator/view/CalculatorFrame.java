package fr.ensta.tp5.calculator.view;

import fr.ensta.tp5.calculator.model.CalculationEntry;
import fr.ensta.tp5.calculator.model.CalculatorEngine;
import fr.ensta.tp5.calculator.model.Operator;
import fr.ensta.tp5.calculator.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.util.Optional;

/**
 * Main window and controller. It owns the engine and the passive views, maps
 * button commands and keyboard events onto engine calls, and refreshes the
 * readout. No arithmetic happens here.
 */
public final class CalculatorFrame extends JFrame {

    private static final String TITLE = "Calculator | ENSTA OOP TP5";
    private static final String READY_STATUS = "Ready";
    private static final String ERROR_HINT = "Press C or type a number to start over.";

    private final CalculatorEngine engine = new CalculatorEngine();
    private final DisplayPanel displayPanel = new DisplayPanel();
    private final ButtonPanel buttonPanel;
    private final HistoryPanel historyPanel;
    private final KeyEventDispatcher keyDispatcher = this::dispatchKey;
    private boolean keyDispatcherInstalled;
    private boolean swallowNextTyped;
    private String status = READY_STATUS;

    public CalculatorFrame() {
        super(TITLE);
        buttonPanel = new ButtonPanel(this::handleAction);
        historyPanel = new HistoryPanel(this::recallEntry);

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(860, 640));
        setContentPane(buildContentPane());
        setSize(960, 720);
        setLocationRelativeTo(null);
        refreshDisplay();
    }

    // ------------------------------------------------------------------ layout

    private JPanel buildContentPane() {
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(ThemeManager.INK);
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildWorkspace(), BorderLayout.CENTER);
        return root;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.add(new LogoMark(), BorderLayout.WEST);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 0));
        titles.setOpaque(false);
        JLabel title = new JLabel("Calculator");
        title.setFont(ThemeManager.ui(Font.BOLD, 26));
        title.setForeground(ThemeManager.TEXT);
        JLabel subtitle = new JLabel("ENSTA OOP TP5");
        subtitle.setFont(ThemeManager.ui(Font.PLAIN, 12));
        subtitle.setForeground(ThemeManager.MUTED);
        titles.add(title);
        titles.add(subtitle);
        brand.add(titles, BorderLayout.CENTER);

        JPanel ready = new JPanel(new GridBagLayout());
        ready.setOpaque(false);
        JPanel readyRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        readyRow.setOpaque(false);
        readyRow.add(new ReadyDot());
        JLabel readyLabel = new JLabel("Keyboard ready");
        readyLabel.setFont(ThemeManager.ui(Font.PLAIN, 13));
        readyLabel.setForeground(ThemeManager.MUTED);
        readyRow.add(readyLabel);
        ready.add(readyRow);

        header.add(brand, BorderLayout.WEST);
        header.add(ready, BorderLayout.EAST);
        return header;
    }

    private JComponent buildWorkspace() {
        JPanel calculatorColumn = new JPanel(new BorderLayout(0, 14));
        calculatorColumn.setOpaque(false);
        calculatorColumn.add(displayPanel, BorderLayout.NORTH);
        calculatorColumn.add(buttonPanel, BorderLayout.CENTER);

        JLabel keyHint = new JLabel("Keys: 0–9   +  −  ×  ÷   Enter =   Backspace   Esc clear   F9 ±");
        keyHint.setFont(ThemeManager.ui(Font.PLAIN, 12));
        keyHint.setForeground(ThemeManager.MUTED);
        keyHint.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        calculatorColumn.add(keyHint, BorderLayout.SOUTH);

        JPanel workspace = new JPanel(new BorderLayout(22, 0));
        workspace.setOpaque(false);
        workspace.add(calculatorColumn, BorderLayout.CENTER);
        workspace.add(historyPanel, BorderLayout.EAST);
        return workspace;
    }

    // -------------------------------------------------------------- controller

    private void handleAction(String command) {
        if (command.startsWith(ButtonPanel.DIGIT_PREFIX)) {
            int digit = Integer.parseInt(command.substring(ButtonPanel.DIGIT_PREFIX.length()));
            engine.inputDigit(digit);
            status = READY_STATUS;
        } else if (command.startsWith(ButtonPanel.OPERATOR_PREFIX)) {
            String operatorName = command.substring(ButtonPanel.OPERATOR_PREFIX.length());
            engine.chooseOperator(Operator.valueOf(operatorName));
            status = READY_STATUS;
        } else {
            switch (command) {
                case ButtonPanel.DECIMAL -> {
                    engine.inputDecimal();
                    status = READY_STATUS;
                }
                case ButtonPanel.TOGGLE_SIGN -> {
                    engine.toggleSign();
                    status = READY_STATUS;
                }
                case ButtonPanel.PERCENT -> {
                    engine.percent();
                    status = READY_STATUS;
                }
                case ButtonPanel.BACKSPACE -> {
                    engine.backspace();
                    status = READY_STATUS;
                }
                case ButtonPanel.CLEAR -> {
                    engine.clear();
                    status = READY_STATUS;
                }
                case ButtonPanel.EQUALS -> handleEquals();
                default -> {
                    return; // Unknown commands are ignored rather than crashing.
                }
            }
        }
        refreshDisplay();
    }

    private void handleEquals() {
        Optional<CalculationEntry> entry = engine.evaluate();
        if (engine.isError()) {
            return; // The error hint is derived in refreshDisplay().
        }
        if (entry.isPresent()) {
            historyPanel.addEntry(entry.get());
            status = "Result saved to history";
        } else if (engine.hasPendingOperator()) {
            status = "Enter the second number";
        } else {
            status = READY_STATUS;
        }
    }

    private void recallEntry(CalculationEntry entry) {
        if (engine.recall(entry.result())) {
            status = "Recalled from history";
        }
        refreshDisplay();
    }

    private void refreshDisplay() {
        String hint = engine.isError() ? ERROR_HINT : status;
        displayPanel.showState(engine.getDisplay(), engine.getExpression(), hint, engine.isError());
    }

    // ----------------------------------------------------------------- keyboard

    @Override
    public void addNotify() {
        super.addNotify();
        if (!keyDispatcherInstalled) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyDispatcher);
            keyDispatcherInstalled = true;
        }
    }

    @Override
    public void dispose() {
        uninstallKeyboard();
        super.dispose();
    }

    private void uninstallKeyboard() {
        if (keyDispatcherInstalled) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyDispatcher);
            keyDispatcherInstalled = false;
        }
    }

    /**
     * Captures calculator keys before the focused component sees them, so the
     * keypad works no matter whether a button or the history list has focus.
     *
     * <p>Keys that have stable virtual-key codes (numpad, Enter, Backspace,
     * Escape, Delete, F9) are handled on {@code KEY_PRESSED}. Printable
     * characters are handled on {@code KEY_TYPED}, where Java guarantees the
     * produced character regardless of keyboard layout. A typed event that is
     * the twin of an already-handled press is swallowed so nothing fires twice.</p>
     */
    private boolean dispatchKey(KeyEvent event) {
        if (!isActive() || !isShowing() || event.isConsumed()) {
            return false;
        }
        if (event.getID() == KeyEvent.KEY_PRESSED) {
            swallowNextTyped = false;
            if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
                return false; // Leave system and window shortcuts alone.
            }
            String command = commandForKeyPress(event.getKeyCode());
            if (command == null) {
                return false;
            }
            buttonPanel.trigger(command);
            swallowNextTyped = true;
            return true;
        }
        if (event.getID() == KeyEvent.KEY_TYPED) {
            if (swallowNextTyped) {
                swallowNextTyped = false;
                return true;
            }
            if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
                return false;
            }
            String command = commandForTypedChar(event.getKeyChar(), event.isShiftDown());
            if (command == null) {
                return false;
            }
            buttonPanel.trigger(command);
            return true;
        }
        return false;
    }

    private String commandForKeyPress(int code) {
        if (code >= KeyEvent.VK_NUMPAD0 && code <= KeyEvent.VK_NUMPAD9) {
            return ButtonPanel.digitCommand(code - KeyEvent.VK_NUMPAD0);
        }
        return switch (code) {
            case KeyEvent.VK_ADD -> ButtonPanel.operatorCommand(Operator.ADD);
            case KeyEvent.VK_SUBTRACT -> ButtonPanel.operatorCommand(Operator.SUBTRACT);
            case KeyEvent.VK_MULTIPLY -> ButtonPanel.operatorCommand(Operator.MULTIPLY);
            case KeyEvent.VK_DIVIDE -> ButtonPanel.operatorCommand(Operator.DIVIDE);
            case KeyEvent.VK_DECIMAL, KeyEvent.VK_SEPARATOR -> ButtonPanel.DECIMAL;
            case KeyEvent.VK_ENTER -> ButtonPanel.EQUALS;
            case KeyEvent.VK_BACK_SPACE -> ButtonPanel.BACKSPACE;
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_DELETE -> ButtonPanel.CLEAR;
            case KeyEvent.VK_F9 -> ButtonPanel.TOGGLE_SIGN;
            default -> null;
        };
    }

    private String commandForTypedChar(char character, boolean shiftDown) {
        if (character >= '0' && character <= '9') {
            return ButtonPanel.digitCommand(character - '0');
        }
        return switch (character) {
            // French AZERTY top row. Some Windows/Java combinations report the
            // unshifted symbol even while Shift is held, so both forms are mapped.
            case '&' -> ButtonPanel.digitCommand(1);
            case 'é', 'É' -> ButtonPanel.digitCommand(2);
            case '"' -> ButtonPanel.digitCommand(3);
            case '\'' -> ButtonPanel.digitCommand(4);
            case '(' -> ButtonPanel.digitCommand(5);
            case '-' -> shiftDown ? ButtonPanel.digitCommand(6) : ButtonPanel.operatorCommand(Operator.SUBTRACT);
            case 'è', 'È' -> ButtonPanel.digitCommand(7);
            case '_' -> ButtonPanel.digitCommand(8);
            case 'ç', 'Ç' -> ButtonPanel.digitCommand(9);
            case 'à', 'À' -> ButtonPanel.digitCommand(0);
            case '.', ',' -> ButtonPanel.DECIMAL;
            case '+' -> ButtonPanel.operatorCommand(Operator.ADD);
            case '−' -> ButtonPanel.operatorCommand(Operator.SUBTRACT);
            case '*', '×' -> ButtonPanel.operatorCommand(Operator.MULTIPLY);
            case '/', '÷' -> ButtonPanel.operatorCommand(Operator.DIVIDE);
            case '=' -> shiftDown ? ButtonPanel.operatorCommand(Operator.ADD) : ButtonPanel.EQUALS;
            case '%' -> ButtonPanel.PERCENT;
            default -> null;
        };
    }

    // ------------------------------------------------------------------ details

    /** Rounded square mark with a painted equals sign. */
    private static final class LogoMark extends JComponent {

        private LogoMark() {
            setPreferredSize(new Dimension(42, 42));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            ThemeManager.enableAntialiasing(g2);
            int size = Math.min(getWidth(), getHeight());
            g2.setColor(ThemeManager.PERIWINKLE);
            g2.fillRoundRect(0, 0, size - 1, size - 1, 14, 14);
            g2.setColor(ThemeManager.ON_PERIWINKLE);
            g2.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = Math.round(size * 0.29f);
            int right = Math.round(size * 0.71f);
            int middle = size / 2;
            g2.drawLine(left, middle - 5, right, middle - 5);
            g2.drawLine(left, middle + 5, right, middle + 5);
            g2.dispose();
        }
    }

    /** Mint indicator dot beside the header status. */
    private static final class ReadyDot extends JComponent {

        private ReadyDot() {
            setPreferredSize(new Dimension(8, 18));
            setMinimumSize(new Dimension(8, 18));
            setMaximumSize(new Dimension(8, 18));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            ThemeManager.enableAntialiasing(g2);
            g2.setColor(ThemeManager.MINT);
            int dot = 8;
            g2.fillOval(0, (getHeight() - dot) / 2, dot, dot);
            g2.dispose();
        }
    }
}
