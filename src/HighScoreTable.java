import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Persistent top-10 high-score table for completed game sessions. Faster
 * times rank higher (position 1 = fastest time ever recorded). The table is
 * shared by all players on this install and saved to {@code assets/scores.txt}
 * in a simple, human-readable text format.
 *
 * This class is intentionally headless: loading, saving, and the core
 * qualifies/add logic use only file I/O and collections, so they can be
 * unit-tested without any window or GUI. Tests redirect storage to a temp
 * file via {@link #setStorePathForTests(Path)}.
 */
public class HighScoreTable {

    /** Maximum number of scores kept in the table. */
    public static final int MAX_SCORES = 10;

    /** Default path to the persistent score file (relative to the working dir). */
    public static final String DEFAULT_SCORE_FILE = "assets/scores.txt";

    /**
     * A single high-score entry: the player's username and the elapsed time in
     * milliseconds.
     */
    public static class Score {
        public final String name;
        public final long timeMs;

        public Score(String name, long timeMs) {
            this.name = name;
            this.timeMs = timeMs;
        }
    }

    // The in-memory table (sorted by ascending time, fastest first).
    private static Path storePath = Path.of(DEFAULT_SCORE_FILE);
    private static List<Score> scores = new ArrayList<>();
    private static boolean loaded = false;

    private HighScoreTable() {
        // Static-only holder; no instances.
    }

    /**
     * Loads scores from the store file if not already loaded. A missing file
     * is treated as an empty table (first run).
     */
    public static void load() {
        if (loaded) {
            return;
        }
        scores = new ArrayList<>();
        if (!Files.exists(storePath)) {
            loaded = true;
            return;
        }
        try {
            for (String rawLine : Files.readAllLines(storePath)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                // Format: name<TAB>timeMs  (tab-separated; names may contain spaces)
                int tab = line.indexOf('\t');
                if (tab < 0) {
                    System.out.println("Warning: skipping malformed score line: " + rawLine);
                    continue;
                }
                String name = line.substring(0, tab);
                String timeStr = line.substring(tab + 1).trim();
                long timeMs = Long.parseLong(timeStr);
                scores.add(new Score(name, timeMs));
            }
            scores.sort(Comparator.comparingLong(s -> s.timeMs));
        } catch (IOException | NumberFormatException e) {
            System.out.println("Warning: Could not load high scores - " + e.getMessage());
        }
        loaded = true;
    }

    /**
     * Saves the current in-memory table to the store file. Creates the parent
     * directory if needed. Silently ignores I/O errors (logged to stdout).
     */
    public static void save() {
        try {
            Path parent = storePath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<String> lines = new ArrayList<>();
            lines.add("# Top 10 high scores (fastest first)");
            lines.add("# Format: name<TAB>elapsed_ms");
            for (Score s : scores) {
                // Strip any tabs a name might contain so the format stays parseable.
                lines.add(s.name.replace("\t", " ") + "\t" + s.timeMs);
            }
            Files.write(storePath, lines);
        } catch (IOException e) {
            System.out.println("Warning: Could not save high scores - " + e.getMessage());
        }
    }

    /**
     * True if the given {@code timeMs} would rank in the top 10 (either the
     * table is not yet full, or this time is faster than the current slowest).
     */
    public static boolean qualifies(long timeMs) {
        load();
        if (scores.size() < MAX_SCORES) {
            return true;
        }
        return timeMs < scores.get(scores.size() - 1).timeMs;
    }

    /**
     * Adds a new score, keeps the table sorted by ascending time, trims to the
     * top {@link #MAX_SCORES}, and saves to disk. Returns the resulting table.
     */
    public static List<Score> add(String name, long timeMs) {
        load();
        scores.add(new Score(name, timeMs));
        scores.sort(Comparator.comparingLong(s -> s.timeMs));
        if (scores.size() > MAX_SCORES) {
            scores = new ArrayList<>(scores.subList(0, MAX_SCORES));
        }
        save();
        return getScores();
    }

    /** Returns a copy of the current table (for a future leaderboard screen). */
    public static List<Score> getScores() {
        load();
        return new ArrayList<>(scores);
    }

    /** Forces the next access to re-read from the store file. */
    public static void reload() {
        loaded = false;
    }

    /**
     * Redirects storage to a different file (used by tests) and forces a
     * reload on next access. Passing {@code null} restores the default path.
     */
    public static void setStorePathForTests(Path path) {
        storePath = (path != null) ? path : Path.of(DEFAULT_SCORE_FILE);
        scores = new ArrayList<>();
        loaded = false;
    }
}
