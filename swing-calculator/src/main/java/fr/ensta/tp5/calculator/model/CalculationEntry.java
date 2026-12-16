package fr.ensta.tp5.calculator.model;

import java.util.Objects;

/**
 * Immutable record of one successful calculation. The expression excludes the
 * trailing equals sign; {@link #formatted()} adds it for display and logs.
 */
public record CalculationEntry(String expression, String result) {

    public CalculationEntry {
        Objects.requireNonNull(expression, "expression");
        Objects.requireNonNull(result, "result");
    }

    public String formatted() {
        return expression + " = " + result;
    }

    @Override
    public String toString() {
        return formatted();
    }
}
