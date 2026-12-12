/**
 * A simple, process-wide running timer for a single game session.
 *
 * It starts when the player presses Play and is stopped (frozen) when the
 * player wins, so the same elapsed time survives the level-to-level
 * transitions that create fresh GameScreen/EndScreen windows.
 *
 * The class is intentionally headless: it only tracks millisecond timestamps,
 * and the elapsed-time formatting is a pure static function, so it can be
 * unit-tested without any window.
 */
public class GameTimer {

    private static long startMs = 0L;
    private static long stopMs = 0L;
    private static boolean running = false;

    // Accumulated time added to the clock as a penalty (e.g. 0.5s per death),
    // so the displayed time reflects deaths as well as real elapsed time.
    private static long penaltyMs = 0L;

    private GameTimer() {
        // Static-only holder; no instances.
    }

    /** Starts (or restarts) the timer from zero. */
    public static void start() {
        startMs = System.currentTimeMillis();
        stopMs = 0L;
        penaltyMs = 0L;
        running = true;
    }

    /** Freezes the timer at the current moment. */
    public static void stop() {
        if (running) {
            stopMs = System.currentTimeMillis();
            running = false;
        }
    }

    /** Milliseconds elapsed (plus any penalty): live while running, fixed after stop(). */
    public static long elapsedMs() {
        long base;
        if (running) {
            base = System.currentTimeMillis() - startMs;
        } else if (stopMs > 0L) {
            base = stopMs - startMs;
        } else {
            base = 0L;
        }
        return base + penaltyMs;
    }

    /**
     * Adds a penalty (in milliseconds) to the running clock, e.g. 500 ms per
     * death, so the final time counts deaths as extra elapsed time.
     */
    public static void addPenalty(long millis) {
        if (millis > 0L) {
            penaltyMs += millis;
        }
    }

    /** True between start() and stop(). */
    public static boolean isRunning() {
        return running;
    }

    /** Resets the timer to a stopped, zero state. */
    public static void reset() {
        startMs = 0L;
        stopMs = 0L;
        running = false;
    }

    /**
     * Formats an elapsed duration in milliseconds as {@code M:SS} or, when it
     * reaches an hour, {@code H:MM:SS}. Pure and rendering-independent.
     */
    public static String format(long millis) {
        if (millis < 0L) {
            millis = 0L;
        }
        long totalSeconds = millis / 1000L;
        long seconds = totalSeconds % 60L;
        long minutes = (totalSeconds / 60L) % 60L;
        long hours = totalSeconds / 3600L;

        if (hours > 0L) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%d:%02d", minutes, seconds);
    }

    /** Convenience: current elapsed time formatted for display. */
    public static String formattedElapsed() {
        return format(elapsedMs());
    }
}
