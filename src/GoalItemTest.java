import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Rectangle2D;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 tests for the goal item: when the player touches it, the game should
 * advance to the next level and send the player back to the start. On the final
 * level, collecting the goal ends the game (end screen) rather than wrapping.
 *
 * These run headless (java.awt.geom.Rectangle2D only) and require no window.
 */
class GoalItemTest {

    private static final int MAX_LEVEL = 3;

    @Test
    @DisplayName("The goal item is placed in the bottom-right corner")
    void goalAnchoredToBottomRight() {
        int windowW = 800, windowH = 600;
        GoalItem goal = GoalItem.bottomRight(windowW, windowH);

        double expectedX = windowW - GoalItem.SIZE - GoalItem.CORNER_MARGIN;
        double expectedY = windowH - GoalItem.SIZE - GoalItem.CORNER_MARGIN;
        assertEquals(expectedX, goal.getX(), 1e-9);
        assertEquals(expectedY, goal.getY(), 1e-9);
    }

    @Test
    @DisplayName("A player touching the goal item is detected as a pickup")
    void playerTouchingGoalIsCollected() {
        GoalItem goal = GoalItem.bottomRight(800, 600);
        // Player box centered on the item -> guaranteed overlap.
        Rectangle2D player = new Rectangle2D.Double(goal.getX(), goal.getY(), 40, 40);

        assertTrue(GoalItem.collects(player, goal),
                "player overlapping the goal should trigger a pickup");
    }

    @Test
    @DisplayName("A player away from the goal item does not collect it")
    void playerAwayFromGoalIsNotCollected() {
        GoalItem goal = GoalItem.bottomRight(800, 600);
        Rectangle2D player = new Rectangle2D.Double(50, 50, 40, 40); // top-left start

        assertFalse(GoalItem.collects(player, goal),
                "a distant player should not collect the goal");
    }

    @Test
    @DisplayName("Collecting the goal advances to the next level")
    void collectingGoalAdvancesLevel() {
        assertEquals(2, GoalItem.nextLevel(1, MAX_LEVEL), "level 1 -> level 2");
        assertEquals(3, GoalItem.nextLevel(2, MAX_LEVEL), "level 2 -> level 3");
    }

    @Test
    @DisplayName("Collecting the goal on the final level ends the game (no wrap)")
    void finalLevelEndsGameInsteadOfWrapping() {
        // Final level has no next level: it signals completion, not a loop back.
        assertEquals(GoalItem.NO_MORE_LEVELS, GoalItem.nextLevel(MAX_LEVEL, MAX_LEVEL),
                "the last level should signal end-of-game, not wrap to level 1");
        assertTrue(GoalItem.isFinalLevel(MAX_LEVEL, MAX_LEVEL),
                "the highest level must be reported as the final level");
        assertFalse(GoalItem.isFinalLevel(1, MAX_LEVEL),
                "level 1 is not the final level");
    }
}
