import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * JUnit 5 tests for the persistent top-10 high-score table: qualification
 * (faster is better), sort/trim ordering, and load/save round-trips. Each test
 * uses its own temp file via {@link HighScoreTable#setStorePathForTests(Path)},
 * so no GUI or shared state is required.
 */
class HighScoreTableTest {

    @TempDir
    Path tempDir;

    private Path store;

    @BeforeEach
    void redirectStore() {
        store = tempDir.resolve("scores.txt");
        HighScoreTable.setStorePathForTests(store);
    }

    @Test
    @DisplayName("Any score qualifies while the table has room")
    void everythingQualifiesWhenNotFull() {
        assertTrue(HighScoreTable.qualifies(999_999L),
                "empty table should accept a slow time");
        HighScoreTable.add("A", 5000);
        assertTrue(HighScoreTable.qualifies(6000),
                "table with room should still accept new times");
    }

    @Test
    @DisplayName("Scores are stored sorted fastest-first")
    void scoresSortedByTime() {
        HighScoreTable.add("Slow", 9000);
        HighScoreTable.add("Fast", 1000);
        HighScoreTable.add("Mid", 5000);

        List<HighScoreTable.Score> table = HighScoreTable.getScores();
        assertEquals(3, table.size());
        assertEquals("Fast", table.get(0).name);
        assertEquals("Mid", table.get(1).name);
        assertEquals("Slow", table.get(2).name);
    }

    @Test
    @DisplayName("Adding more than ten scores trims to the fastest ten")
    void trimsToTopTen() {
        for (int i = 0; i < 15; i++) {
            HighScoreTable.add("P" + i, (i + 1) * 1000L);
        }
        List<HighScoreTable.Score> table = HighScoreTable.getScores();
        assertEquals(HighScoreTable.MAX_SCORES, table.size());
        assertEquals(1000L, table.get(0).timeMs, "fastest kept");
        assertEquals(10_000L, table.get(9).timeMs, "slowest kept is the 10th best");
    }

    @Test
    @DisplayName("Once full, only faster-than-10th times qualify")
    void fullTableOnlyAcceptsFaster() {
        for (int i = 0; i < 10; i++) {
            HighScoreTable.add("P" + i, (i + 1) * 1000L); // 1000..10000
        }
        assertTrue(HighScoreTable.qualifies(9_500L), "faster than the 10th qualifies");
        assertFalse(HighScoreTable.qualifies(10_000L), "equal to the 10th does not qualify");
        assertFalse(HighScoreTable.qualifies(20_000L), "slower than the 10th does not qualify");
    }

    @Test
    @DisplayName("The table persists to disk and reloads correctly")
    void persistsAcrossReload() {
        HighScoreTable.add("Ana", 3000);
        HighScoreTable.add("Bo", 1500);

        // Simulate a fresh process: drop in-memory state and re-read the file.
        HighScoreTable.reload();
        List<HighScoreTable.Score> reloaded = HighScoreTable.getScores();

        assertEquals(2, reloaded.size());
        assertEquals("Bo", reloaded.get(0).name);
        assertEquals(1500L, reloaded.get(0).timeMs);
        assertEquals("Ana", reloaded.get(1).name);
    }

    @Test
    @DisplayName("Names with spaces survive the save/load round-trip")
    void preservesNamesWithSpaces() {
        HighScoreTable.add("Jane Q Public", 4200);
        HighScoreTable.reload();

        List<HighScoreTable.Score> reloaded = HighScoreTable.getScores();
        assertEquals(1, reloaded.size());
        assertEquals("Jane Q Public", reloaded.get(0).name);
        assertEquals(4200L, reloaded.get(0).timeMs);
    }

    @Test
    @DisplayName("A brand-new (missing) file is treated as an empty table")
    void missingFileIsEmpty() {
        assertTrue(HighScoreTable.getScores().isEmpty());
        assertTrue(HighScoreTable.qualifies(1234L));
    }
}
