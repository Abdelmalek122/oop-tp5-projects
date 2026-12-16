package fr.ensta.tp5.snake.model;

import org.junit.jupiter.api.Nested;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameModelTest {

    private static final List<Cell> NO_OBSTACLES = List.of();

    private static GameModel straight(boolean start) {
        GameModel model = Scenarios.scenario(10, 8, Scenarios.horizontalBody(4, 3, 3),
                Direction.RIGHT, NO_OBSTACLES, new Cell(9, 7), new Random(1));
        if (start) {
            model.requestDirection(Direction.RIGHT);
        }
        return model;
    }

    private static void assertFairObstacles(GameModel model, List<Cell> candidates) {
        Cell food = model.food().cell();
        Set<Cell> unique = new HashSet<>();
        for (Cell c : candidates) {
            assertTrue(Scenarios.inBounds(c, model.cols(), model.rows()), "in bounds: " + c);
            assertTrue(unique.add(c), "duplicate obstacle: " + c);
            assertFalse(model.snake().occupies(c), "obstacle on snake: " + c);
            assertNotEquals(food, c, "obstacle on food");
            assertTrue(Scenarios.manhattan(c, model.snake().head()) > GameModel.HEAD_GUARD_DISTANCE,
                    "obstacle inside head guard: " + c);
            assertNotEquals(1, Scenarios.manhattan(c, food), "obstacle touching food: " + c);
        }
    }

    @Nested
    class InitialLayout {
        @Test
        void defaultModelHasExpectedInitialState() {
            GameModel model = new GameModel();
            assertEquals(24, model.cols());
            assertEquals(18, model.rows());
            assertEquals(GameState.READY, model.state());
            assertEquals(0, model.score());
            assertEquals(1, model.level());
            assertEquals(0, model.foodsEatenInLevel());
            assertFalse(model.won());
            assertEquals(new Snake(new Cell(10, 9), Direction.RIGHT, 3).body(), model.snake().body());
            assertEquals(160, model.tickDelayMs());
            assertNotNull(model.food());
        }

        @Test
        void initialObstaclesAndFoodAreFair() {
            for (long seed = 0; seed < 30; seed++) {
                GameModel model = new GameModel(new Random(seed));
                assertEquals(GameModel.START_OBSTACLES, model.obstacles().size());
                Cell food = model.food().cell();
                assertTrue(Scenarios.inBounds(food, model.cols(), model.rows()));
                assertFalse(model.snake().occupies(food));
                List<Cell> obstacleCells = model.obstacles().stream().map(Obstacle::cell).toList();
                assertFairObstacles(model, obstacleCells);
            }
        }

        @Test
        void obstacleListIsUnmodifiable() {
            GameModel model = new GameModel(new Random(3));
            assertThrows(UnsupportedOperationException.class,
                    () -> model.obstacles().add(new Obstacle(new Cell(0, 0))));
        }

        @Test
        void delayForLevelFollowsDifficultyCurve() {
            int[] expected = {160, 146, 132, 118, 104, 90, 76, 65};
            for (int i = 0; i < expected.length; i++) {
                assertEquals(expected[i], GameModel.delayForLevel(i + 1), "level " + (i + 1));
            }
        }
    }

    @Nested
    class Starting {
        @Test
        void tickWhileReadyIsIdle() {
            GameModel model = straight(false);
            TickResult result = model.tick();
            assertFalse(result.moved());
            assertFalse(result.ateFood());
            assertFalse(result.leveledUp());
            assertFalse(result.gameOver());
            assertEquals(GameState.READY, model.state());
            assertEquals(new Cell(4, 3), model.snake().head());
        }

        @Test
        void oppositeDirectionIsRejectedWhileReady() {
            GameModel model = straight(false);
            assertFalse(model.requestDirection(Direction.LEFT));
            assertEquals(GameState.READY, model.state());
            assertEquals(Direction.RIGHT, model.snake().direction());
        }

        @Test
        void validDirectionStartsTheRun() {
            GameModel model = new GameModel(new Random(7));
            assertTrue(model.requestDirection(Direction.UP));
            assertEquals(GameState.RUNNING, model.state());
            assertEquals(Direction.UP, model.snake().direction());
            TickResult result = model.tick();
            assertTrue(result.moved());
            assertEquals(new Cell(10, 8), model.snake().head());
        }

        @Test
        void pressingCurrentDirectionStartsTheRun() {
            GameModel model = straight(false);
            assertTrue(model.requestDirection(Direction.RIGHT));
            assertEquals(GameState.RUNNING, model.state());
            assertEquals(Direction.RIGHT, model.snake().direction());
            assertTrue(model.tick().moved());
            assertEquals(new Cell(5, 3), model.snake().head());
        }

        @Test
        void nullDirectionIsRejected() {
            GameModel model = straight(false);
            assertThrows(NullPointerException.class, () -> model.requestDirection(null));
        }
    }

    @Nested
    class MovementAndFood {
        @Test
        void tickMovesHeadAndDropsTail() {
            GameModel model = straight(true);
            TickResult result = model.tick();
            assertTrue(result.moved());
            assertFalse(result.ateFood());
            assertFalse(result.leveledUp());
            assertFalse(result.gameOver());
            assertEquals(List.of(new Cell(5, 3), new Cell(4, 3), new Cell(3, 3)), model.snake().body());
            assertEquals(0, model.score());
            assertEquals(new Cell(9, 7), model.food().cell());
            assertEquals(GameState.RUNNING, model.state());
        }

        @Test
        void eatingGrowsSnakeAndAwardsPoints() {
            GameModel model = Scenarios.scenario(10, 8, Scenarios.horizontalBody(3, 3, 3),
                    Direction.RIGHT, NO_OBSTACLES, new Cell(4, 3), new Random(1));
            model.requestDirection(Direction.RIGHT);
            TickResult result = model.tick();
            assertTrue(result.moved());
            assertTrue(result.ateFood());
            assertFalse(result.leveledUp());
            assertFalse(result.gameOver());
            assertEquals(List.of(new Cell(4, 3), new Cell(3, 3), new Cell(2, 3), new Cell(1, 3)),
                    model.snake().body());
            assertEquals(10, model.score());
            assertEquals(1, model.foodsEatenInLevel());
            assertEquals(1, model.level());
            assertEquals(GameState.RUNNING, model.state());
        }

        @Test
        void eatenFoodRespawnsOnAFreeCell() {
            for (long seed = 0; seed < 25; seed++) {
                GameModel model = Scenarios.scenario(10, 8, Scenarios.horizontalBody(3, 3, 3),
                        Direction.RIGHT, NO_OBSTACLES, new Cell(4, 3), new Random(seed));
                model.requestDirection(Direction.RIGHT);
                model.tick();
                Cell food = model.food().cell();
                assertTrue(Scenarios.inBounds(food, 10, 8));
                assertFalse(model.snake().occupies(food), "food respawned on snake");
                for (Obstacle obstacle : model.obstacles()) {
                    assertNotEquals(obstacle.cell(), food);
                }
                assertNotEquals(new Cell(4, 3), food);
            }
        }

        @Test
        void eatingRespawnsFoodOnRemainingFreeCells() {
            // The only free cells are in the top-left corner around the obstacle.
            GameModel model = Scenarios.scenario(5, 2, List.of(
                            new Cell(3, 1), new Cell(2, 1), new Cell(1, 1), new Cell(0, 1)),
                    Direction.RIGHT, List.of(new Cell(2, 0), new Cell(3, 0), new Cell(4, 0)), new Cell(4, 1), new Random(5));
            model.requestDirection(Direction.RIGHT);
            TickResult result = model.tick();
            assertTrue(result.ateFood());
            assertFalse(result.gameOver());
            // Remaining free cells: (0,0) and (1,0).
            Cell food = model.food().cell();
            assertTrue(List.of(new Cell(0, 0), new Cell(1, 0)).contains(food), "unexpected food " + food);
        }
    }

    @Nested
    class Collisions {
        private void assertGameOverWithoutMoving(GameModel model) {
            Cell headBefore = model.snake().head();
            List<Cell> bodyBefore = model.snake().body();
            int scoreBefore = model.score();
            TickResult result = model.tick();
            assertTrue(result.gameOver());
            assertFalse(result.moved());
            assertFalse(result.ateFood());
            assertEquals(GameState.GAME_OVER, model.state());
            assertEquals(headBefore, model.snake().head());
            assertEquals(bodyBefore, model.snake().body());
            assertEquals(scoreBefore, model.score());
        }

        @Test
        void hittingEachWallEndsTheGame() {
            record WallCase(int cols, int rows, List<Cell> body, Direction dir, Cell food) {
            }
            List<WallCase> cases = new ArrayList<>();
            cases.add(new WallCase(6, 4, List.of(new Cell(5, 2), new Cell(4, 2), new Cell(3, 2)), Direction.RIGHT, new Cell(0, 0)));
            cases.add(new WallCase(6, 4, List.of(new Cell(0, 2), new Cell(1, 2), new Cell(2, 2)), Direction.LEFT, new Cell(5, 0)));
            cases.add(new WallCase(6, 4, List.of(new Cell(2, 0), new Cell(2, 1), new Cell(2, 2)), Direction.UP, new Cell(5, 3)));
            cases.add(new WallCase(6, 4, List.of(new Cell(2, 3), new Cell(2, 2), new Cell(2, 1)), Direction.DOWN, new Cell(5, 0)));
            for (WallCase c : cases) {
                GameModel model = Scenarios.scenario(c.cols(), c.rows(), c.body(), c.dir(),
                        NO_OBSTACLES, c.food(), new Random(1));
                assertTrue(model.requestDirection(c.dir()));
                assertGameOverWithoutMoving(model);
            }
        }

        @Test
        void hittingAnObstacleEndsTheGame() {
            GameModel model = Scenarios.scenario(8, 6, Scenarios.horizontalBody(3, 2, 3),
                    Direction.RIGHT, List.of(new Cell(4, 2)), new Cell(7, 5), new Random(1));
            model.requestDirection(Direction.RIGHT);
            assertGameOverWithoutMoving(model);
        }

        @Test
        void hittingOwnBodyEndsTheGame() {
            List<Cell> loop = List.of(
                    new Cell(2, 2), new Cell(2, 1), new Cell(3, 1), new Cell(3, 2),
                    new Cell(3, 3), new Cell(2, 3), new Cell(1, 3), new Cell(1, 2));
            GameModel model = Scenarios.scenario(8, 6, loop, Direction.DOWN,
                    NO_OBSTACLES, new Cell(7, 5), new Random(1));
            model.requestDirection(Direction.DOWN);
            assertGameOverWithoutMoving(model);
        }

        @Test
        void chasingTheVacatingTailIsLegal() {
            List<Cell> loop = List.of(
                    new Cell(1, 1), new Cell(0, 1), new Cell(0, 2),
                    new Cell(1, 2), new Cell(2, 2), new Cell(2, 1));
            GameModel model = Scenarios.scenario(8, 6, loop, Direction.RIGHT,
                    NO_OBSTACLES, new Cell(7, 5), new Random(1));
            model.requestDirection(Direction.RIGHT);
            TickResult result = model.tick();
            assertTrue(result.moved());
            assertFalse(result.gameOver());
            assertEquals(GameState.RUNNING, model.state());
            assertEquals(List.of(new Cell(2, 1), new Cell(1, 1), new Cell(0, 1),
                    new Cell(0, 2), new Cell(1, 2), new Cell(2, 2)), model.snake().body());
        }

        @Test
        void enteringTailCellWhileEatingIsACollision() {
            List<Cell> loop = List.of(
                    new Cell(1, 1), new Cell(0, 1), new Cell(0, 2),
                    new Cell(1, 2), new Cell(2, 2), new Cell(2, 1));
            GameModel model = Scenarios.scenario(8, 6, loop, Direction.RIGHT,
                    NO_OBSTACLES, new Cell(2, 1), new Random(1));
            model.requestDirection(Direction.RIGHT);
            assertGameOverWithoutMoving(model);
            assertEquals(new Cell(2, 1), model.food().cell());
        }

        @Test
        void gameOverIsReportedOnceAndFurtherTicksAreIdle() {
            GameModel model = Scenarios.scenario(6, 4, List.of(new Cell(5, 2), new Cell(4, 2), new Cell(3, 2)),
                    Direction.RIGHT, NO_OBSTACLES, new Cell(0, 0), new Random(1));
            model.requestDirection(Direction.RIGHT);
            assertTrue(model.tick().gameOver());
            for (int i = 0; i < 3; i++) {
                TickResult later = model.tick();
                assertFalse(later.moved());
                assertFalse(later.ateFood());
                assertFalse(later.leveledUp());
                assertFalse(later.gameOver());
                assertEquals(GameState.GAME_OVER, model.state());
                assertEquals(new Cell(5, 2), model.snake().head());
            }
        }

        @Test
        void directionsAreRejectedAfterGameOver() {
            GameModel model = Scenarios.scenario(6, 4, List.of(new Cell(5, 2), new Cell(4, 2), new Cell(3, 2)),
                    Direction.RIGHT, NO_OBSTACLES, new Cell(0, 0), new Random(1));
            model.requestDirection(Direction.RIGHT);
            model.tick();
            assertFalse(model.requestDirection(Direction.UP));
            assertFalse(model.requestDirection(Direction.DOWN));
            assertEquals(GameState.GAME_OVER, model.state());
        }
    }
}
