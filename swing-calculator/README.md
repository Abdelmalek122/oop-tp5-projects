# Swing Calculator

Project 1 is a Java Swing calculator with a keyboard-friendly keypad and a history panel. Arithmetic uses `BigDecimal`, so decimal operations such as `0.1 + 0.2` produce `0.3`.

## Build & Run

You need JDK 17 or newer. On Windows, double-click `run.bat`. The first launch may download Maven and project dependencies.

To launch from a terminal:

```bash
mvnw.cmd compile exec:java
```

On macOS or Linux, use `./mvnw compile exec:java`. Run the tests with `mvnw.cmd test` on Windows or `./mvnw test` elsewhere (53 JUnit tests).

## Features

- **Full keypad:** digits `0–9`, `+`, `−`, `×`, `÷`, `=`, `C`, `⌫`, decimal point,
  `±`, and `%`.
- **Arithmetic:** `CalculatorEngine` uses `BigDecimal` with
  `MathContext.DECIMAL128` and rounds results to 12 significant digits, so
  `0.1 + 0.2` is exactly `0.3`. Chained operations evaluate left to right and are
  parenthesised in the expression/history so the order is unambiguous.
- **Desk-calculator flow:** repeated `=` repeats the last operation, changing
  the operator before entering the second operand replaces it, and an operator
  after `=` continues from the current result.
- **Error handling:** division by zero shows “Cannot divide by zero” in a coral
  error state instead of crashing. Malformed recall values show “Invalid input”.
  Typing a digit, `.`, or pressing `C` recovers.
- **Keyboard input:** works globally while the window is active, including
  numpad keys. Printable characters are handled on `KEY_TYPED`, and the French
  AZERTY number row is mapped, so digits work on both QWERTY and AZERTY.
- **History rail:** every successful calculation is logged newest-first with an
  empty state and a live entry count. Selecting an entry recalls its result into
  a clean calculator state; **Clear history** empties the list.
- **Theme:** ink-blue surfaces, apricot operator keys, a periwinkle
  equals key, coral for clear/errors, and mint status accents. Numbers use a
  monospaced family for alignment; labels use a humanist UI family.
- **Press animation:** each key press (mouse, keyboard, or Space on a focused
  key) starts a 180 ms Swing `Timer` that fades a highlight and scales the
  hand-painted button down and back.
- **Accessible states:** visible keyboard focus ring, hover/pressed/disabled
  styles, accessible names on keys, display, and history list, and a display
  font that shrinks automatically for long results and errors.

## Controls

| Action | Mouse | Keyboard |
|---|---|---|
| Digits | Keypad | `0–9`, numpad `0–9` (AZERTY: unshifted or Shifted top row) |
| Operators | `+ − × ÷` | `+ - * /` or numpad operator keys |
| Equals / repeat | `=` | `Enter` or `=` |
| Decimal point | `.` | `.` or `,` or numpad `.` |
| Percent | `%` | `%` |
| Toggle sign | `±` | `F9` |
| Backspace | `⌫` | `Backspace` |
| Clear | `C` | `Esc` or `Delete` |

`Tab` moves focus through the keys and history; `Space` activates the focused
key.

On a French AZERTY keyboard the top row is also understood directly:
`& é " ' ( - è _ ç à` map to `1 2 3 4 5 6 7 8 9 0` (with `-` acting as subtract
when Shift is not held).

## Project Structure

```text
swing-calculator/
├── README.md
├── pom.xml                       # Java 17, JUnit 5, exec-maven-plugin
└── src/
    ├── main/java/fr/ensta/tp5/calculator/
    │   ├── CalculatorApp.java            # entry point
    │   ├── model/
    │   │   ├── CalculatorEngine.java     # pure state machine (no Swing)
    │   │   ├── CalculationEntry.java     # immutable history record
    │   │   └── Operator.java             # enum with symbol + BigDecimal arithmetic
    │   ├── theme/
    │   │   ├── ButtonRole.java           # semantic button roles
    │   │   └── ThemeManager.java         # palette, fonts, UI defaults, card painter
    │   └── view/
    │       ├── CalculatorFrame.java      # JFrame + controller + keyboard dispatcher
    │       ├── DisplayPanel.java         # JTextField readout + expression + status
    │       ├── ButtonPanel.java          # GridLayout 5×4 keypad + ActionListeners
    │       ├── CalcButton.java           # hand-painted animated rounded button
    │       └── HistoryPanel.java         # JList history, empty state, Clear history
    └── test/java/fr/ensta/tp5/calculator/model/
        └── CalculatorEngineTest.java     # 53 behavioural tests
```

## Code layout

- **Model:** `CalculatorEngine`, `Operator`, and `CalculationEntry` have no Swing
  imports and are fully unit-tested.
- **View:** `CalculatorFrame` composes `DisplayPanel`, `ButtonPanel`, and
  `HistoryPanel`. The main frame uses `BorderLayout`; the keypad uses
  `GridLayout(5, 4, 10, 10)`; cards use custom `Graphics2D` painting.
- **Controller:** `CalculatorFrame` translates button action commands and
  keyboard events into engine calls and refreshes the passive views. Keyboard
  shortcuts go through `ButtonPanel.trigger(...)`, which calls `doClick(0)` on
  the matching button so keyboard presses use the same `ActionListener` and
  animation as mouse clicks.
- **Theme:** `ThemeManager` and `ButtonRole` centralise colors, typography, and
  shared painting helpers. `CalcButton` owns its hover/pressed/focus/animation
  painting.

## Verification

- `mvnw.cmd test` — 53 tests, 0 failures.
- `mvnw.cmd compile exec:java` — launched and exercised on Windows with a real
  window: keyboard entry (`12 + 5 Enter => 17`), mouse sequence
  (`1.5 × 2 =`, repeated `=`, backspace, `±`, clear), division-by-zero error and
  keyboard recovery, history recall, and clearing history.
