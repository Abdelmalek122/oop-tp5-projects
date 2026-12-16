package fr.ensta.tp5.snake.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameModelFlowTest {

    private static List<Cell> noObstacles() {
        return List.of();
    }

    private static GameModel corridor(long seed) {
        return Scenarios.scenario(10, 8, Scenarios.horizontalBody(5, 5, 3),
                Direction.RIGHT, noObstacles(), new Cell(9, 0), new Random(seed));
    }

    private static List<Cell> obstacleCells(GameModel model) {
        return model.obstacles().stream().map(Obstacle::cell).toList();
    }

    @Test
    void queuedTurnsAreAppliedOnFollowingTicks() {
        GameModel model = corridor(1);
        model.requestDirection(Direction.RIGHT);
        assertTrue(model.requestDirection(Direction.DOWN));
        assertTrue(model.requestDirection(Direction.LEFT));
        assertFalse(model.requestDirection(Direction.UP), "queue is limited to two turns");

        assertTrue(model.tick().moved());
        assertEquals(new Cell(5, 6), model.snake().head());
        assertEquals(Direction.DOWN, model.snake().direction());

        assertTrue(model.tick().moved());
        assertEquals(new Cell(4, 6), model.snake().head());
        assertEquals(Direction.LEFT, model.snake().direction());

        assertTrue(model.requestDirection(Direction.UP), "queue has room again");
        assertTrue(model.tick().moved());
        assertEquals(new Cell(4, 5), model.snake().head());
        assertEquals(Direction.UP, model.snake().direction());
    }

    @Test
    void turnsAreCheckedAgainstLastQueuedDirection() {
        GameModel model = corridor(2);
        model.requestDirection(Direction.RIGHT);
        assertFalse(model.requestDirection(Direction.LEFT), "opposite of current heading");
        assertFalse(model.requestDirection(Direction.RIGHT), "same as current heading");
        assertTrue(model.requestDirection(Direction.UP));
        assertFalse(model.requestDirection(Direction.DOWN), "opposite of queued turn");
        assertFalse(model.requestDirection(Direction.UP), "same as queued turn");
        assertTrue(model.requestDirection(Direction.LEFT), "perpendicular to queued turn");

        model.tick();
        assertEquals(new Cell(5, 4), model.snake().head());
        model.tick();
        assertEquals(new Cell(4, 4), model.snake().head());
    }

    @Test
    void pauseFreezesTheGameAndKeepsQueuedTurns() {
        GameModel model = corridor(3);
        model.requestDirection(Direction.RIGHT);
        model.requestDirection(Direction.DOWN);
        model.togglePause();
        assertEquals(GameState.PAUSED, model.state());

        TickResult paused = model.tick();
        assertFalse(paused.moved());
        assertFalse(paused.ateFood());
        assertFalse(paused.gameOver());
        assertEquals(new Cell(5, 5), model.snake().head());
        assertEquals(GameState.PAUSED, model.state());

        model.togglePause();
        assertEquals(GameState.RUNNING, model.state());
        assertTrue(model.tick().moved());
        assertEquals(new Cell(5, 6), model.snake().head());
    }

    @Test
    void pauseIsIgnoredWhileReadyOrGameOver() {
        GameModel ready = corridor(4);
        ready.togglePause();
        assertEquals(GameState.READY, ready.state());

        GameModel over = Scenarios.scenario(6, 4, List.of(new Cell(5, 2), new Cell(4, 2), new Cell(3, 2)),
                Direction.RIGHT, noObstacles(), new Cell(0, 0), new Random(1));
        over.requestDirection(Direction.RIGHT);
        over.tick();
        over.togglePause();
        assertEquals(GameState.GAME_OVER, over.state());
    }

    @Test
    void directionsAreRejectedWhilePaused() {
        GameModel model = corridor(5);
        model.requestDirection(Direction.RIGHT);
        model.togglePause();
        assertFalse(model.requestDirection(Direction.UP));
        assertEquals(Direction.RIGHT, model.snake().direction());
    }

    @Test
    void everyThreeFoodsAdvanceLevelSpeedAndObstacles() {
        List<Cell> initialObstacles = List.of(
                new Cell(10, 0), new Cell(11, 0), new Cell(12, 0), new Cell(13, 0));
        GameModel model = Scenarios.scenario(40, 4, Scenarios.horizontalBody(2, 2, 3),
                Direction.RIGHT, initialObstacles, new Cell(3, 2), Scenarios.firstChoice());
        model.requestDirection(Direction.RIGHT);
        int[] delays = {160, 146, 132, 118, 104, 90, 76, 65};
        int expectedScore = 0;

        for (int targetLevel = 2; targetLevel <= GameModel.MAX_LEVEL; targetLevel++) {
            for (int foodInLevel = 1; foodInLevel <= GameModel.FOODS_PER_LEVEL; foodInLevel++) {
                model.placeFoodForTest(model.snake().head().move(Direction.RIGHT));
                List<Cell> before = obstacleCells(model);
                TickResult result = model.tick();
                assertTrue(result.moved());
                assertTrue(result.ateFood());
                assertFalse(result.gameOver());
                expectedScore += GameModel.POINTS_PER_FOOD;
                assertEquals(expectedScore, model.score());

                if (foodInLevel < GameModel.FOODS_PER_LEVEL) {
                    assertFalse(result.leveledUp());
                    assertEquals(targetLevel - 1, model.level());
                    assertEquals(foodInLevel, model.foodsEatenInLevel());
                    assertEquals(before, obstacleCells(model));
                } else {
                    assertTrue(result.leveledUp());
                    assertEquals(targetLevel, model.level());
                    assertEquals(0, model.foodsEatenInLevel());
                    assertEquals(delays[targetLevel - 1], model.tickDelayMs());
                    assertEquals(before.size() + GameModel.OBSTACLES_PER_LEVEL, model.obstacles().size());

                    List<Cell> after = obstacleCells(model);
                    List<Cell> added = new ArrayList<>(after);
                    added.removeAll(before);
                    assertEquals(GameModel.OBSTACLES_PER_LEVEL, added.size());
                    assertEquals(after.size(), new HashSet<>(after).size(), "obstacles stay unique");
                    Cell food = model.food().cell();
                    assertNotNull(model.food());
                    for (Cell c : added) {
                        assertTrue(Scenarios.inBounds(c, 40, 4), "in bounds " + c);
                        assertFalse(model.snake().occupies(c), "not on snake " + c);
                        assertNotEquals(food, c, "not on food");
                        assertTrue(Scenarios.manhattan(c, model.snake().head()) > GameModel.HEAD_GUARD_DISTANCE,
                                "outside head guard " + c);
                        assertNotEquals(1, Scenarios.manhattan(c, food), "not touching food " + c);
                    }
                }
            }
        }

        assertEquals(24, model.snake().length());
        assertEquals(GameModel.MAX_OBSTACLES, model.obstacles().size());

        // Level cap: further fruit still scores but no longer advances level or adds obstacles.
        for (int i = 0; i < 4; i++) {
            model.placeFoodForTest(model.snake().head().move(Direction.RIGHT));
            List<Cell> before = obstacleCells(model);
            TickResult result = model.tick();
            assertTrue(result.ateFood());
            assertFalse(result.leveledUp());
            assertFalse(result.gameOver());
            assertEquals(GameModel.MAX_LEVEL, model.level());
            assertEquals(Math.min(3, i + 1), model.foodsEatenInLevel());
            assertEquals(before, obstacleCells(model));
            assertEquals(65, model.tickDelayMs());
        }
        assertEquals(250, model.score());
    }

    @Test
    void levelUpObstaclesAreFairAcrossSeeds() {
        for (long seed = 0; seed < 20; seed++) {
            GameModel model = Scenarios.scenario(24, 18, Scenarios.horizontalBody(5, 9, 3),
                    Direction.RIGHT, noObstacles(), new Cell(6, 9), new Random(seed));
            model.requestDirection(Direction.RIGHT);
            for (int i = 0; i < 3; i++) {
                Cell next = model.snake().head().move(model.snake().direction());
                if (i > 0) {
                    model.placeFoodForTest(next);
                }
                model.tick();
            }
            assertEquals(2, model.level());
            Cell food = model.food().cell();
            Set<Cell> unique = new HashSet<>();
            for (Obstacle obstacle : model.obstacles()) {
                Cell c = obstacle.cell();
                assertTrue(unique.add(c));
                assertTrue(Scenarios.inBounds(c, 24, 18));
                assertFalse(model.snake().occupies(c));
                assertNotEquals(food, c);
                assertTrue(Scenarios.manhattan(c, model.snake().head()) > GameModel.HEAD_GUARD_DISTANCE);
                assertNotEquals(1, Scenarios.manhattan(c, food));
            }
            assertEquals(GameModel.OBSTACLES_PER_LEVEL, model.obstacles().size());
        }
    }

    @Test
    void fillingTheBoardEndsTheRunAsAWin() {
        GameModel model = Scenarios.scenario(4, 1,
                List.of(new Cell(2, 0), new Cell(1, 0), new Cell(0, 0)),
                Direction.RIGHT, noObstacles(), new Cell(3, 0), new Random(1));
        model.requestDirection(Direction.RIGHT);
        TickResult result = model.tick();
        assertTrue(result.moved());
        assertTrue(result.ateFood());
        assertTrue(result.gameOver());
        assertTrue(model.won());
        assertEquals(GameState.GAME_OVER, model.state());
        assertNull(model.food());
        assertEquals(List.of(new Cell(3, 0), new Cell(2, 0), new Cell(1, 0), new Cell(0, 0)),
                model.snake().body());
        assertEquals(10, model.score());

        TickResult later = model.tick();
        assertFalse(later.moved());
        assertFalse(later.gameOver(), "win is reported on the transition tick only");
        assertFalse(model.requestDirection(Direction.UP));
    }

    @Test
    void restartClearsRunStateAndStartsRunningImmediately() {
        GameModel model = corridor(6);
        model.requestDirection(Direction.RIGHT);
        model.placeFoodForTest(model.snake().head().move(Direction.RIGHT));
        model.tick();
        model.requestDirection(Direction.DOWN);
        assertEquals(10, model.score());
        assertEquals(4, model.snake().length());

        model.restart();
        assertEquals(GameState.RUNNING, model.state());
        assertEquals(0, model.score());
        assertEquals(1, model.level());
        assertEquals(0, model.foodsEatenInLevel());
        assertFalse(model.won());
        assertEquals(160, model.tickDelayMs());
        assertEquals(3, model.snake().length());
        assertEquals(Direction.RIGHT, model.snake().direction());
        // Start is clamped onto the smaller 10 x 8 board: head (6,6), body (6,6) (5,6) (4,6).
        assertEquals(List.of(new Cell(6, 6), new Cell(5, 6), new Cell(4, 6)), model.snake().body());
        assertNotNull(model.food());
        assertEquals(GameModel.START_OBSTACLES, model.obstacles().size());
        assertFalse(model.snake().occupies(model.food().cell()));
        for (Obstacle obstacle : model.obstacles()) {
            assertFalse(model.snake().occupies(obstacle.cell()));
        }

        // The queued DOWN turn was cleared, so the first tick heads right.
        assertTrue(model.tick().moved());
        assertEquals(new Cell(7, 6), model.snake().head());
    }

    @Test
    void restartAfterAWinClearsTheWonFlag() {
        GameModel model = Scenarios.scenario(4, 1,
                List.of(new Cell(2, 0), new Cell(1, 0), new Cell(0, 0)),
                Direction.RIGHT, noObstacles(), new Cell(3, 0), new Random(1));
        model.requestDirection(Direction.RIGHT);
        model.tick();
        assertTrue(model.won());

        model.restart();
        assertEquals(GameState.RUNNING, model.state());
        assertFalse(model.won());
        assertEquals(0, model.score());
        assertEquals(List.of(new Cell(2, 0), new Cell(1, 0), new Cell(0, 0)), model.snake().body());
        assertNotNull(model.food());
        assertEquals(new Cell(3, 0), model.food().cell());
        assertEquals(0, model.obstacles().size());

        TickResult result = model.tick();
        assertTrue(result.ateFood());
        assertTrue(model.won());
    }
}
