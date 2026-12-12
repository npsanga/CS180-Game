import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A rectangular wall segment authored in {@code assets/walls[number].txt}.
 *
 * Format (one wall per non-comment line):
 * {@code startX startY endX endY width}
 *
 * Conceptually the wall is a thick line from {@code (startX, startY)} to
 * {@code (endX, endY)} with pixel-thickness {@code width}. For axis-aligned
 * segments this is exactly a rectangle; diagonal walls are also supported
 * because they rasterize cleanly through {@link BasicStroke}.
 *
 * Walls serve two purposes:
 *   1. Rendering on screen (during the visible window) via {@link #drawAll}.
 *   2. Collision, by rasterizing to an ARGB image via {@link #rasterize} and
 *      feeding that image into the existing alpha-based {@link MazeCollision}.
 *      This keeps all previously written collision tests valid and preserves
 *      the "walls stay solid after the level is invisible" behavior.
 */
public class Wall {

    /** Screen color used to paint walls while the level is visible. */
    public static final Color DRAW_COLOR = new Color(45, 45, 70);

    public final double startX;
    public final double startY;
    public final double endX;
    public final double endY;
    public final double width;

    public Wall(double startX, double startY, double endX, double endY, double width) {
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.width = width;
    }

    /** True when {@code assets/walls[levelNumber].txt} exists. */
    public static boolean hasLevelFile(int levelNumber, String assetDir) {
        return Files.exists(Path.of(assetDir, "walls" + levelNumber + ".txt"));
    }

    /**
     * Loads walls from {@code assets/walls[number].txt}. Missing file → empty
     * list. Malformed lines are skipped with a warning, mirroring the style of
     * {@link Enemy#loadFromLevel}.
     */
    public static List<Wall> loadFromLevel(int levelNumber, String assetDir) {
        List<Wall> walls = new ArrayList<>();
        Path path = Path.of(assetDir, "walls" + levelNumber + ".txt");
        if (!Files.exists(path)) {
            return walls;
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts.length < 5) {
                    System.out.println("Warning: skipping malformed wall line: " + rawLine);
                    continue;
                }
                double sx = Double.parseDouble(parts[0]);
                double sy = Double.parseDouble(parts[1]);
                double ex = Double.parseDouble(parts[2]);
                double ey = Double.parseDouble(parts[3]);
                double w  = Double.parseDouble(parts[4]);
                walls.add(new Wall(sx, sy, ex, ey, w));
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Warning: could not load walls for level "
                    + levelNumber + " - " + e.getMessage());
        }
        return walls;
    }

    /**
     * Paints every wall as a thick line in {@code color} (typically
     * {@link #DRAW_COLOR}). Antialiased so on-screen edges look clean.
     */
    public static void drawAll(Graphics g, List<Wall> walls, Color color) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        for (Wall w : walls) {
            g2.setStroke(new BasicStroke((float) w.width,
                    BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g2.draw(new Line2D.Double(w.startX, w.startY, w.endX, w.endY));
        }
        g2.dispose();
    }

    /**
     * Rasterizes the wall list into a fully transparent ARGB image where
     * opaque pixels mark wall area. Antialiasing is disabled so the resulting
     * alpha is binary - which is exactly what {@link MazeCollision} samples
     * with its {@code alpha > 0} rule.
     */
    public static BufferedImage rasterize(List<Wall> walls, int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(new Color(0, 0, 0, 255));
        for (Wall w : walls) {
            g.setStroke(new BasicStroke((float) w.width,
                    BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g.draw(new Line2D.Double(w.startX, w.startY, w.endX, w.endY));
        }
        g.dispose();
        return img;
    }
}
