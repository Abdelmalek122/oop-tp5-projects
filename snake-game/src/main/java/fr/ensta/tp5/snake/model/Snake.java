package fr.ensta.tp5.snake.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Head-first list of occupied cells. Knows nothing about the board; {@link GameModel}
 * decides where the snake may move and then reports the move here.
 */
public final class Snake {

    private final Deque<Cell> body = new ArrayDeque<>();
    private Direction direction;

    /** Builds a straight snake with {@code initialLength} cells behind {@code head}. */
    public Snake(Cell head, Direction direction, int initialLength) {
        Objects.requireNonNull(head, "head");
        this.direction = Objects.requireNonNull(direction, "direction");
        if (initialLength < 1) {
            throw new IllegalArgumentException("initialLength must be at least 1");
        }
        Cell cursor = head;
        for (int i = 0; i < initialLength; i++) {
            body.addLast(cursor);
            cursor = cursor.move(direction.opposite());
        }
    }

    private Snake(List<Cell> bodyHeadFirst, Direction direction) {
        this.direction = Objects.requireNonNull(direction, "direction");
        for (Cell cell : bodyHeadFirst) {
            body.addLast(Objects.requireNonNull(cell, "cell"));
        }
    }

    /** Test/layout seam: creates a snake from an explicit head-first body. */
    static Snake fromBody(List<Cell> bodyHeadFirst, Direction direction) {
        Objects.requireNonNull(bodyHeadFirst, "bodyHeadFirst");
        if (bodyHeadFirst.isEmpty()) {
            throw new IllegalArgumentException("body must not be empty");
        }
        return new Snake(bodyHeadFirst, direction);
    }

    /** Immutable snapshot of the segments, head first. */
    public List<Cell> body() {
        return List.copyOf(new ArrayList<>(body));
    }

    public Cell head() {
        return body.peekFirst();
    }

    public Cell tail() {
        return body.peekLast();
    }

    public int length() {
        return body.size();
    }

    public Direction direction() {
        return direction;
    }

    public void setDirection(Direction direction) {
        this.direction = Objects.requireNonNull(direction, "direction");
    }

    public boolean occupies(Cell cell) {
        return body.contains(cell);
    }

    /**
     * True when {@code nextHead} hits the body. When the tail is about to vacate its cell
     * (a non-growing move), the current tail cell is not an obstacle.
     */
    public boolean collidesWithSelf(Cell nextHead, boolean tailMoves) {
        int lastIndex = body.size() - 1;
        int index = 0;
        for (Cell segment : body) {
            if (tailMoves && index == lastIndex) {
                break;
            }
            if (segment.equals(nextHead)) {
                return true;
            }
            index++;
        }
        return false;
    }

    /** Moves the head to {@code newHead}, keeping the tail when the snake grows. */
    public void moveTo(Cell newHead, boolean grow) {
        body.addFirst(Objects.requireNonNull(newHead, "newHead"));
        if (!grow) {
            body.removeLast();
        }
    }
}
