package fr.ensta.tp5.snake.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Small deterministic fixtures shared by the model tests. */
final class Scenarios {

    private Scenarios() {
    }

    /** A Random that always picks the first candidate, for predictable placement. */
    static Random firstChoice() {
        return new Random(0) {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
    }

    static GameModel scenario(int cols, int rows, List<Cell> body, Direction dir,
                              List<Cell> obstacles, Cell food, Random random) {
        return GameModel.scenario(cols, rows, body, dir, obstacles, food, random);
    }

    /** Head-first horizontal body extending to the left of the head (heading RIGHT). */
    static List<Cell> horizontalBody(int headCol, int headRow, int length) {
        List<Cell> cells = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            cells.add(new Cell(headCol - i, headRow));
        }
        return cells;
    }

    static int manhattan(Cell a, Cell b) {
        return Math.abs(a.col() - b.col()) + Math.abs(a.row() - b.row());
    }

    static boolean inBounds(Cell cell, int cols, int rows) {
        return cell.col() >= 0 && cell.col() < cols && cell.row() >= 0 && cell.row() < rows;
    }
}
