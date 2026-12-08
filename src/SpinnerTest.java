import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Rectangle2D;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 tests for the rotating spinner hazard's collision: when the player
 * touches the thin rectangle, the player is sent back to the start. Tests run
 * headless (java.awt.geom only) with no window.
 */
class SpinnerTest {

    private static final double START_X = 4.0;
    private static final double START_Y = 4.0;

    /** A horizontal bar at origin (300,300): spans x 250..350, y 295..305. */
    private static Spinner horizontalBar() {
        return new Spinner(300, 300, 100, 10, 0, 0);
    }

    @Test
    @DisplayName("A player overlapping the horizontal bar is a collision")
    void playerOnHorizontalBarCollides() {
        Spinner s = horizontalBar();
        Rectangle2D player = new Rectangle2D.Double(290, 290, 40, 40);
        assertTrue(s.intersects(player), "player sitting on the bar should collide");
    }

    @Test
    @DisplayName("A player away from the bar does not collide")
    void playerAwayFromBarDoesNotCollide() {
        Spinner s = horizontalBar();
        Rectangle2D far = new Rectangle2D.Double(50, 50, 40, 40);
        assertFalse(s.intersects(far), "distant player should not collide");
    }

    @Test
    @DisplayName("Rotation moves the bar so it hits a point it missed when horizontal")
    void rotationChangesCollisionGeometry() {
        // The bar pivots at its left edge (origin 300,300) and reaches rightward,
        // so a point to the LEFT of the pivot is missed when horizontal (angle 0).
        Rectangle2D player = new Rectangle2D.Double(240, 295, 10, 10);
        Spinner horizontal = new Spinner(300, 300, 100, 10, 0, 0);
        assertFalse(horizontal.intersects(player),
                "a right-pointing bar should miss a point to the left of its pivot");

        // Swung 180 degrees, the bar now reaches leftward and hits that same point.
        Spinner flipped = new Spinner(300, 300, 100, 10, 0, 180);
        assertTrue(flipped.intersects(player),
                "rotating the bar 180 degrees should make it reach the point");
    }

    @Test
    @DisplayName("Player/spinner collision returns the player to the start")
    void resolvePlayerCollisionResetsToStart() {
        Spinner s = horizontalBar();
        Rectangle2D player = new Rectangle2D.Double(290, 290, 40, 40);
        double[] resolved = Spinner.resolvePlayerCollision(
                player, List.of(s), START_X, START_Y);
        assertArrayEquals(new double[]{START_X, START_Y}, resolved,
                "touching a spinner must send the player back to the start");
    }

    @Test
    @DisplayName("Player position is unchanged when it clears every spinner")
    void resolvePlayerCollisionKeepsSafePosition() {
        Spinner s = horizontalBar();
        Rectangle2D safe = new Rectangle2D.Double(50, 50, 40, 40);
        double[] resolved = Spinner.resolvePlayerCollision(
                safe, List.of(s), START_X, START_Y);
        assertArrayEquals(new double[]{50.0, 50.0}, resolved,
                "no spinner overlap means the position is unchanged");
    }
}
