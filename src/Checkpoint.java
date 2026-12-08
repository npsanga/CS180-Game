import java.awt.Color;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A checkpoint tile placed in the level. When the player touches it, the
 * player's spawn point (where it is sent back to after hitting a wall, enemy,
 * or spinner) moves to this checkpoint.
 *
 * Like the other sprites it is a placeholder (assets/checkpoint.png), but its
 * activation and spawn-point rules are pure and headless-testable. Each
 * checkpoint only needs to be touched once; after that it stays "activated"
 * and keeps the spawn point pinned to its location for the rest of the level.
 */
public class Checkpoint {

    /** Size in pixels the checkpoint is drawn at. */
    public static final int SIZE = 40;

    private final double x;
    private final double y;
    private boolean activated;

    public Checkpoint(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** True once the player has touched this checkpoint. */
    public boolean isActivated() {
        return activated;
    }

    /** Bounding box of this checkpoint in screen pixels. */
    public Rectangle2D getBounds() {
        return new Rectangle2D.Double(x, y, SIZE, SIZE);
    }

    /** True if the given player rectangle overlaps this checkpoint. */
    public boolean isTouchedBy(Rectangle2D playerBounds) {
        return getBounds().intersects(playerBounds);
    }

    /**
     * Marks this checkpoint as activated and returns its position as the new
     * spawn point {@code {x, y}}.
     */
    public double[] activate() {
        activated = true;
        return new double[]{x, y};
    }

    /**
     * Given the current spawn point and a list of checkpoints, returns the
     * spawn point after applying any newly-touched checkpoints. If the player
     * overlaps a checkpoint that has not been activated yet, that checkpoint is
     * activated and becomes the new spawn point. Returns a two-element array
     * {@code {spawnX, spawnY}}.
     *
     * Headless and rendering-independent (uses only java.awt.geom), so it can
     * be tested without a window.
     */
    public static double[] applySpawn(Rectangle2D playerBounds,
            List<Checkpoint> checkpoints, double currentSpawnX, double currentSpawnY) {
        for (Checkpoint checkpoint : checkpoints) {
            if (!checkpoint.isActivated() && checkpoint.isTouchedBy(playerBounds)) {
                double[] spawn = checkpoint.activate();
                currentSpawnX = spawn[0];
                currentSpawnY = spawn[1];
            }
        }
        return new double[]{currentSpawnX, currentSpawnY};
    }

    /**
     * Draws the checkpoint. Activated checkpoints are tinted green, untouched
     * ones gray, so the player can see which ones are still "live". If the PNG
     * failed to load, a colored fallback square is drawn instead.
     */
    public void draw(Graphics g, Image sprite) {
        if (sprite != null) {
            g.drawImage(sprite, (int) x, (int) y, SIZE, SIZE, null);
            // Overlay a small marker so state is visible even with shared art.
            g.setColor(activated ? new Color(60, 200, 90) : new Color(170, 170, 170));
            g.fillRect((int) x + 4, (int) y + 4, SIZE - 8, SIZE - 8);
        } else {
            g.setColor(activated ? new Color(60, 200, 90) : new Color(170, 170, 170));
            g.fillRect((int) x, (int) y, SIZE, SIZE);
        }
    }

    /**
     * Loads the checkpoint definitions for a level from
     * {@code assets/checkpoints[number].txt}. Each non-comment line is:
     * {@code x y}. A missing file yields an empty list so levels can ship with
     * zero checkpoints.
     */
    public static List<Checkpoint> loadFromLevel(int levelNumber, String assetDir) {
        List<Checkpoint> checkpoints = new ArrayList<>();
        Path path = Path.of(assetDir, "checkpoints" + levelNumber + ".txt");
        if (!Files.exists(path)) {
            return checkpoints;
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts.length < 2) {
                    System.out.println("Warning: skipping malformed checkpoint line: " + rawLine);
                    continue;
                }
                double cx = Double.parseDouble(parts[0]);
                double cy = Double.parseDouble(parts[1]);
                checkpoints.add(new Checkpoint(cx, cy));
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Warning: Could not load checkpoints for level "
                    + levelNumber + " - " + e.getMessage());
        }
        return checkpoints;
    }
}
