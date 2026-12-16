package fr.ensta.tp5.snake.model;

import java.util.Objects;

/** Immutable zero-based grid coordinate: x to the right, y downward. */
public record Cell(int col, int row) {

    public Cell move(Direction direction) {
        Objects.requireNonNull(direction, "direction");
        return new Cell(col + direction.dx(), row + direction.dy());
    }
}
