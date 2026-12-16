package fr.ensta.tp5.snake.model;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnakeTest {

    @Nested
    class Construction {
        @Test
        void buildsBodyBehindHeadOppositeToDirection() {
            Snake snake = new Snake(new Cell(10, 9), Direction.RIGHT, 3);
            assertEquals(List.of(new Cell(10, 9), new Cell(9, 9), new Cell(8, 9)), snake.body());
            assertEquals(new Cell(10, 9), snake.head());
            assertEquals(new Cell(8, 9), snake.tail());
            assertEquals(3, snake.length());
            assertEquals(Direction.RIGHT, snake.direction());
        }

        @Test
        void buildsVerticalBodyForVerticalDirection() {
            Snake snake = new Snake(new Cell(4, 4), Direction.UP, 3);
            assertEquals(List.of(new Cell(4, 4), new Cell(4, 5), new Cell(4, 6)), snake.body());
        }

        @Test
        void supportsLengthOfOne() {
            Snake snake = new Snake(new Cell(0, 0), Direction.DOWN, 1);
            assertEquals(List.of(new Cell(0, 0)), snake.body());
        }

        @Test
        void rejectsInvalidArguments() {
            assertThrows(IllegalArgumentException.class, () -> new Snake(new Cell(0, 0), Direction.RIGHT, 0));
            assertThrows(NullPointerException.class, () -> new Snake(null, Direction.RIGHT, 1));
            assertThrows(NullPointerException.class, () -> new Snake(new Cell(0, 0), null, 1));
        }
    }

    @Nested
    class Movement {
        @Test
        void moveWithoutGrowthDropsTail() {
            Snake snake = new Snake(new Cell(10, 9), Direction.RIGHT, 3);
            snake.moveTo(new Cell(11, 9), false);
            assertEquals(List.of(new Cell(11, 9), new Cell(10, 9), new Cell(9, 9)), snake.body());
            assertEquals(3, snake.length());
        }

        @Test
        void moveWithGrowthKeepsTail() {
            Snake snake = new Snake(new Cell(10, 9), Direction.RIGHT, 3);
            snake.moveTo(new Cell(11, 9), true);
            assertEquals(List.of(new Cell(11, 9), new Cell(10, 9), new Cell(9, 9), new Cell(8, 9)), snake.body());
            assertEquals(4, snake.length());
        }

        @Test
        void setDirectionUpdatesHeading() {
            Snake snake = new Snake(new Cell(10, 9), Direction.RIGHT, 3);
            snake.setDirection(Direction.UP);
            assertEquals(Direction.UP, snake.direction());
            assertThrows(NullPointerException.class, () -> snake.setDirection(null));
        }

        @Test
        void bodySnapshotIsUnmodifiableAndDetached() {
            Snake snake = new Snake(new Cell(2, 2), Direction.RIGHT, 3);
            List<Cell> before = snake.body();
            assertThrows(UnsupportedOperationException.class, () -> before.add(new Cell(9, 9)));
            snake.moveTo(new Cell(3, 2), false);
            assertEquals(List.of(new Cell(2, 2), new Cell(1, 2), new Cell(0, 2)), before);
            assertEquals(new Cell(3, 2), snake.head());
        }
    }

    @Nested
    class SelfCollision {
        /** Head (2,2) heading down; (2,3) is a mid-body segment, tail is (1,2). */
        private Snake loopSnake() {
            return Snake.fromBody(List.of(
                    new Cell(2, 2), new Cell(2, 1), new Cell(3, 1), new Cell(3, 2),
                    new Cell(3, 3), new Cell(2, 3), new Cell(1, 3), new Cell(1, 2)),
                    Direction.DOWN);
        }

        @Test
        void detectsMidBodyCollision() {
            Snake snake = loopSnake();
            assertTrue(snake.collidesWithSelf(new Cell(2, 3), true));
            assertTrue(snake.collidesWithSelf(new Cell(2, 3), false));
        }

        @Test
        void ignoresTailCellWhenTailWillVacate() {
            // Body forms a loop whose tail sits right of the head: moving right enters the tail.
            Snake snake = Snake.fromBody(List.of(
                    new Cell(1, 1), new Cell(0, 1), new Cell(0, 2),
                    new Cell(1, 2), new Cell(2, 2), new Cell(2, 1)),
                    Direction.RIGHT);
            assertFalse(snake.collidesWithSelf(new Cell(2, 1), true));
            assertTrue(snake.collidesWithSelf(new Cell(2, 1), false));
        }

        @Test
        void freeCellNeverCollides() {
            Snake snake = loopSnake();
            assertFalse(snake.collidesWithSelf(new Cell(2, 4), true));
        }

        @Test
        void occupiesReportsEverySegment() {
            Snake snake = new Snake(new Cell(3, 3), Direction.RIGHT, 3);
            assertTrue(snake.occupies(new Cell(3, 3)));
            assertTrue(snake.occupies(new Cell(2, 3)));
            assertTrue(snake.occupies(new Cell(1, 3)));
            assertFalse(snake.occupies(new Cell(0, 3)));
            assertFalse(snake.occupies(new Cell(3, 4)));
        }
    }
}
