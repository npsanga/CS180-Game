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
    @DisplayName("A wall built from any rectangle registers a collision that resets the player")
    void wallRectanglesCollideAndReset() {
        // Self-contained: does not depend on the contents of any walls{n}.txt.
        java.util.List<Wall> walls = new java.util.ArrayList<>();
        walls.add(new Wall(100, 0, 100, 200, 20)); // x=90..110, y=0..200

        MazeCollision mc = MazeCollision.fromWalls(walls, 200, 200, 20);

        // Overlapping the wall collides and resets to the start.
        assertTrue(mc.touchesWall(95, 50), "player overlapping a wall should collide");
        assertArrayEquals(
                new double[]{MazeCollision.START_X, MazeCollision.START_Y},
                mc.resolvePosition(95, 50),
                "touching a wall sends the player to the start");

        // Clear of the wall on either side, no collision.
        assertFalse(mc.touchesWall(50, 50), "left of the wall should be open");
        assertFalse(mc.touchesWall(150, 50), "right of the wall should be open");
    }

    @Test
    @DisplayName("A thin wall between the player's corners still collides (walk straight up)")
    void thinVerticalWallBetweenCornersCollides() {
        // Reproduces the bug where walking straight up into a narrow vertical
        // wall never registered, because only the four box corners were sampled.
        // Wall at x=100 with thickness 12 covers x=94..106. Player box is 40 wide;
        // positioned at x=80 its corners sit at x=80 and x=119, so the wall falls
        // strictly between them and must still be detected by full-box sampling.
        java.util.List<Wall> walls = new java.util.ArrayList<>();
        walls.add(new Wall(100, 0, 100, 200, 12)); // thin vertical wall

        MazeCollision mc = MazeCollision.fromWalls(walls, 200, 200, 40);

        assertTrue(mc.touchesWall(80, 50),
                "a thin wall crossing the middle of the player box should collide");
    }
}
