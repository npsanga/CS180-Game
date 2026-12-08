import java.awt.Graphics;
import java.awt.Image;
import java.awt.geom.Rectangle2D;

/**
 * A collectible "goal" item placed in the level. When the player touches it,
 * the game advances to the next level and the player is returned to the start.
 *
 * Like the other sprites it is a placeholder (assets/item.png), but its
 * collision and level-progression rules are pure and headless-testable.
 */
public class GoalItem {

    /**
     * Sentinel returned by {@link #nextLevel(int, int)} when the player has
     * finished the final level; the game should then show the end screen
     * instead of loading another level.
     */
    public static final int NO_MORE_LEVELS = -1;

    /** Size in pixels the item is drawn at. */
    public static final int SIZE = 40;

    /** Margin from the window edge used when anchoring the item to a corner. */
    public static final int CORNER_MARGIN = 20;

    private double x;
    private double y;

    public GoalItem(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Creates a goal item anchored to the bottom-right corner of a window of
     * the given size, inset by {@link #CORNER_MARGIN}.
     */
    public static GoalItem bottomRight(int windowWidth, int windowHeight) {
        double ix = windowWidth - SIZE - CORNER_MARGIN;
        double iy = windowHeight - SIZE - CORNER_MARGIN;
        return new GoalItem(ix, iy);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** Bounding box of this item in screen pixels. */
    public Rectangle2D getBounds() {
        return new Rectangle2D.Double(x, y, SIZE, SIZE);
    }

    /** True if the given player rectangle overlaps this item. */
    public boolean isTouchedBy(Rectangle2D playerBounds) {
        return getBounds().intersects(playerBounds);
    }

    /**
     * Pure pickup test: returns true when the player's bounding box overlaps
     * the goal item. Headless and rendering-independent.
     */
    public static boolean collects(Rectangle2D playerBounds, GoalItem item) {
        return item != null && item.isTouchedBy(playerBounds);
    }

    /**
     * The level reached after collecting the goal on {@code currentLevel}.
     * When {@code currentLevel} is already the highest level there is no next
     * level, so {@link #NO_MORE_LEVELS} is returned to signal that the game is
     * complete (the end screen should be shown).
     */
    public static int nextLevel(int currentLevel, int maxLevel) {
        return currentLevel >= maxLevel ? NO_MORE_LEVELS : currentLevel + 1;
    }

    /** True when collecting the goal on {@code currentLevel} finishes the game. */
    public static boolean isFinalLevel(int currentLevel, int maxLevel) {
        return currentLevel >= maxLevel;
    }

    public void draw(Graphics g, Image sprite) {
        if (sprite != null) {
            g.drawImage(sprite, (int) x, (int) y, SIZE, SIZE, null);
        } else {
            // Fallback so the item is always visible if its PNG failed to load.
            g.setColor(new java.awt.Color(255, 200, 40));
            g.fillRect((int) x, (int) y, SIZE, SIZE);
        }
    }
}
