package fr.ensta.tp5.calculator.model;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Pure calculator state machine. It contains no Swing code so every rule can
 * be tested in isolation.
 *
 * <p>Numbers are held as {@link BigDecimal} values and only rounded when they
 * are shown. Calculation is immediate (left to right), like a desk calculator;
 * chained operations are parenthesised in the expression so the history stays
 * unambiguous.</p>
 */
public final class CalculatorEngine {

    public static final String DIVISION_BY_ZERO = "Cannot divide by zero";
    public static final String INVALID_INPUT = "Invalid input";

    private static final MathContext WORK_CONTEXT = MathContext.DECIMAL128;
    private static final MathContext DISPLAY_CONTEXT = new MathContext(12, RoundingMode.HALF_UP);
    private static final int MAX_ENTRY_DIGITS = 15;
    private static final int MAX_PLAIN_RESULT_LENGTH = 16;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private String display = "0";
    private String expression = "";
    private String errorMessage;

    private BigDecimal accumulator;
    private Operator pending;
    private String leftExpression = "";

    private boolean startNewEntry = true;
    private boolean operandReady;
    private boolean justEvaluated;

    private Operator lastOperator;
    private BigDecimal lastOperand;
    private String lastOperandText = "";

    // ------------------------------------------------------------------ inputs

    public void inputDigit(int digit) {
        if (digit < 0 || digit > 9) {
            return;
        }
        if (errorMessage != null || justEvaluated) {
            resetForFreshEntry();
        }
        if (startNewEntry) {
            display = Integer.toString(digit);
            startNewEntry = false;
            operandReady = false;
            return;
        }
        if (countDigits(display) >= MAX_ENTRY_DIGITS) {
            return;
        }
        if (display.equals("0")) {
            display = Integer.toString(digit);
        } else if (display.equals("-0")) {
            display = "-" + digit;
        } else {
            display = display + digit;
        }
    }

    public void inputDecimal() {
        if (errorMessage != null || justEvaluated) {
            resetForFreshEntry();
        }
        if (startNewEntry) {
            display = "0.";
            startNewEntry = false;
            operandReady = false;
        } else if (!display.contains(".")) {
            display = display + ".";
        }
    }

    public void toggleSign() {
        if (errorMessage != null || isZeroDisplay()) {
            return;
        }
        if (justEvaluated) {
            display = negate(display);
            expression = "";
            return;
        }
        if (pending != null && startNewEntry && !operandReady) {
            // While waiting for the second operand, ± turns the displayed value
            // into that operand instead of silently editing the locked left side.
            display = negate(display);
            operandReady = true;
            return;
        }
        display = negate(display);
    }

    public void percent() {
        if (errorMessage != null) {
            return;
        }
        if (pending != null && startNewEntry && !operandReady) {
            display = "0";
            operandReady = true;
            return;
        }
        BigDecimal current = parseDisplay();
        if (current == null) {
            return;
        }
        display = formatValue(current.divide(HUNDRED, WORK_CONTEXT));
        startNewEntry = true;
        operandReady = pending != null;
        if (justEvaluated) {
            expression = "";
        }
    }

    public void backspace() {
        if (errorMessage != null || startNewEntry) {
            return;
        }
        if (display.length() <= 1 || (display.length() == 2 && display.startsWith("-"))) {
            display = "0";
            startNewEntry = true;
            operandReady = false;
            return;
        }
        display = display.substring(0, display.length() - 1);
        if (display.equals("-0")) {
            display = "0";
        }
    }

    public void clear() {
        resetForFreshEntry();
    }

    public void chooseOperator(Operator operator) {
        if (operator == null || errorMessage != null) {
            return;
        }
        if (pending == null) {
            BigDecimal value = parseDisplay();
            if (value == null) {
                return;
            }
            accumulator = value;
            leftExpression = operandText(display);
            pending = operator;
            startNewEntry = true;
            operandReady = false;
            justEvaluated = false;
            lastOperator = null;
            lastOperand = null;
            lastOperandText = "";
            expression = leftExpression + " " + operator.symbol();
            return;
        }
        if (startNewEntry && !operandReady) {
            // No right operand yet: simply swap the pending operator.
            pending = operator;
            expression = leftExpression + " " + operator.symbol();
            return;
        }
        BigDecimal right = parseDisplay();
        if (right == null) {
            return;
        }
        String rightText = operandText(display);
        String completed = leftExpression + " " + pending.symbol() + " " + rightText;
        BigDecimal result = compute(pending, accumulator, right, completed + " =");
        if (result == null) {
            return;
        }
        leftExpression = "(" + completed + ")";
        accumulator = result;
        pending = operator;
        display = formatValue(result);
        expression = leftExpression + " " + operator.symbol();
        startNewEntry = true;
        operandReady = false;
        justEvaluated = false;
        lastOperator = null;
        lastOperand = null;
        lastOperandText = "";
    }

