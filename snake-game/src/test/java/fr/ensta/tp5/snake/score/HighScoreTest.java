package fr.ensta.tp5.snake.score;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HighScoreTest {

    @Test
    void ordersByScoreDescending() {
        HighScore low = new HighScore(40, 8, LocalDate.of(2026, 12, 15));
        HighScore high = new HighScore(50, 1, LocalDate.of(2020, 1, 1));
        assertTrue(high.compareTo(low) < 0);
        assertTrue(low.compareTo(high) > 0);
    }

    @Test
    void equalScoresPreferHigherLevel() {
        HighScore deep = new HighScore(80, 5, LocalDate.of(2026, 1, 1));
        HighScore shallow = new HighScore(80, 2, LocalDate.of(2026, 12, 15));
        assertTrue(deep.compareTo(shallow) < 0);
    }

    @Test
    void equalScoreAndLevelPreferNewerDate() {
        HighScore newer = new HighScore(80, 5, LocalDate.of(2026, 12, 15));
        HighScore older = new HighScore(80, 5, LocalDate.of(2026, 12, 14));
        assertTrue(newer.compareTo(older) < 0);
    }

    @Test
    void fullyEqualEntriesCompareAsZero() {
        HighScore a = new HighScore(80, 5, LocalDate.of(2026, 12, 15));
        HighScore b = new HighScore(80, 5, LocalDate.of(2026, 12, 15));
        assertEquals(0, a.compareTo(b));
        assertEquals(a, b);
    }

    @Test
    void sortingAMixedListUsesAllTieBreakers() {
        List<HighScore> scores = new ArrayList<>(List.of(
                new HighScore(50, 2, LocalDate.of(2026, 12, 10)),
                new HighScore(80, 1, LocalDate.of(2026, 12, 9)),
                new HighScore(80, 3, LocalDate.of(2026, 12, 8)),
                new HighScore(50, 2, LocalDate.of(2026, 12, 11)),
                new HighScore(80, 3, LocalDate.of(2026, 12, 12))));
        scores.sort(null);
        assertEquals(List.of(
                new HighScore(80, 3, LocalDate.of(2026, 12, 12)),
                new HighScore(80, 3, LocalDate.of(2026, 12, 8)),
                new HighScore(80, 1, LocalDate.of(2026, 12, 9)),
                new HighScore(50, 2, LocalDate.of(2026, 12, 11)),
                new HighScore(50, 2, LocalDate.of(2026, 12, 10))), scores);
    }

    @Test
    void rejectsNonPositiveScores() {
        assertThrows(IllegalArgumentException.class, () -> new HighScore(0, 1, LocalDate.of(2026, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> new HighScore(-10, 1, LocalDate.of(2026, 1, 1)));
    }

    @Test
    void rejectsLevelsBelowOne() {
        assertThrows(IllegalArgumentException.class, () -> new HighScore(10, 0, LocalDate.of(2026, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> new HighScore(10, -3, LocalDate.of(2026, 1, 1)));
    }

    @Test
    void rejectsMissingDate() {
        assertThrows(NullPointerException.class, () -> new HighScore(10, 1, null));
    }
}
