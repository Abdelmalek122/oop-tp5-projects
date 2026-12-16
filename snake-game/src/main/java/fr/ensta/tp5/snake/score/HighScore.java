package fr.ensta.tp5.snake.score;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One saved run. Natural order is "best first": score descending, then level
 * descending, then date descending (newest first).
 */
public record HighScore(int score, int level, LocalDate date) implements Comparable<HighScore> {

    public HighScore {
        if (score <= 0) {
            throw new IllegalArgumentException("score must be positive");
        }
        if (level < 1) {
            throw new IllegalArgumentException("level must be at least 1");
        }
        Objects.requireNonNull(date, "date");
    }

    @Override
    public int compareTo(HighScore other) {
        int byScore = Integer.compare(other.score, score);
        if (byScore != 0) {
            return byScore;
        }
        int byLevel = Integer.compare(other.level, level);
        if (byLevel != 0) {
            return byLevel;
        }
        return other.date.compareTo(date);
    }
}
