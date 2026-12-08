import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 tests for the maze collision rule: when the player touches the level
 * sprite (an opaque pixel), the player is sent back to the start position.
 *
 * These run headless and do not depend on Swing rendering, which also proves
 * that collision still works once the level becomes invisible (rendering is
 * decoupled from the alpha-based collision data).
 */
class MazeCollisionTest {

    /**
     * Builds a small synthetic maze on a 200x200 transparent (walkable) canvas
     * with one opaque wall block at x=100..139, y=0..39. View size equals image
     * size so screen coordinates map 1:1 to image pixels.
     */
    private static MazeCollision syntheticLevel() {
        int size = 200;
        int playerSize = 40;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int x = 100; x < 140; x++) {
            for (int y = 0; y < 40; y++) {
                img.setRGB(x, y, 0xFF2D2D46); // fully opaque wall pixel
            }
        }
        return new MazeCollision(img, size, size, playerSize);
    }

    @Test
    @DisplayName("A player overlapping a wall is returned to the start position")
    void playerTouchingWallResetsToStart() {
        MazeCollision mc = syntheticLevel();

        assertTrue(mc.touchesWall(100.0, 0.0), "position overlaps an opaque wall");

        double[] resolved = mc.resolvePosition(100.0, 0.0);
        assertArrayEquals(
                new double[]{MazeCollision.START_X, MazeCollision.START_Y},
                resolved,
                "collision must move the player back to the top-left start");
    }

    @Test
    @DisplayName("A player on a walkable path keeps its position")
    void playerOnPathIsUnchanged() {
        MazeCollision mc = syntheticLevel();

        double x = 50.0, y = 120.0; // clearly transparent area
        assertFalse(mc.touchesWall(x, y), "open corridor should not collide");

        double[] resolved = mc.resolvePosition(x, y);
        assertArrayEquals(new double[]{x, y}, resolved,
                "no collision means the position is unchanged");
    }

    @Test
    @DisplayName("The real level1.png registers wall collisions that reset the player")
    void realLevelCollidesOnWalls() throws Exception {
        MazeCollision mc = MazeCollision.fromLevel(1, 800, 600, 40);

        boolean foundWall = false;
        for (int y = 0; y < 600 && !foundWall; y += 40) {
            for (int x = 0; x < 800 && !foundWall; x += 40) {
                if (mc.touchesWall(x, y)) {
                    foundWall = true;
                    double[] resolved = mc.resolvePosition(x, y);
                    assertArrayEquals(
                            new double[]{MazeCollision.START_X, MazeCollision.START_Y},
                            resolved,
                            "touching a real level wall sends the player to the start");
                }
            }
        }
        assertTrue(foundWall, "level1.png should contain at least one wall");
    }
}
