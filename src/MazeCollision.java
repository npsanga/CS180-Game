import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Headless-testable collision model for the maze.
 *
 * The level is stored as a background sprite where opaque pixels are walls and
 * transparent pixels are walkable corridors. Collision is determined purely by
 * the sprite's ALPHA channel (NOT by color/brightness and NOT by what is
 * currently rendered on screen). This means collision keeps working even after
 * the level is made invisible, because the underlying {@link BufferedImage}
 * data is never changed by visibility toggling.
 */
public class MazeCollision {

    /** Maze start position: the top-left corner of the screen. */
    public static final double START_X = 4.0;
    public static final double START_Y = 4.0;

    private final BufferedImage levelImage;
    private final int viewWidth;
    private final int viewHeight;
    private final int playerSize;

    // Precomputed once so the per-frame touchesWall() never re-reads the image
    // dimensions or recomputes the screen-to-pixel scale factors.
    private final int imgWidth;
    private final int imgHeight;
    private final double scaleX;
    private final double scaleY;

    // Reusable scratch buffer holding the player's bounding-box pixels for one
    // collision check. Allocated lazily and grown if ever needed, so the hot
    // path performs zero per-frame allocations.
    private int[] boxPixels;

    public MazeCollision(BufferedImage levelImage, int viewWidth, int viewHeight, int playerSize) {
        this.levelImage = levelImage;
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
        this.playerSize = playerSize;
        if (levelImage != null) {
            this.imgWidth = levelImage.getWidth();
            this.imgHeight = levelImage.getHeight();
            this.scaleX = (double) imgWidth / viewWidth;
            this.scaleY = (double) imgHeight / viewHeight;
        } else {
            this.imgWidth = 0;
            this.imgHeight = 0;
            this.scaleX = 1.0;
            this.scaleY = 1.0;
        }
    }

    /** Loads a level from {@code assets/level[number].png}. */
    public static MazeCollision fromLevel(int levelNumber, int viewWidth, int viewHeight, int playerSize)
            throws IOException {
        BufferedImage img = ImageIO.read(new File("assets/level" + levelNumber + ".png"));
        return new MazeCollision(img, viewWidth, viewHeight, playerSize);
    }

    /**
     * Builds collision data from a list of {@link Wall} rectangles instead of
     * a level PNG. The walls are rasterized at exactly the view dimensions so
     * screen coordinates map 1:1 to image pixels. This keeps the alpha-based
     * collision logic intact - {@link #touchesWall} still works after the
     * level stops being drawn on screen.
     */
    public static MazeCollision fromWalls(java.util.List<Wall> walls,
                                          int viewWidth, int viewHeight, int playerSize) {
        BufferedImage img = Wall.rasterize(walls, viewWidth, viewHeight);
        return new MazeCollision(img, viewWidth, viewHeight, playerSize);
    }

    public double getStartX() {
        return START_X;
    }

    public double getStartY() {
        return START_Y;
    }

    /**
     * True if the player's bounding box at (x, y) overlaps any opaque (wall)
     * pixel of the level sprite.
     */
    public boolean touchesWall(double x, double y) {
        if (levelImage == null) return false;

        // Sample EVERY pixel of the player's bounding box, not just its four
        // corners. Corner-only sampling lets a thin wall slip through the middle
        // of the box - e.g. walking straight up into a narrow vertical wall never
        // touches a corner and so never registers as a collision. We map the box
        // to image pixels and read them in a single bulk getRGB into a reused
        // buffer, which keeps the hot path allocation-free.
        int imgLeft = clamp((int) Math.floor(x * scaleX), 0, imgWidth - 1);
        int imgTop = clamp((int) Math.floor(y * scaleY), 0, imgHeight - 1);
        int imgRight = clamp((int) Math.floor((x + playerSize - 1) * scaleX), 0, imgWidth - 1);
        int imgBottom = clamp((int) Math.floor((y + playerSize - 1) * scaleY), 0, imgHeight - 1);

        int w = imgRight - imgLeft + 1;
        int h = imgBottom - imgTop + 1;
        if (w <= 0 || h <= 0) return false;

        int needed = w * h;
        if (boxPixels == null || boxPixels.length < needed) {
            boxPixels = new int[needed];
        }
        levelImage.getRGB(imgLeft, imgTop, w, h, boxPixels, 0, w);

        for (int i = 0; i < needed; i++) {
            if (((boxPixels[i] >> 24) & 0xFF) > 0) {
                return true;   // opaque pixel == part of the level sprite (a wall)
            }
        }
        return false;
    }

    /**
     * Applies the collision rule: if the given position overlaps the level,
     * return the start position; otherwise return the position unchanged.
     * Returns a two-element array {x, y}.
     */
    public double[] resolvePosition(double x, double y) {
        if (touchesWall(x, y)) {
            return new double[]{START_X, START_Y};
        }
        return new double[]{x, y};
    }

    /**
     * Loads a level's player start position from {@code assets/starts[number].txt}.
     * The file holds a single {@code x y} line (screen-pixel top-left of the
     * player). A missing or malformed file falls back to the default top-left
     * {@code {START_X, START_Y}}, so levels can omit it to use the standard start.
     *
     * Headless and rendering-independent, so it is testable without a window.
     */
    public static double[] loadStart(int levelNumber, String assetDir) {
        java.nio.file.Path path =
                java.nio.file.Path.of(assetDir, "starts" + levelNumber + ".txt");
        if (!java.nio.file.Files.exists(path)) {
            return new double[]{START_X, START_Y};
        }
        try {
            for (String rawLine : java.nio.file.Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts.length < 2) {
                    continue;
                }
                return new double[]{
                        Double.parseDouble(parts[0]),
                        Double.parseDouble(parts[1]),
                };
            }
        } catch (java.io.IOException | NumberFormatException e) {
            System.out.println("Warning: Could not load start for level "
                    + levelNumber + " - " + e.getMessage());
        }
        return new double[]{START_X, START_Y};
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
