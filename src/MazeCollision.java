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

    public MazeCollision(BufferedImage levelImage, int viewWidth, int viewHeight, int playerSize) {
        this.levelImage = levelImage;
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
        this.playerSize = playerSize;
    }

    /** Loads a level from {@code assets/level[number].png}. */
    public static MazeCollision fromLevel(int levelNumber, int viewWidth, int viewHeight, int playerSize)
            throws IOException {
        BufferedImage img = ImageIO.read(new File("assets/level" + levelNumber + ".png"));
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

        double scaleX = (double) levelImage.getWidth() / viewWidth;
        double scaleY = (double) levelImage.getHeight() / viewHeight;

        int[][] corners = {
                {(int) x, (int) y},
                {(int) (x + playerSize - 1), (int) y},
                {(int) x, (int) (y + playerSize - 1)},
                {(int) (x + playerSize - 1), (int) (y + playerSize - 1)},
        };

        for (int[] c : corners) {
            int px = clamp((int) (c[0] * scaleX), 0, levelImage.getWidth() - 1);
            int py = clamp((int) (c[1] * scaleY), 0, levelImage.getHeight() - 1);
            int alpha = (levelImage.getRGB(px, py) >> 24) & 0xFF;
            if (alpha > 0) {   // opaque pixel == part of the level sprite (a wall)
                return true;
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
