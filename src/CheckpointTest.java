import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Rectangle2D;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 tests for checkpoints: touching one moves the player's spawn point to
 * it, while not touching one leaves the spawn point unchanged. Activated
 * checkpoints keep the spawn point pinned even after the player moves away.
 *
 * These run headless (java.awt.geom.Rectangle2D only) and require no window.
 */
class CheckpointTest {

    private static final double DEFAULT_SPAWN_X = 4.0;
    private static final double DEFAULT_SPAWN_Y = 4.0;

    @Test
    @DisplayName("A player away from a checkpoint does not move the spawn point")
    void playerAwayFromCheckpointKeepsSpawn() {
        Checkpoint cp = new Checkpoint(300, 300);
        Rectangle2D player = new Rectangle2D.Double(50, 50, 40, 40);

        double[] spawn = Checkpoint.applySpawn(
                player, List.of(cp), DEFAULT_SPAWN_X, DEFAULT_SPAWN_Y);

        assertArrayEquals(new double[]{DEFAULT_SPAWN_X, DEFAULT_SPAWN_Y}, spawn, 1e-9);
        assertFalse(cp.isActivated(), "untouched checkpoint should stay inactive");
    }

    @Test
    @DisplayName("A player touching a checkpoint moves the spawn point there")
    void playerTouchingCheckpointSetsSpawn() {
        Checkpoint cp = new Checkpoint(300, 300);
        Rectangle2D player = new Rectangle2D.Double(300, 300, 40, 40);

        double[] spawn = Checkpoint.applySpawn(
                player, List.of(cp), DEFAULT_SPAWN_X, DEFAULT_SPAWN_Y);

        assertArrayEquals(new double[]{300, 300}, spawn, 1e-9);
        assertTrue(cp.isActivated(), "touched checkpoint should be activated");
    }

    @Test
    @DisplayName("An activated checkpoint keeps the spawn point after the player leaves")
    void activatedCheckpointKeepsSpawnWhenPlayerMovesAway() {
        Checkpoint cp = new Checkpoint(300, 300);
        Rectangle2D player = new Rectangle2D.Double(300, 300, 40, 40);

        Checkpoint.applySpawn(player, List.of(cp), DEFAULT_SPAWN_X, DEFAULT_SPAWN_Y);

        // Player walks away; spawn should remain at the activated checkpoint.
        Rectangle2D moved = new Rectangle2D.Double(50, 50, 40, 40);
        double[] spawn = Checkpoint.applySpawn(moved, List.of(cp), 300, 300);

        assertArrayEquals(new double[]{300, 300}, spawn, 1e-9);
    }

    @Test
    @DisplayName("The most recently touched checkpoint becomes the spawn point")
    void laterCheckpointOverridesEarlier() {
        Checkpoint first = new Checkpoint(200, 200);
        Checkpoint second = new Checkpoint(400, 400);

        // First touch the near checkpoint.
        Checkpoint.applySpawn(
                new Rectangle2D.Double(200, 200, 40, 40),
                List.of(first, second), DEFAULT_SPAWN_X, DEFAULT_SPAWN_Y);

        // Then touch the farther one while the first stays activated.
        double[] spawn = Checkpoint.applySpawn(
                new Rectangle2D.Double(400, 400, 40, 40),
                List.of(first, second), 200, 200);

        assertArrayEquals(new double[]{400, 400}, spawn, 1e-9);
        // Only the most recently touched checkpoint stays activated.
        assertFalse(first.isActivated(), "earlier checkpoint should deactivate");
        assertTrue(second.isActivated(), "latest checkpoint should stay activated");
    }
}
