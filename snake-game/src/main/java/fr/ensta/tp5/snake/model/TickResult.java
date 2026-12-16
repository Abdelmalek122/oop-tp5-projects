package fr.ensta.tp5.snake.model;

/** What happened during one model tick. */
public record TickResult(boolean moved, boolean ateFood, boolean leveledUp, boolean gameOver) {

    private static final TickResult IDLE = new TickResult(false, false, false, false);

    /** A tick that changed nothing because the game was not running. */
    public static TickResult idle() {
        return IDLE;
    }
}
