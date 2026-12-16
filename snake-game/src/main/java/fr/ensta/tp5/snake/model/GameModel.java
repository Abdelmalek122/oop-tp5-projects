package fr.ensta.tp5.snake.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Single source of truth for one Snake run: state machine, movement, collisions,
 * scoring, levels, obstacle placement and food respawning. Contains no Swing code.
 */
public final class GameModel {

    public static final int DEFAULT_COLS = 24;
    public static final int DEFAULT_ROWS = 18;
    public static final int START_LENGTH = 3;
    public static final int START_COL = 10;
    public static final int START_ROW = 9;
    public static final int POINTS_PER_FOOD = 10;
    public static final int FOODS_PER_LEVEL = 3;
    public static final int MAX_LEVEL = 8;
    public static final int START_OBSTACLES = 4;
    public static final int OBSTACLES_PER_LEVEL = 3;
    public static final int MAX_OBSTACLES = 25;
    public static final int MAX_QUEUED_TURNS = 2;
    public static final int HEAD_GUARD_DISTANCE = 2;
    public static final int BASE_DELAY_MS = 160;
    public static final int MIN_DELAY_MS = 65;
    public static final int DELAY_STEP_MS = 14;

    private final int cols;
    private final int rows;
    private final Random random;

    private Snake snake;
    private Food food;
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final Deque<Direction> pendingTurns = new ArrayDeque<>();
    private GameState state = GameState.READY;
    private int score;
    private int level = 1;
    private int foodsEatenInLevel;
    private boolean won;

    public GameModel() {
        this(DEFAULT_COLS, DEFAULT_ROWS, new Random());
    }

    public GameModel(Random random) {
        this(DEFAULT_COLS, DEFAULT_ROWS, random);
    }

    public GameModel(int cols, int rows, Random random) {
        if (cols < START_LENGTH || rows < 1) {
            throw new IllegalArgumentException("board must be at least " + START_LENGTH + " x 1");
        }
        this.cols = cols;
        this.rows = rows;
        this.random = Objects.requireNonNull(random, "random");
        reset();
    }

    private GameModel(int cols, int rows, List<Cell> body, Direction direction,
                      List<Cell> obstacleCells, Cell foodCell, Random random) {
        this.cols = cols;
        this.rows = rows;
        this.random = Objects.requireNonNull(random, "random");
        this.snake = Snake.fromBody(body, direction);
        this.food = new Food(foodCell);
        for (Cell cell : obstacleCells) {
            this.obstacles.add(new Obstacle(Objects.requireNonNull(cell, "obstacle")));
        }
        this.state = GameState.READY;
    }

    /** Test seam: builds a model from an exact layout without random spawning. */
    static GameModel scenario(int cols, int rows, List<Cell> bodyHeadFirst, Direction direction,
                              List<Cell> obstacleCells, Cell foodCell, Random random) {
        if (cols < 1 || rows < 1) {
            throw new IllegalArgumentException("board must not be empty");
        }
        Objects.requireNonNull(bodyHeadFirst, "bodyHeadFirst");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(obstacleCells, "obstacleCells");
        Objects.requireNonNull(foodCell, "foodCell");
        return new GameModel(cols, rows, bodyHeadFirst, direction, obstacleCells, foodCell, random);
    }

    /** Test seam: puts food on a chosen cell (normally free) before the next tick. */
    void placeFoodForTest(Cell cell) {
        food = new Food(cell);
    }

    /** Resets the run to its initial READY state with fresh food and obstacles. */
    public void reset() {
        int headCol = Math.max(START_LENGTH - 1, Math.min(START_COL, cols - START_LENGTH - 1));
        int headRow = Math.max(0, Math.min(START_ROW, rows - 2));
        snake = new Snake(new Cell(headCol, headRow), Direction.RIGHT, START_LENGTH);
        obstacles.clear();
        pendingTurns.clear();
        score = 0;
        level = 1;
        foodsEatenInLevel = 0;
        won = false;
        state = GameState.READY;
        if (spawnFood()) {
            addObstacles(START_OBSTACLES);
        }
    }

    /** Resets the run and starts it immediately (the R key). */
    public void restart() {
        reset();
        state = GameState.RUNNING;
    }

    /**
     * Requests a turn. While READY, a valid first direction starts the run. While RUNNING,
     * the turn is queued behind up to {@value #MAX_QUEUED_TURNS} pending turns and checked
     * against the last queued (or current) heading so the snake can never reverse.
     */
    public boolean requestDirection(Direction direction) {
        Objects.requireNonNull(direction, "direction");
        if (state == GameState.READY) {
            if (direction == snake.direction().opposite()) {
                return false;
            }
            snake.setDirection(direction);
            state = GameState.RUNNING;
            return true;
        }
        if (state != GameState.RUNNING) {
            return false;
        }
        if (pendingTurns.size() >= MAX_QUEUED_TURNS) {
            return false;
        }
        Direction last = pendingTurns.isEmpty() ? snake.direction() : pendingTurns.peekLast();
        if (direction == last || direction == last.opposite()) {
            return false;
        }
        pendingTurns.addLast(direction);
        return true;
    }

