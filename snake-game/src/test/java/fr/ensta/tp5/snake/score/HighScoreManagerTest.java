package fr.ensta.tp5.snake.score;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HighScoreManagerTest {

    private static final LocalDate FIXED_DATE = LocalDate.of(2026, 12, 15);
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-15T10:15:30Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private Path scoresFile() {
        return tempDir.resolve("data").resolve("highscores.csv");
    }

    private static HighScore entry(int score, int level, String date) {
        return new HighScore(score, level, LocalDate.parse(date));
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    @Test
    void missingFileLoadsAsEmptyAndIsNotCreated() {
        Path file = scoresFile();
        HighScoreManager manager = new HighScoreManager(file, FIXED_CLOCK);
        assertEquals(List.of(), manager.load());
        assertFalse(Files.exists(file));
        assertEquals(file, manager.file());
    }

    @Test
    void recordCreatesParentDirectoriesAndPersistsAcrossInstances() {
        Path file = scoresFile();
        HighScoreManager manager = new HighScoreManager(file, FIXED_CLOCK);
        HighScoreManager.RecordResult result = manager.record(120, 4);

        assertEquals(1, result.rank());
        assertTrue(result.entered());
        assertTrue(result.newBest());
        assertEquals(List.of(new HighScore(120, 4, FIXED_DATE)), result.scores());
        assertTrue(Files.isRegularFile(file));

        HighScoreManager reopened = new HighScoreManager(file, FIXED_CLOCK);
        assertEquals(List.of(new HighScore(120, 4, FIXED_DATE)), reopened.load());
    }

    @Test
    void fileIsHumanReadableCsvWithHeader() throws IOException {
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        manager.record(35, 2);
        manager.record(120, 4);
        String content = read(scoresFile());
        assertEquals("score,level,date\n120,4,2026-12-15\n35,2,2026-12-15\n", content);
        assertFalse(Files.exists(scoresFile().resolveSibling("highscores.csv.tmp")), "temp file is cleaned up");
    }

    @Test
    void insertedScoresStaySortedAndReportRank() {
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        assertEquals(1, manager.record(50, 2).rank());
        assertEquals(1, manager.record(120, 4).rank());
        HighScoreManager.RecordResult middle = manager.record(80, 1);
        assertEquals(2, middle.rank());
        assertTrue(middle.entered());
        assertFalse(middle.newBest());
        assertEquals(List.of(entry(120, 4, "2026-12-15"), entry(80, 1, "2026-12-15"),
                entry(50, 2, "2026-12-15")), manager.load());
    }

    @Test
    void nonPositiveScoresAreRejectedWithoutTouchingTheFile() {
        Path file = scoresFile();
        HighScoreManager manager = new HighScoreManager(file, FIXED_CLOCK);
        HighScoreManager.RecordResult zero = manager.record(0, 3);
        assertEquals(0, zero.rank());
        assertFalse(zero.entered());
        assertFalse(zero.newBest());
        assertEquals(List.of(), zero.scores());
        assertFalse(Files.exists(file));

        manager.record(50, 2);
        String before = Files.exists(file) ? safeRead(file) : "";
        assertEquals(0, manager.record(0, 5).rank());
        assertEquals(0, manager.record(-20, 5).rank());
        assertEquals(before, safeRead(file));
    }

    @Test
    void tableNeverHoldsMoreThanFiveScores() throws IOException {
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        int[] scores = {10, 70, 30, 60, 20, 50, 40};
        for (int score : scores) {
            manager.record(score, 1);
        }
        List<Integer> top = manager.load().stream().map(HighScore::score).toList();
        assertEquals(List.of(70, 60, 50, 40, 30), top);
        List<String> lines = Files.readAllLines(scoresFile());
        assertEquals(6, lines.size(), "header plus five rows");
        assertEquals("score,level,date", lines.get(0));
    }

    @Test
    void scoreThatMissesTheCutIsNotWritten() throws IOException {
        Path file = scoresFile();
        HighScoreManager manager = new HighScoreManager(file, FIXED_CLOCK);
        for (int score = 10; score <= 50; score += 10) {
            manager.record(score, 1);
        }
        String before = read(file);
        HighScoreManager.RecordResult result = manager.record(5, 8);
        assertEquals(0, result.rank());
        assertFalse(result.entered());
        assertEquals(5, result.scores().size());
        assertEquals(before, read(file), "file is untouched when the score does not place");
    }

    @Test
    void tieBreakersDecideWhoTakesTheLastSpot() {
        Path file = scoresFile();
        write(file, "score,level,date\n50,1,2026-12-01\n40,1,2026-12-01\n30,1,2026-12-01\n"
                + "20,1,2026-12-01\n10,1,2026-12-20\n");
        HighScoreManager manager = new HighScoreManager(file, FIXED_CLOCK);

        // Same score and level as 5th place, but older date: ranked 6th, does not place.
        HighScoreManager.RecordResult older = manager.record(10, 1);
        assertEquals(0, older.rank());
        assertFalse(older.entered());

        // Same score, higher level: beats the 5th place on level and enters at rank 5.
        HighScoreManager.RecordResult higherLevel = manager.record(10, 2);
        assertEquals(5, higherLevel.rank());
        assertEquals(List.of(50, 40, 30, 20, 10), higherLevel.scores().stream().map(HighScore::score).toList());
        assertEquals(2, higherLevel.scores().get(4).level());

        // Same score and level, newer date: beats the older remaining 5th place.
        write(file, "score,level,date\n50,1,2026-12-01\n40,1,2026-12-01\n30,1,2026-12-01\n"
                + "20,1,2026-12-01\n10,1,2026-12-01\n");
        HighScoreManager.RecordResult newer = manager.record(10, 1);
        assertEquals(5, newer.rank());
        assertEquals(FIXED_DATE, newer.scores().get(4).date());
    }

    @Test
    void higherScoreAlwaysTakesTheLastSpotEvenAtLowLevel() {
        Path file = scoresFile();
        write(file, "score,level,date\n90,8,2026-12-01\n80,8,2026-12-01\n70,8,2026-12-01\n"
                + "60,8,2026-12-01\n50,8,2026-12-01\n");
        HighScoreManager manager = new HighScoreManager(file, FIXED_CLOCK);
        HighScoreManager.RecordResult result = manager.record(55, 1);
        assertEquals(5, result.rank());
        assertEquals(List.of(90, 80, 70, 60, 55), result.scores().stream().map(HighScore::score).toList());
        assertEquals(entry(55, 1, "2026-12-15"), result.scores().get(4));
    }

    @Test
    void identicalRunsOnTheSameDayAreBothKeptWhileThereIsRoom() {
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        assertEquals(1, manager.record(50, 2).rank());
        assertEquals(2, manager.record(50, 2).rank());
        assertEquals(List.of(entry(50, 2, "2026-12-15"), entry(50, 2, "2026-12-15")), manager.load());
    }

    @Test
    void corruptAndInvalidLinesAreSkipped() throws IOException {
        write(scoresFile(), "\uFEFFscore,level,date\n"
                + "\n"
                + "60,1,2026-12-03\n"
                + "not-a-score,2,2026-01-01\n"
                + "50,2\n"
                + "45,2,2026-12-02\n"
                + "70,2,2026-13-40\n"
                + "70,0,2026-01-01\n"
                + "-5,2,2026-01-01\n"
                + "0,2,2026-01-01\n"
                + "40,2,2026-01-01,extra\n"
                + "  35 , 3 , 2026-12-01 \n"
                + "44,two,2026-01-01\n"
                + "44,2,01/01/2026\n"
                + "   \n");
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        assertEquals(List.of(entry(60, 1, "2026-12-03"), entry(45, 2, "2026-12-02"),
                entry(35, 3, "2026-12-01")), manager.load());
    }

    @Test
    void loadSortsAndTrimsAnOversizedFile() throws IOException {
        write(scoresFile(), "score,level,date\n"
                + "10,1,2026-12-01\n"
                + "90,2,2026-12-01\n"
                + "30,1,2026-12-01\n"
                + "70,1,2026-12-01\n"
                + "20,1,2026-12-01\n"
                + "80,1,2026-12-01\n"
                + "40,1,2026-12-01\n");
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        assertEquals(List.of(90, 80, 70, 40, 30), manager.load().stream().map(HighScore::score).toList());

        HighScoreManager.RecordResult result = manager.record(100, 1);
        assertEquals(1, result.rank());
        assertEquals(List.of(100, 90, 80, 70, 40), manager.load().stream().map(HighScore::score).toList());
        assertEquals(6, Files.readAllLines(scoresFile()).size());
    }

    @Test
    void garbageOnlyFileLoadsEmptyAndCanBeReplaced() throws IOException {
        write(scoresFile(), "this is not a leaderboard\n<<<>>>\n");
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        assertEquals(List.of(), manager.load());
        HighScoreManager.RecordResult result = manager.record(55, 2);
        assertEquals(1, result.rank());
        assertEquals(List.of(entry(55, 2, "2026-12-15")), manager.load());
    }

    @Test
    void headerOnlyFileLoadsEmpty() throws IOException {
        write(scoresFile(), "score,level,date\n");
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        assertEquals(List.of(), manager.load());
    }

    @Test
    void recordDateComesFromTheInjectedClock() {
        MutableClock clock = new MutableClock("2026-12-15T23:00:00Z");
        HighScoreManager manager = new HighScoreManager(scoresFile(), clock);
        manager.record(10, 1);
        clock.set("2026-12-16T08:00:00Z");
        manager.record(20, 2);
        clock.set("2026-12-17T00:00:01Z");
        manager.record(30, 1);

        List<HighScore> loaded = manager.load();
        assertEquals(List.of(
                entry(30, 1, "2026-12-17"),
                entry(20, 2, "2026-12-16"),
                entry(10, 1, "2026-12-15")), loaded);
    }

    @Test
    void defaultConstructorUsesTodaysDate() {
        LocalDate before = LocalDate.now();
        HighScoreManager manager = new HighScoreManager(scoresFile());
        HighScoreManager.RecordResult result = manager.record(25, 1);
        LocalDate after = LocalDate.now();
        assertEquals(1, result.rank());
        assertNotNull(result.scores().get(0).date());
        assertTrue(!result.scores().get(0).date().isBefore(before) && !result.scores().get(0).date().isAfter(after));
    }

    @Test
    void recordRejectsImpossibleLevel() {
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        assertEquals(0, manager.record(20, 0).rank());
        assertEquals(List.of(), manager.load());
    }

    @Test
    void loadedListIsUnmodifiable() {
        HighScoreManager manager = new HighScoreManager(scoresFile(), FIXED_CLOCK);
        manager.record(20, 1);
        List<HighScore> loaded = manager.load();
        try {
            loaded.add(entry(99, 9, "2026-12-15"));
            throw new AssertionError("expected unmodifiable list");
        } catch (UnsupportedOperationException expected) {
            // ok
        }
    }

    private void write(Path file, String content) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private String safeRead(Path file) {
        try {
            return read(file);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Clock whose instant tests can advance. */
    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone = ZoneOffset.UTC;

        MutableClock(String instant) {
            this.instant = Instant.parse(instant);
        }

        void set(String instant) {
            this.instant = Instant.parse(instant);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
