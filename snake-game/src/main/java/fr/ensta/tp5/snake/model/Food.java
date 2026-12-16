package fr.ensta.tp5.snake.model;

import java.util.Objects;

/** A piece of fruit sitting on one grid cell. */
public record Food(Cell cell) {
    public Food {
        Objects.requireNonNull(cell, "cell");
    }
}
