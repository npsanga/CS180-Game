import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Holds the player's directional animation frames and chooses the correct one
 * based on the movement vector. For now every frame is a single placeholder
 * PNG (the "animation" is one sprite per direction), but the structure supports
 * swapping in multi-frame sequences later.
 *
 * The direction mapping is pure/headless ({@link #frameFor(int, int)}) so it can
 * be tested without any window.
 */
public class PlayerAnimation {

    /** The nine animation states: idle, four cardinals, and four diagonals. */
    public enum Frame {
        IDLE, UP, DOWN, LEFT, RIGHT, UP_LEFT, UP_RIGHT, DOWN_LEFT, DOWN_RIGHT
    }

    private static final Map<Frame, String> FILES = new EnumMap<>(Frame.class);
    static {
        FILES.put(Frame.IDLE, "player_idle");
        FILES.put(Frame.UP, "player_up");
        FILES.put(Frame.DOWN, "player_down");
        FILES.put(Frame.LEFT, "player_left");
        FILES.put(Frame.RIGHT, "player_right");
        FILES.put(Frame.UP_LEFT, "player_upleft");
        FILES.put(Frame.UP_RIGHT, "player_upright");
        FILES.put(Frame.DOWN_LEFT, "player_downleft");
        FILES.put(Frame.DOWN_RIGHT, "player_downright");
    }

    // Distinct fallback colors per direction, so the placeholders are visibly
    // different even if a PNG fails to load.
    private static final Map<Frame, Color> FALLBACK = new EnumMap<>(Frame.class);
    static {
        FALLBACK.put(Frame.IDLE, new Color(120, 120, 130));
        FALLBACK.put(Frame.UP, new Color(86, 156, 214));
        FALLBACK.put(Frame.DOWN, new Color(230, 140, 60));
        FALLBACK.put(Frame.LEFT, new Color(90, 200, 120));
        FALLBACK.put(Frame.RIGHT, new Color(170, 110, 210));
        FALLBACK.put(Frame.UP_LEFT, new Color(86, 200, 200));
        FALLBACK.put(Frame.UP_RIGHT, new Color(220, 90, 150));
        FALLBACK.put(Frame.DOWN_LEFT, new Color(200, 200, 80));
        FALLBACK.put(Frame.DOWN_RIGHT, new Color(150, 90, 60));
    }

    private final Map<Frame, BufferedImage> sprites = new EnumMap<>(Frame.class);
    private final int size;

    public PlayerAnimation(String assetDir, int size) {
        this.size = size;
        for (Frame f : Frame.values()) {
            BufferedImage img = null;
            try {
                img = ImageIO.read(new File(assetDir, FILES.get(f) + ".png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load " + FILES.get(f)
                        + ".png - " + e.getMessage());
            }
            if (img == null) {
                img = solidSquare(size, FALLBACK.get(f));
            }
            sprites.put(f, img);
        }
    }

    /**
     * Maps a movement vector to the matching animation frame. Each component is
     * interpreted by its sign (negative/positive/zero); (0, 0) is IDLE. This is
     * the headless, testable core of the animation selection.
     */
    public static Frame frameFor(int dx, int dy) {
        if (dx == 0 && dy == 0) return Frame.IDLE;
        if (dx == 0) return dy < 0 ? Frame.UP : Frame.DOWN;
        if (dy == 0) return dx < 0 ? Frame.LEFT : Frame.RIGHT;
        // both axes moving -> diagonal
        if (dx < 0 && dy < 0) return Frame.UP_LEFT;
        if (dx > 0 && dy < 0) return Frame.UP_RIGHT;
        if (dx < 0 && dy > 0) return Frame.DOWN_LEFT;
        return Frame.DOWN_RIGHT;
    }

    /** Returns the sprite currently associated with a frame (never null). */
    public BufferedImage spriteFor(Frame frame) {
        return sprites.get(frame);
    }

    /** Convenience: pick the frame for a movement vector and draw it at (x, y). */
    public void draw(Graphics g, int dx, int dy, int x, int y) {
        BufferedImage img = sprites.get(frameFor(dx, dy));
        g.drawImage(img, x, y, size, size, null);
    }

    private static BufferedImage solidSquare(int size, Color color) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, size, size);
        g.dispose();
        return img;
    }
}