    /**
     * Evaluates the pending operation, or repeats the last one after a result.
     *
     * @return the history entry when a calculation was performed; empty when the
     *         key is not meaningful in the current state or an error occurred
     */
    public Optional<CalculationEntry> evaluate() {
        if (errorMessage != null) {
            return Optional.empty();
        }
        if (pending != null) {
            if (startNewEntry && !operandReady) {
                return Optional.empty();
            }
            BigDecimal right = parseDisplay();
            if (right == null) {
                return Optional.empty();
            }
            String rightText = operandText(display);
            Operator operator = pending;
            BigDecimal left = accumulator;
            String completed = leftExpression + " " + operator.symbol() + " " + rightText;
            BigDecimal result = compute(operator, left, right, completed + " =");
            if (result == null) {
                return Optional.empty();
            }
            String resultText = formatValue(result);
            display = resultText;
            expression = completed + " =";
            lastOperator = operator;
            lastOperand = right;
            lastOperandText = rightText;
            pending = null;
            accumulator = null;
            leftExpression = "";
            startNewEntry = true;
            operandReady = false;
            justEvaluated = true;
            return Optional.of(new CalculationEntry(completed, resultText));
        }
        if (!justEvaluated || lastOperator == null) {
            return Optional.empty();
        }
        BigDecimal left = parseDisplay();
        if (left == null) {
            return Optional.empty();
        }
        String leftText = operandText(display);
        String completed = leftText + " " + lastOperator.symbol() + " " + lastOperandText;
        BigDecimal result = compute(lastOperator, left, lastOperand, completed + " =");
        if (result == null) {
            return Optional.empty();
        }
        String resultText = formatValue(result);
        display = resultText;
        expression = completed + " =";
        return Optional.of(new CalculationEntry(completed, resultText));
    }

    /**
     * Recalls a value from history into a clean calculator state.
     *
     * @return {@code true} if the value was accepted; malformed text enters the
     *         error state instead of throwing
     */
    public boolean recall(String value) {
        if (value == null || value.isBlank()) {
            enterError(INVALID_INPUT, "");
            return false;
        }
        BigDecimal parsed = tryParse(value.trim());
        if (parsed == null) {
            enterError(INVALID_INPUT, "");
            return false;
        }
        resetForFreshEntry();
        display = formatValue(parsed);
        return true;
    }

    // ----------------------------------------------------------------- outputs

    public String getDisplay() {
        return display;
    }

    public String getExpression() {
        return expression;
    }

    public boolean isError() {
        return errorMessage != null;
    }

    public boolean hasPendingOperator() {
        return pending != null;
    }

    // ---------------------------------------------------------------- internals

    private void resetForFreshEntry() {
        display = "0";
        expression = "";
        errorMessage = null;
        accumulator = null;
        pending = null;
        leftExpression = "";
        startNewEntry = true;
        operandReady = false;
        justEvaluated = false;
        lastOperator = null;
        lastOperand = null;
        lastOperandText = "";
    }

    private void enterError(String message, String attemptedExpression) {
        display = message;
        expression = Objects.requireNonNullElse(attemptedExpression, "");
        errorMessage = message;
        accumulator = null;
        pending = null;
        leftExpression = "";
        startNewEntry = true;
        operandReady = false;
        justEvaluated = false;
        lastOperator = null;
        lastOperand = null;
        lastOperandText = "";
    }

    private BigDecimal compute(Operator operator, BigDecimal left, BigDecimal right, String attemptedExpression) {
        try {
            return operator.apply(left, right, WORK_CONTEXT);
        } catch (ArithmeticException exception) {
            String message = operator == Operator.DIVIDE && right.signum() == 0
                    ? DIVISION_BY_ZERO
                    : INVALID_INPUT;
            enterError(message, attemptedExpression);
            return null;
        }
    }

    private BigDecimal parseDisplay() {
        BigDecimal value = tryParse(display.endsWith(".") ? display.substring(0, display.length() - 1) : display);
        if (value == null) {
            enterError(INVALID_INPUT, expression);
        }
        return value;
    }

    private static BigDecimal tryParse(String text) {
        if (text == null || text.isEmpty() || text.equals("-") || text.equals(".") || text.equals("-.")) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private boolean isZeroDisplay() {
        boolean sawDigit = false;
        for (int i = 0; i < display.length(); i++) {
            char c = display.charAt(i);
            if (c >= '1' && c <= '9') {
                return false;
            }
            if (c >= '0' && c <= '9') {
                sawDigit = true;
            } else if (c != '-' && c != '.') {
                return false;
            }
        }
        return sawDigit;
    }

    private static String negate(String text) {
        return text.startsWith("-") ? text.substring(1) : "-" + text;
    }

    private static int countDigits(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isDigit(text.charAt(i))) {
                count++;
            }
        }
        return count;
    }

    private static String operandText(String text) {
        String normalized = text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
        return normalized.equals("-0") ? "0" : normalized;
    }

    private static String formatValue(BigDecimal value) {
        if (value.signum() == 0) {
            return "0";
        }
        BigDecimal rounded = value.round(DISPLAY_CONTEXT).stripTrailingZeros();
        String plain = rounded.toPlainString();
        return plain.length() <= MAX_PLAIN_RESULT_LENGTH ? plain : rounded.toString();
    }
}