    /** Pauses a running game or resumes a paused one; other states are unaffected. */
    public void togglePause() {
        if (state == GameState.RUNNING) {
            state = GameState.PAUSED;
        } else if (state == GameState.PAUSED) {
            state = GameState.RUNNING;
        }
    }

    /** Advances the run by one grid step if it is running. */
    public TickResult tick() {
        if (state != GameState.RUNNING) {
            return TickResult.idle();
        }
        if (!pendingTurns.isEmpty()) {
            snake.setDirection(pendingTurns.pollFirst());
        }
        Cell next = snake.head().move(snake.direction());
        boolean eating = food != null && food.cell().equals(next);
        if (!inBounds(next) || isObstacle(next) || snake.collidesWithSelf(next, !eating)) {
            state = GameState.GAME_OVER;
            return new TickResult(false, false, false, true);
        }

        snake.moveTo(next, eating);
        if (!eating) {
            return new TickResult(true, false, false, false);
        }

        score += POINTS_PER_FOOD;
        foodsEatenInLevel++;
        boolean leveledUp = false;
        if (foodsEatenInLevel >= FOODS_PER_LEVEL) {
            if (level < MAX_LEVEL) {
                level++;
                foodsEatenInLevel = 0;
                leveledUp = true;
            } else {
                foodsEatenInLevel = FOODS_PER_LEVEL;
            }
        }

        // Food is respawned before new stones are laid so stones can keep clear of it.
        if (!spawnFood()) {
            return new TickResult(true, true, leveledUp, true);
        }
        if (leveledUp) {
            addObstacles(OBSTACLES_PER_LEVEL);
        }
        return new TickResult(true, true, leveledUp, false);
    }

    /** Tick delay in milliseconds for a level, clamped to the supported range. */
    public static int delayForLevel(int level) {
        int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
        return Math.max(MIN_DELAY_MS, BASE_DELAY_MS - (clamped - 1) * DELAY_STEP_MS);
    }

    public int tickDelayMs() {
        return delayForLevel(level);
    }

    public int cols() {
        return cols;
    }

    public int rows() {
        return rows;
    }

    public GameState state() {
        return state;
    }

    public Snake snake() {
        return snake;
    }

    public Food food() {
        return food;
    }

    public List<Obstacle> obstacles() {
        return List.copyOf(obstacles);
    }

    public int score() {
        return score;
    }

    public int level() {
        return level;
    }

    public int foodsEatenInLevel() {
        return foodsEatenInLevel;
    }

    public boolean won() {
        return won;
    }

    private boolean spawnFood() {
        List<Cell> free = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                Cell cell = new Cell(col, row);
                if (!snake.occupies(cell) && !isObstacle(cell)) {
                    free.add(cell);
                }
            }
        }
        if (free.isEmpty()) {
            food = null;
            won = true;
            state = GameState.GAME_OVER;
            return false;
        }
        food = new Food(free.get(random.nextInt(free.size())));
        return true;
    }

    private void addObstacles(int count) {
        for (int i = 0; i < count && obstacles.size() < MAX_OBSTACLES; i++) {
            List<Cell> candidates = obstacleCandidates();
            if (candidates.isEmpty()) {
                break;
            }
            obstacles.add(new Obstacle(candidates.get(random.nextInt(candidates.size()))));
        }
    }

    /** Free cells outside the head guard and not on or touching the fruit. */
    private List<Cell> obstacleCandidates() {
        Cell head = snake.head();
        Cell fruit = food == null ? null : food.cell();
        List<Cell> candidates = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                Cell cell = new Cell(col, row);
                if (snake.occupies(cell) || isObstacle(cell)) {
                    continue;
                }
                if (fruit != null && (cell.equals(fruit) || manhattan(cell, fruit) == 1)) {
                    continue;
                }
                if (manhattan(cell, head) <= HEAD_GUARD_DISTANCE) {
                    continue;
                }
                candidates.add(cell);
            }
        }
        return candidates;
    }

    private boolean inBounds(Cell cell) {
        return cell.col() >= 0 && cell.col() < cols && cell.row() >= 0 && cell.row() < rows;
    }

    private boolean isObstacle(Cell cell) {
        for (Obstacle obstacle : obstacles) {
            if (obstacle.cell().equals(cell)) {
                return true;
            }
        }
        return false;
    }

    private static int manhattan(Cell a, Cell b) {
        return Math.abs(a.col() - b.col()) + Math.abs(a.row() - b.row());
    }
}
