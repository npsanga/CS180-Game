import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.awt.geom.Rectangle2D;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 tests for the player/enemy collision rule: if the player touches an
 * enemy, the player is sent back to the start position.
 *
 * These run headless (java.awt.geom.Rectangle2D only) and require no window.
 */
class PlayerEnemyCollisionTest {

    private static final double START_X = 4.0;
    private static final double START_Y = 4.0;

    @Test
    @DisplayName("A player touching an enemy is sent back to the start")
    void playerTouchingEnemyResetsToStart() {
        // Enemy stationary at (0,0); a player box overlapping it should collide.
        Enemy enemy = new Enemy(0, 0, 0, 0, 0);
        Rectangle2D player = new Rectangle2D.Double(20, 20, Enemy.SIZE, Enemy.SIZE);

        double[] resolved = Enemy.resolvePlayerCollision(
                player, List.of(enemy), START_X, START_Y);

        assertArrayEquals(new double[]{START_X, START_Y}, resolved,
                "overlap with an enemy must move the player back to the start");
    }

    @Test
    @DisplayName("A player away from all enemies keeps its position")
    void playerAwayFromEnemiesIsUnchanged() {
        Enemy enemy = new Enemy(0, 0, 0, 0, 0); // at (0,0)
        Rectangle2D player = new Rectangle2D.Double(500, 500, Enemy.SIZE, Enemy.SIZE);

        double[] resolved = Enemy.resolvePlayerCollision(
                player, List.of(enemy), START_X, START_Y);

        assertArrayEquals(new double[]{500.0, 500.0}, resolved,
                "no overlap means the player's position is unchanged");
    }

    @Test
    @DisplayName("Collision triggers when the player touches ANY of several enemies")
    void playerTouchingAnyOfMultipleEnemiesResetsToStart() {
        Enemy far1 = new Enemy(0, 0, 0, 0, 0);     // around (0,0)
        Enemy near = new Enemy(300, 300, 300, 300, 0); // around (300,300)
        Enemy far2 = new Enemy(700, 700, 700, 700, 0); // around (700,700)

        Rectangle2D player = new Rectangle2D.Double(310, 310, Enemy.SIZE, Enemy.SIZE);

        double[] resolved = Enemy.resolvePlayerCollision(
                player, List.of(far1, near, far2), START_X, START_Y);

        assertArrayEquals(new double[]{START_X, START_Y}, resolved,
                "touching the middle enemy of several must still reset the player");
    }
}
