import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Headless collision tests for the code-driven wall engine: parsing,
 * rasterization, and that a {@link MazeCollision} built from walls agrees with
 * the rectangle a wall covers.
 */
class WallTest {

    @Test
    @DisplayName("A wall rasterizes to opaque pixels along its rectangle")
    void rasterizeMarksOpaquePixels() {
        List<Wall> walls = new ArrayList<>();
        walls.add(new Wall(100, 0, 100, 100, 20));  // vertical wall at x=100, +/-10 padding

        BufferedImage img = Wall.rasterize(walls, 200, 200);

        // Center of the wall is opaque.
        assertEquals(0xFF, (img.getRGB(100, 50) >> 24) & 0xFF,
                "wall center pixel should be fully opaque");
        // Well outside the wall is transparent.
        assertEquals(0x00, (img.getRGB(0, 50) >> 24) & 0xFF,
                "empty pixel should be fully transparent");
        assertEquals(0x00, (img.getRGB(199, 50) >> 24) & 0xFF,
                "empty pixel should be fully transparent");
    }

    @Test
    @DisplayName("MazeCollision built from walls collides on the wall and not outside it")
    void collisionFromWallsMatchesRectangle() {
        List<Wall> walls = new ArrayList<>();
        walls.add(new Wall(100, 0, 100, 200, 20)); // x=90..110 wall, y=0..200

        MazeCollision mc = MazeCollision.fromWalls(walls, 200, 200, 20);

        // A 20x20 player whose left edge is at x=95 overlaps the wall.
        assertTrue(mc.touchesWall(95, 50));
        // A 20x20 player strictly to the left of the wall does not.
        assertFalse(mc.touchesWall(50, 50));
        // A 20x20 player strictly to the right of the wall does not.
        assertFalse(mc.touchesWall(120, 50));
    }

    @Test
    @DisplayName("loadFromLevel returns walls parsed from assets/walls1.txt")
    void wallsFileLoads() {
        assertTrue(Wall.hasLevelFile(1, "assets"),
                "assets/walls1.txt should exist after this migration");
        List<Wall> walls = Wall.loadFromLevel(1, "assets");
        assertFalse(walls.isEmpty(), "walls1.txt should parse at least one wall");
        for (Wall w : walls) {
            assertTrue(w.width > 0, "wall width must be positive");
        }
    }

    // Guard against future accidental nulls in production loading.
    @Test
    @DisplayName("Missing walls file yields an empty list, not an error")
    void missingWallsFileIsEmpty() {
        assertFalse(Wall.hasLevelFile(999, "assets"));
        List<Wall> empty = Wall.loadFromLevel(999, "assets");
        assertNotNull(empty);
        assertEquals(0, empty.size());
    }
}
