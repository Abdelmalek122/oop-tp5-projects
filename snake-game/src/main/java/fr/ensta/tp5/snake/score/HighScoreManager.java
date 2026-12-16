package fr.ensta.tp5.snake.score;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Persists the top five scores as a small CSV file ({@code score,level,date}).
 * Loading is deliberately tolerant: unreadable, blank, malformed or out-of-range
 * rows are skipped instead of breaking the leaderboard.
 */
public final class HighScoreManager {

    public static final int MAX_ENTRIES = 5;
    private static final String HEADER = "score,level,date";

    /** Outcome of recording a run: the resulting table and the run's 1-based rank (0 = did not place). */
    public record RecordResult(List<HighScore> scores, int rank) {
        public boolean entered() {
            return rank > 0;
        }

        public boolean newBest() {
            return rank == 1;
        }
    }

    private final Path file;
    private final Clock clock;

    public HighScoreManager(Path file) {
        this(file, Clock.systemDefaultZone());
    }

    public HighScoreManager(Path file, Clock clock) {
        this.file = Objects.requireNonNull(file, "file");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Path file() {
        return file;
    }

    /** Reads the table sorted best-first and trimmed to five entries. Never throws on bad data. */
    public List<HighScore> load() {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return List.of();
        }
        List<HighScore> scores = new ArrayList<>();
        for (String raw : lines) {
            HighScore parsed = parseLine(raw);
            if (parsed != null) {
                scores.add(parsed);
            }
        }
        scores.sort(Comparator.naturalOrder());
        if (scores.size() > MAX_ENTRIES) {
            scores = new ArrayList<>(scores.subList(0, MAX_ENTRIES));
        }
        return List.copyOf(scores);
    }

    /**
     * Offers a finished run to the leaderboard. Non-positive scores (or invalid levels)
     * are ignored; a run that does not place leaves the file untouched.
     */
    public RecordResult record(int score, int level) {
        List<HighScore> current = load();
        if (score <= 0 || level < 1) {
            return new RecordResult(current, 0);
        }
        HighScore candidate = new HighScore(score, level, LocalDate.now(clock));
        List<HighScore> all = new ArrayList<>(current);
        all.add(candidate);
        all.sort(Comparator.naturalOrder());

        // Compare by identity: equal-valued runs are separate rows and keep insertion order.
        int index = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) == candidate) {
                index = i;
                break;
            }
        }
        int limit = Math.min(MAX_ENTRIES, all.size());
        if (index < 0 || index >= limit) {
            return new RecordResult(current, 0);
        }
        List<HighScore> top = List.copyOf(all.subList(0, limit));
        save(top);
        return new RecordResult(top, index + 1);
    }

    private static HighScore parseLine(String raw) {
        if (raw == null) {
            return null;
        }
        String line = raw.replace("\uFEFF", "").trim();
        if (line.isEmpty()) {
            return null;
        }
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            return null;
        }
        try {
            int score = Integer.parseInt(parts[0].trim());
            int level = Integer.parseInt(parts[1].trim());
            LocalDate date = LocalDate.parse(parts[2].trim());
            return new HighScore(score, level, date);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void save(List<HighScore> scores) {
        try {
            Path absolute = file.toAbsolutePath();
            Path parent = absolute.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            StringBuilder csv = new StringBuilder(HEADER).append('\n');
            for (HighScore entry : scores) {
                csv.append(entry.score()).append(',')
                        .append(entry.level()).append(',')
                        .append(entry.date()).append('\n');
            }
            Path temp = absolute.resolveSibling(absolute.getFileName().toString() + ".tmp");
            Files.writeString(temp, csv.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save high scores to " + file, e);
        }
    }
}
