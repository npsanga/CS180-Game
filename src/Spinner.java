import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A rotating hazard: a thin rectangle that sweeps around an editable origin
 * located at ONE END (edge) of the bar, like a clock hand or radar arm. The bar
 * extends {@code length} pixels outward from the pivot. Like the other entities
 * it has a placeholder sprite (assets/spinner.png) and is placed per level from
 * {@code assets/spinners[number].txt}.
 *
 * Geometry:
 *   originX, originY - the fixed pivot point (the inner edge of the bar)
 *   length           - how far the bar reaches outward from the pivot (pixels)
 *   thickness        - the short dimension of the bar (pixels)
 *   speedDegrees     - rotation per update tick (degrees); sign sets direction
 *   angle            - current orientation (degrees), starts at startAngle
 *
 * Collision is computed with an exact rotated {@link Area}, so it works whether
 * or not the sprite is rendered.
 */
public class Spinner {

    private final double originX;
    private final double originY;
    private final double length;
    private final double thickness;
    private final double speedDegrees;

    private double angle;

    public Spinner(double originX, double originY, double length, double thickness,
                   double speedDegrees, double startAngleDegrees) {
        this.originX = originX;
        this.originY = originY;
        this.length = length;
        this.thickness = thickness;
        this.speedDegrees = speedDegrees;
        this.angle = startAngleDegrees;
    }

    public double getOriginX() {
        return originX;
    }

    public double getOriginY() {
        return originY;
    }

    public double getAngle() {
        return angle;
    }

    /** Advances the spin one tick. */
    public void update() {
        angle += speedDegrees;
        // Keep the angle in [0, 360) to avoid unbounded floating-point growth.
        angle %= 360.0;
    }

    /**
     * The unrotated rectangle of the bar at angle 0: it starts at the origin
     * (its inner edge) and extends {@code length} to the right, vertically
     * centered on the origin so the pivot is the midpoint of the inner edge.
     */
    Rectangle2D unrotatedBounds() {
        return new Rectangle2D.Double(
                originX,
                originY - thickness / 2.0,
                length,
                thickness);
    }

    /** The bar's shape at its current rotation, as an exact Area. */
    Area rotatedArea() {
        AffineTransform t = AffineTransform.getRotateInstance(
                Math.toRadians(angle), originX, originY);
        return new Area(t.createTransformedShape(unrotatedBounds()));
    }

    /** True if this spinning bar overlaps the given rectangle (e.g. the player). */
    public boolean intersects(Rectangle2D other) {
        return rotatedArea().intersects(other);
    }

    /**
     * Player/hazard collision rule shared by all rotating hazards: if the
     * player's bounding box overlaps any spinner, return the start position
     * (player is sent back); otherwise return the player's position unchanged.
     * Returns a two-element array {x, y}.
     *
     * Headless and rendering-independent (java.awt.geom only).
     */
    public static double[] resolvePlayerCollision(
            Rectangle2D playerBounds, List<Spinner> spinners,
            double startX, double startY) {
        for (Spinner s : spinners) {
            if (s.intersects(playerBounds)) {
                return new double[]{startX, startY};
            }
        }
        return new double[]{playerBounds.getX(), playerBounds.getY()};
    }

    public void draw(Graphics g, Image sprite) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.rotate(Math.toRadians(angle), originX, originY);
        double rx = originX;
        double ry = originY - thickness / 2.0;
        if (sprite != null) {
            g2.drawImage(sprite, (int) rx, (int) ry,
                    (int) Math.round(length), (int) Math.round(thickness), null);
        } else {
            g2.setColor(new Color(233, 69, 96));
            g2.fill(new Rectangle2D.Double(rx, ry, length, thickness));
        }
        g2.dispose();
    }

    /**
     * Loads spinner definitions for a level from
     * {@code assets/spinners[number].txt}. Each non-comment line is:
     * {@code originX originY length thickness [speedDegrees] [startAngle]}.
     * A missing file yields an empty list so levels can ship with no spinners.
     */
    public static List<Spinner> loadFromLevel(int levelNumber, String assetDir) {
        List<Spinner> spinners = new ArrayList<>();
        Path path = Path.of(assetDir, "spinners" + levelNumber + ".txt");
        if (!Files.exists(path)) {
            return spinners;
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts.length < 4) {
                    System.out.println("Warning: skipping malformed spinner line: " + rawLine);
                    continue;
                }
                double ox = Double.parseDouble(parts[0]);
                double oy = Double.parseDouble(parts[1]);
                double len = Double.parseDouble(parts[2]);
                double th = Double.parseDouble(parts[3]);
                double spd = parts.length >= 5 ? Double.parseDouble(parts[4]) : 3.0;
                double start = parts.length >= 6 ? Double.parseDouble(parts[5]) : 0.0;
                spinners.add(new Spinner(ox, oy, len, th, spd, start));
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Warning: Could not load spinners for level "
                    + levelNumber + " - " + e.getMessage());
        }
        return spinners;
    }
}
