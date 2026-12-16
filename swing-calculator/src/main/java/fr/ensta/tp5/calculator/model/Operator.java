package fr.ensta.tp5.calculator.model;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * The four binary operations offered by the calculator.
 * Each constant owns its display symbol and its arithmetic.
 */
public enum Operator {
    ADD("+") {
        @Override
        public BigDecimal apply(BigDecimal left, BigDecimal right, MathContext context) {
            return left.add(right, context);
        }
    },
    SUBTRACT("−") {
        @Override
        public BigDecimal apply(BigDecimal left, BigDecimal right, MathContext context) {
            return left.subtract(right, context);
        }
    },
    MULTIPLY("×") {
        @Override
        public BigDecimal apply(BigDecimal left, BigDecimal right, MathContext context) {
            return left.multiply(right, context);
        }
    },
    DIVIDE("÷") {
        @Override
        public BigDecimal apply(BigDecimal left, BigDecimal right, MathContext context) {
            return left.divide(right, context);
        }
    };

    private final String symbol;

    Operator(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    /**
     * Applies the operation with the supplied working precision.
     *
     * @throws ArithmeticException if the operation is undefined (for example division by zero)
     */
    public abstract BigDecimal apply(BigDecimal left, BigDecimal right, MathContext context);
}
