package fr.ensta.tp5.snake.model;

import java.util.Objects;

/** A fixed stone blocking one grid cell. */
public record Obstacle(Cell cell) {
    public Obstacle {
        Objects.requireNonNull(cell, "cell");
    }
}
