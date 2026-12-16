package fr.ensta.tp5.calculator.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculatorEngineTest {

    private CalculatorEngine engine;

    @BeforeEach
    void setUp() {
        engine = new CalculatorEngine();
    }

    private void type(String keys) {
        for (char key : keys.toCharArray()) {
            if (key == '.') {
                engine.inputDecimal();
            } else {
                engine.inputDigit(key - '0');
            }
        }
    }

    @Nested
    @DisplayName("number entry")
    class NumberEntry {

        @Test
        void startsAtZeroWithNoExpressionOrError() {
            assertEquals("0", engine.getDisplay());
            assertEquals("", engine.getExpression());
            assertFalse(engine.isError());
            assertFalse(engine.hasPendingOperator());
        }

        @Test
        void typingDigitsReplacesTheLeadingZero() {
            type("074");
            assertEquals("74", engine.getDisplay());
        }

        @Test
        void decimalPointProducesAFractionAndIsOnlyAcceptedOnce() {
            type("3..5");
            assertEquals("3.5", engine.getDisplay());
        }

        @Test
        void decimalPointAtStartCreatesZeroPointEntry() {
            type(".2");
            assertEquals("0.2", engine.getDisplay());
        }

        @Test
        void entryIsCappedAtFifteenDigits() {
            type("99999999999999999999");
            assertEquals("999999999999999", engine.getDisplay());
        }

        @Test
        void outOfRangeDigitsAreIgnored() {
            engine.inputDigit(-3);
            engine.inputDigit(10);
            assertEquals("0", engine.getDisplay());
            engine.inputDigit(4);
            engine.inputDigit(42);
            assertEquals("4", engine.getDisplay());
        }

        @Test
        void backspaceRemovesOneCharacterAtATimeThenResetsToZero() {
            type("123");
            engine.backspace();
            assertEquals("12", engine.getDisplay());
            engine.backspace();
            assertEquals("1", engine.getDisplay());
            engine.backspace();
            assertEquals("0", engine.getDisplay());
            type("9");
            assertEquals("9", engine.getDisplay());
        }

        @Test
        void backspaceHandlesDecimalsAndNegativeNumbers() {
            type("3.5");
            engine.backspace();
            assertEquals("3.", engine.getDisplay());
            engine.backspace();
            assertEquals("3", engine.getDisplay());
            engine.toggleSign();
            assertEquals("-3", engine.getDisplay());
            engine.backspace();
            assertEquals("0", engine.getDisplay());
        }

        @Test
        void backspaceIsIgnoredWhileWaitingForAnOperandOrAfterAResult() {
            type("8");
            engine.chooseOperator(Operator.ADD);
            engine.backspace();
            assertEquals("8", engine.getDisplay());
            type("2");
            engine.evaluate();
            engine.backspace();
            assertEquals("10", engine.getDisplay());
        }

        @Test
        void toggleSignNegatesAndRestoresTheEntry() {
            type("5");
            engine.toggleSign();
            assertEquals("-5", engine.getDisplay());
            engine.toggleSign();
            assertEquals("5", engine.getDisplay());
        }

        @Test
        void toggleSignWorksOnFractionsAndLeavesZeroAlone() {
            engine.toggleSign();
            assertEquals("0", engine.getDisplay());
            engine.inputDecimal();
            engine.toggleSign();
            assertEquals("0.", engine.getDisplay());
            type("25");
            engine.toggleSign();
            assertEquals("-0.25", engine.getDisplay());
        }

        @Test
        void percentDividesTheCurrentEntryByOneHundred() {
            type("50");
            engine.percent();
            assertEquals("0.5", engine.getDisplay());
            type("7");
            assertEquals("7", engine.getDisplay());
        }

        @Test
        void percentCanBeAppliedRepeatedlyWithoutAnOperator() {
            type("50");
            engine.percent();
            engine.percent();
            assertEquals("0.005", engine.getDisplay());
        }
    }

    @Nested
    @DisplayName("arithmetic and expressions")
    class Arithmetic {

        @Test
        void addsTwoNumbersAndReturnsAHistoryEntry() {
            type("12");
            engine.chooseOperator(Operator.ADD);

            assertTrue(engine.hasPendingOperator());
            assertEquals("12 +", engine.getExpression());

            type("5");
            Optional<CalculationEntry> entry = engine.evaluate();

            assertTrue(entry.isPresent());
            assertEquals("17", engine.getDisplay());
            assertEquals("12 + 5 =", engine.getExpression());
            assertEquals(new CalculationEntry("12 + 5", "17"), entry.get());
            assertFalse(engine.hasPendingOperator());
        }

        @Test
        void subtractsMultipliesAndDividesWithTheirDisplaySymbols() {
            type("9");
            engine.chooseOperator(Operator.SUBTRACT);
            type("4");
            CalculationEntry difference = engine.evaluate().orElseThrow();
            assertEquals("9 − 4", difference.expression());
            assertEquals("5", difference.result());
            assertEquals("9 − 4 = 5", difference.formatted());

            engine.clear();
            type("6");
            engine.toggleSign();
            engine.chooseOperator(Operator.MULTIPLY);
            type("7");
            CalculationEntry product = engine.evaluate().orElseThrow();
            assertEquals("-6 × 7", product.expression());
            assertEquals("-42", product.result());

            engine.clear();
            type("1");
            engine.chooseOperator(Operator.DIVIDE);
            type("3");
            assertEquals("0.333333333333", engine.evaluate().orElseThrow().result());
        }

        @Test
        void decimalArithmeticIsExact() {
            type("0.1");
            engine.chooseOperator(Operator.ADD);
            type("0.2");
            assertEquals("0.3", engine.evaluate().orElseThrow().result());
        }

        @Test
        void resultsAreRoundedToTwelveSignificantDigits() {
            type("2");
            engine.chooseOperator(Operator.DIVIDE);
            type("7");
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("0.285714285714", entry.result());
            assertEquals("0.285714285714", engine.getDisplay());
        }

        @Test
        void largeResultsUseScientificNotationWhenTheyNoLongerFit() {
            type("999999999999999");
            engine.chooseOperator(Operator.MULTIPLY);
            type("999999999999999");
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("1E+30", entry.result());
            assertEquals("1E+30", engine.getDisplay());
        }

        @Test
        void resultIsShownNormalisedWithTrailingZerosRemoved() {
            type("2.50");
            engine.chooseOperator(Operator.MULTIPLY);
            type("4.0");
            assertEquals("10", engine.evaluate().orElseThrow().result());
        }

        @Test
        void zeroProductIsAlwaysPlainZero() {
            type("5");
            engine.chooseOperator(Operator.MULTIPLY);
            engine.toggleSign();
            engine.toggleSign();
            type("0");
            assertEquals("0", engine.evaluate().orElseThrow().result());
        }
    }

    @Nested
    @DisplayName("operator state and repeated equals")
    class OperatorFlow {

        @Test
        void choosingAnotherOperatorBeforeTheSecondOperandReplacesThePendingOne() {
            type("8");
            engine.chooseOperator(Operator.ADD);
            engine.chooseOperator(Operator.MULTIPLY);
            assertEquals("8 ×", engine.getExpression());
            type("2");
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("8 × 2", entry.expression());
            assertEquals("16", entry.result());
        }

        @Test
        void chainedOperatorsEvaluateLeftToRightAndParenthesiseTheHistory() {
            type("2");
            engine.chooseOperator(Operator.ADD);
            type("3");
            engine.chooseOperator(Operator.MULTIPLY);

            assertEquals("5", engine.getDisplay());
            assertEquals("(2 + 3) ×", engine.getExpression());

            type("4");
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("(2 + 3) × 4", entry.expression());
            assertEquals("20", entry.result());
            assertEquals("(2 + 3) × 4 =", engine.getExpression());
        }

        @Test
        void longChainsNestParenthesesInTheExpression() {
            type("2");
            engine.chooseOperator(Operator.ADD);
            type("3");
            engine.chooseOperator(Operator.MULTIPLY);
            type("4");
            engine.chooseOperator(Operator.SUBTRACT);
            type("5");
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("((2 + 3) × 4) − 5", entry.expression());
            assertEquals("15", entry.result());
        }

        @Test
        void pendingOperatorCanBeReplacedAfterAnIntermediateResult() {
            type("5");
            engine.chooseOperator(Operator.ADD);
            type("2");
            engine.chooseOperator(Operator.MULTIPLY);
            engine.chooseOperator(Operator.SUBTRACT);
            assertEquals("(5 + 2) −", engine.getExpression());
            type("3");
            assertEquals("4", engine.evaluate().orElseThrow().result());
        }

        @Test
        void equalsIsIgnoredWhenThereIsNothingToEvaluate() {
            assertTrue(engine.evaluate().isEmpty());

            type("5");
            assertTrue(engine.evaluate().isEmpty());
            assertEquals("5", engine.getDisplay());
            assertEquals("", engine.getExpression());

            engine.chooseOperator(Operator.ADD);
            assertTrue(engine.evaluate().isEmpty());
            assertEquals("5 +", engine.getExpression());
            assertTrue(engine.hasPendingOperator());
        }

        @Test
        void repeatedEqualsRepeatsTheLastOperation() {
            type("2");
            engine.chooseOperator(Operator.ADD);
            type("3");

            CalculationEntry first = engine.evaluate().orElseThrow();
            CalculationEntry second = engine.evaluate().orElseThrow();
            CalculationEntry third = engine.evaluate().orElseThrow();

            assertEquals(new CalculationEntry("2 + 3", "5"), first);
            assertEquals(new CalculationEntry("5 + 3", "8"), second);
            assertEquals(new CalculationEntry("8 + 3", "11"), third);
            assertEquals("11", engine.getDisplay());
            assertEquals("8 + 3 =", engine.getExpression());
        }

        @Test
        void operatorAfterResultContinuesFromThatResult() {
            type("2");
            engine.chooseOperator(Operator.ADD);
            type("3");
            engine.evaluate();
            engine.chooseOperator(Operator.MULTIPLY);
            assertEquals("5 ×", engine.getExpression());
            type("4");
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("5 × 4", entry.expression());
            assertEquals("20", entry.result());
        }

        @Test
        void typingADigitAfterResultStartsAFreshCalculation() {
            type("2");
            engine.chooseOperator(Operator.ADD);
            type("3");
            engine.evaluate();
            engine.inputDigit(9);
            assertEquals("9", engine.getDisplay());
            assertEquals("", engine.getExpression());
            assertTrue(engine.evaluate().isEmpty());
        }

        @Test
        void decimalAfterResultStartsAFreshEntry() {
            type("2");
            engine.chooseOperator(Operator.ADD);
            type("2");
            engine.evaluate();
            engine.inputDecimal();
            assertEquals("0.", engine.getDisplay());
            assertEquals("", engine.getExpression());
        }

        @Test
        void toggleSignAfterResultNegatesTheResultAndClearsTheOldExpression() {
            type("6");
            engine.chooseOperator(Operator.ADD);
            type("3");
            engine.evaluate();
            engine.toggleSign();
            assertEquals("-9", engine.getDisplay());
            assertEquals("", engine.getExpression());

            CalculationEntry repeated = engine.evaluate().orElseThrow();
            assertEquals("-9 + 3", repeated.expression());
            assertEquals("-6", repeated.result());
        }

        @Test
        void toggleSignAfterOperatorTurnsTheDisplayedValueIntoTheRightOperand() {
            type("10");
            engine.chooseOperator(Operator.ADD);
            engine.toggleSign();
            assertEquals("-10", engine.getDisplay());
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("10 + -10", entry.expression());
            assertEquals("0", entry.result());
        }

        @Test
        void percentUsesTheCurrentEntryAsTheRightOperand() {
            type("200");
            engine.chooseOperator(Operator.ADD);
            type("10");
            engine.percent();
            assertEquals("0.1", engine.getDisplay());
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("200 + 0.1", entry.expression());
            assertEquals("200.1", entry.result());
        }

        @Test
        void percentFollowedByAnOperatorUsesThePercentageAsTheNextLeftValue() {
            type("50");
            engine.percent();
            engine.chooseOperator(Operator.MULTIPLY);
            type("3");
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("0.5 × 3", entry.expression());
            assertEquals("1.5", entry.result());
        }

        @Test
        void percentAfterResultKeepsRepeatedEqualsUsable() {
            type("50");
            engine.chooseOperator(Operator.ADD);
            type("50");
            engine.evaluate();
            engine.percent();
            assertEquals("1", engine.getDisplay());
            assertEquals("", engine.getExpression());
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("1 + 50", entry.expression());
            assertEquals("51", entry.result());
        }

        @Test
        void percentPressedRightAfterAnOperatorSeedsAZeroOperand() {
            type("200");
            engine.chooseOperator(Operator.ADD);
            engine.percent();
            assertEquals("0", engine.getDisplay());
            CalculationEntry entry = engine.evaluate().orElseThrow();
            assertEquals("200 + 0", entry.expression());
            assertEquals("200", entry.result());
        }

        @Test
        void nullOperatorIsIgnored() {
            type("12");
            engine.chooseOperator(null);
            assertFalse(engine.hasPendingOperator());
            assertEquals("", engine.getExpression());
        }
    }

    @Nested
    @DisplayName("errors and recovery")
    class Errors {

        @Test
        void divisionByZeroEntersAnErrorStateInsteadOfThrowing() {
            type("8");
            engine.chooseOperator(Operator.DIVIDE);
            type("0");

            Optional<CalculationEntry> entry = engine.evaluate();

            assertTrue(entry.isEmpty());
            assertTrue(engine.isError());
            assertEquals(CalculatorEngine.DIVISION_BY_ZERO, engine.getDisplay());
            assertEquals("8 ÷ 0 =", engine.getExpression());
            assertFalse(engine.hasPendingOperator());
        }

        @Test
        void keysOtherThanClearRecallDigitOrDecimalAreIgnoredDuringAnError() {
            type("8");
            engine.chooseOperator(Operator.DIVIDE);
            type("0");
            engine.evaluate();

            engine.chooseOperator(Operator.ADD);
            engine.toggleSign();
            engine.percent();
            engine.backspace();
            assertTrue(engine.evaluate().isEmpty());
            assertTrue(engine.isError());
            assertEquals(CalculatorEngine.DIVISION_BY_ZERO, engine.getDisplay());

            engine.inputDigit(4);
            assertFalse(engine.isError());
            assertEquals("4", engine.getDisplay());
            assertEquals("", engine.getExpression());
        }

        @Test
        void decimalRecoversFromErrorWithAZeroPointEntry() {
            divByZero();
            engine.inputDecimal();
            assertFalse(engine.isError());
            assertEquals("0.", engine.getDisplay());
        }

        @Test
        void clearRecoversFromError() {
            divByZero();
            engine.clear();
            assertFalse(engine.isError());
            assertEquals("0", engine.getDisplay());
            assertEquals("", engine.getExpression());
        }

        private void divByZero() {
            type("1");
            engine.chooseOperator(Operator.DIVIDE);
            type("0");
            engine.evaluate();
            assertTrue(engine.isError());
        }
    }

    @Nested
    @DisplayName("history recall")
    class Recall {

        @Test
        void recallLoadsAResultIntoACleanState() {
            type("9");
            engine.chooseOperator(Operator.ADD);
            type("8");

            assertTrue(engine.recall("17"));
            assertEquals("17", engine.getDisplay());
            assertEquals("", engine.getExpression());
            assertFalse(engine.hasPendingOperator());
            assertFalse(engine.isError());

            type("3");
            assertEquals("3", engine.getDisplay());
        }

        @Test
        void recallClearsAPendingOperation() {
            type("9");
            engine.chooseOperator(Operator.ADD);
            assertTrue(engine.recall("17"));
            assertFalse(engine.hasPendingOperator());
            assertTrue(engine.evaluate().isEmpty());
        }

        @Test
        void recallClearsACompletedResultSoEqualsIsANoOp() {
            type("2");
            engine.chooseOperator(Operator.ADD);
            type("3");
            engine.evaluate();

            engine.recall("17");
            assertTrue(engine.evaluate().isEmpty());
            assertEquals("17", engine.getDisplay());
        }

        @Test
        void recallNormalisesTheValue() {
            assertTrue(engine.recall("  0042.50 "));
            assertEquals("42.5", engine.getDisplay());
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   ", "abc", "12..4", "--7", "12x"})
        void malformedRecallValuesEnterInvalidInputError(String value) {
            assertFalse(engine.recall(value));
            assertTrue(engine.isError());
            assertEquals(CalculatorEngine.INVALID_INPUT, engine.getDisplay());
            assertEquals("", engine.getExpression());
        }

        @Test
        void nullRecallValueIsHandledWithoutCrashing() {
            assertFalse(engine.recall(null));
            assertTrue(engine.isError());
            assertEquals(CalculatorEngine.INVALID_INPUT, engine.getDisplay());
        }

        @Test
        void validRecallRecoversFromAnError() {
            assertFalse(engine.recall("oops"));
            assertTrue(engine.recall("12.5"));
            assertFalse(engine.isError());
            assertEquals("12.5", engine.getDisplay());
        }
    }

    @Test
    void clearResetsEveryPieceOfState() {
        type("12");
        engine.chooseOperator(Operator.ADD);
        type("3");
        engine.evaluate();
        engine.evaluate();

        engine.clear();

        assertEquals("0", engine.getDisplay());
        assertEquals("", engine.getExpression());
        assertFalse(engine.hasPendingOperator());
        assertFalse(engine.isError());
        assertTrue(engine.evaluate().isEmpty());
    }
}
