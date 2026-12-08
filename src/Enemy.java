import java.awt.Graphics;
import java.awt.Image;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A patrolling enemy that moves back and forth (ping-pongs) between a start
 * point and an end point. Multiple enemies can exist per level; they are
 * defined declaratively in {@code assets/enemies[number].txt}.
 *
 * Each enemy has:
 *   startX, startY  - one end of its patrol route
 *   endX,   endY    - the other end of its patrol route
 *   speed           - pixels moved per update tick
 *
 * It travels toward {@code end}, then reverses toward {@code start}, and so on.
 */
public class Enemy {

    private final double startX;
    private final double startY;
    private final double endX;
    private final double endY;

    /** Size in pixels the sprite is drawn at. */
    public static final int SIZE = 40;

    private final double speed;
    private double x;
    private double y;
    private boolean movingToEnd = true;

    public Enemy(double startX, double startY, double endX, double endY, double speed) {
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.speed = speed;
        this.x = startX;
        this.y = startY;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /**
     * True when the enemy is currently traveling toward its end point, false
     * when traveling back toward its start point. Used to choose the animation
     * frame so the sprite reflects the direction of travel.
     */
    public boolean isMovingToEnd() {
        return movingToEnd;
    }

    /**
     * Advances the enemy one tick along its patrol route, bouncing between the
     * start and end points.
     */
    public void update() {
        double targetX = movingToEnd ? endX : startX;
        double targetY = movingToEnd ? endY : startY;

        double dx = targetX - x;
        double dy = targetY - y;
        double dist = Math.hypot(dx, dy);

        if (dist <= speed) {
            // Reached the current target; flip direction for the next tick.
            x = targetX;
            y = targetY;
            movingToEnd = !movingToEnd;
        } else {
            x += (dx / dist) * speed;
            y += (dy / dist) * speed;
        }
    }

    /** Bounding box of this enemy, in screen pixels, for collision checks. */
    public Rectangle2D getBounds() {
        return new Rectangle2D.Double(x, y, SIZE, SIZE);
    }

    /** True if this enemy overlaps the given rectangle (e.g. the player). */
    public boolean intersects(Rectangle2D other) {
        return getBounds().intersects(other);
    }

    /**
     * Player/enemy collision rule: if the player's bounding box overlaps any
     * enemy, return the start position (player is sent back); otherwise return
     * the player's position unchanged. Returns a two-element array {x, y}.
     *
     * Headless and rendering-independent (uses only java.awt.geom), so it can
     * be tested without a window and works whether or not sprites are visible.
     */
    public static double[] resolvePlayerCollision(
            Rectangle2D playerBounds, List<Enemy> enemies,
            double startX, double startY) {
        for (Enemy enemy : enemies) {
            if (enemy.intersects(playerBounds)) {
                return new double[]{startX, startY};
            }
        }
        return new double[]{playerBounds.getX(), playerBounds.getY()};
    }

    public void draw(Graphics g, Image sprite) {
        draw(g, sprite, sprite);
    }

    /**
     * Draws the enemy using a two-frame animation: {@code frameToEnd} while it
     * travels toward its end point, {@code frameToStart} while returning toward
     * its start point. Either may be null, in which case a fallback square is
     * drawn so the enemy is always visible.
     */
    public void draw(Graphics g, Image frameToEnd, Image frameToStart) {
        Image sprite = movingToEnd ? frameToEnd : frameToStart;
        if (sprite != null) {
            g.drawImage(sprite, (int) x, (int) y, SIZE, SIZE, null);
        } else {
            // Fallback so an enemy is always visible even if its PNG failed to
            // load (e.g. ImageIO.read returned null without throwing).
            g.setColor(new java.awt.Color(155, 89, 182));
            g.fillRect((int) x, (int) y, SIZE, SIZE);
        }
    }

    /**
     * Loads the enemy definitions for a level from
     * {@code assets/enemies[number].txt}. Each non-comment line is:
     * {@code startX startY endX endY [speed]}. A missing file yields an empty
     * list so levels can ship with zero enemies.
     */
    public static List<Enemy> loadFromLevel(int levelNumber, String assetDir, double defaultSpeed) {
        List<Enemy> enemies = new ArrayList<>();
        Path path = Path.of(assetDir, "enemies" + levelNumber + ".txt");
        if (!Files.exists(path)) {
            return enemies;
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts.length < 4) {
                    System.out.println("Warning: skipping malformed enemy line: " + rawLine);
                    continue;
                }
                double sx = Double.parseDouble(parts[0]);
                double sy = Double.parseDouble(parts[1]);
                double ex = Double.parseDouble(parts[2]);
                double ey = Double.parseDouble(parts[3]);
                double sp = parts.length >= 5 ? Double.parseDouble(parts[4]) : defaultSpeed;
                enemies.add(new Enemy(sx, sy, ex, ey, sp));
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Warning: Could not load enemies for level "
                    + levelNumber + " - " + e.getMessage());
        }
        return enemies;
    }
}
