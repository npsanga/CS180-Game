import java.awt.Color;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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

    /** Soft green used for the goal when no sprite is available. */
    public static final Color SOFT_GREEN = new Color(144, 216, 150);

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
            g.setColor(SOFT_GREEN);
            g.fillRect((int) x, (int) y, SIZE, SIZE);
        }
    }

    /**
     * Loads the goal position for a level from {@code assets/goals[number].txt}.
     * Each non-comment line is {@code x y} (the goal's top-left corner). The
     * first such line is used; a missing or empty file falls back to the
     * bottom-right corner of a {@code 800x600} window so existing levels keep
     * working without a goals file.
     */
    public static GoalItem loadFromLevel(int levelNumber, String assetDir,
                                         int windowWidth, int windowHeight) {
        Path path = Path.of(assetDir, "goals" + levelNumber + ".txt");
        if (!Files.exists(path)) {
            return bottomRight(windowWidth, windowHeight);
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts.length < 2) {
                    System.out.println("Warning: skipping malformed goal line: " + rawLine);
                    continue;
                }
                double gx = Double.parseDouble(parts[0]);
                double gy = Double.parseDouble(parts[1]);
                return new GoalItem(gx, gy);
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Warning: Could not load goal for level "
                    + levelNumber + " - " + e.getMessage());
        }
        // File present but had no usable line: fall back to the corner.
        return bottomRight(windowWidth, windowHeight);
    }
}
