import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;

public class GameScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;
    private static final int FRAME_DELAY = 16; // ~60 FPS

    private GamePanel gamePanel;

    public GameScreen() {
        setTitle("Game");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        gamePanel = new GamePanel();
        setContentPane(gamePanel);
    }

    public void showGame() {
        SwingUtilities.invokeLater(() -> {
            setVisible(true);
            gamePanel.start();
        });
    }

    /**
     * Inner panel that draws the maze, player, enemies and goal item, updates
     * their positions, and handles collisions. Touching a wall or enemy sends
     * the player back to the start; touching the goal item advances to the next
     * level (and returns the player to that level's start).
     */
    private class GamePanel extends JPanel implements ActionListener {

        private static final int MAX_LEVEL = 3;

        // How long the level sprite stays visible before becoming invisible.
        // The walls remain solid (collision still applies) after this elapses.
        private static final long LEVEL_VISIBLE_DURATION_MS = 5000;

        private final int playerSize = 40;
        private double playerX;
        private double playerY;
        private final int speed = 4;

        // Player's current movement direction, used to pick the animation frame.
        private int facingDx;
        private int facingDy;

        private int levelNumber;
        private MazeCollision collision;
        private Image levelSprite;          // scaled to the window for drawing
        private long startTimeMs;           // when the current level started

        private PlayerAnimation playerAnim;
        private Image enemySpriteA;   // toward end
        private Image enemySpriteB;   // toward start
        private Image itemSprite;
        private Image spinnerSprite;
        private Image checkpointSprite;
        private final List<Enemy> enemies = new ArrayList<>();
        private final List<Spinner> spinners = new ArrayList<>();
        private final List<Checkpoint> checkpoints = new ArrayList<>();
        private GoalItem goal;

        // Current spawn point: where the player is sent back to after hitting a
        // wall, enemy, or spinner. Starts at the maze start and moves to a
        // checkpoint once the player touches it.
        private double spawnX;
        private double spawnY;

        private final Set<Integer> pressedKeys = new HashSet<>();
        private final Timer timer;

        GamePanel() {
            this(1);
        }

        GamePanel(int levelNumber) {
            setBackground(Color.WHITE);
            setFocusable(true);

            // Load the shared, level-independent sprites once.
            loadSprites();

            // Load (or reload) everything specific to a level.
            loadLevel(levelNumber);

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    pressedKeys.add(e.getKeyCode());
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    pressedKeys.remove(e.getKeyCode());
                }
            });

            timer = new Timer(FRAME_DELAY, this);
        }

        /** Loads player/enemy/item placeholder sprites with drawn fallbacks. */
        private void loadSprites() {
            // Load the player's nine directional animation frames (idle, 4
            // cardinals, 4 diagonals) from placeholder PNGs.
            playerAnim = new PlayerAnimation("assets", playerSize);

            try {
                enemySpriteA = ImageIO.read(new File("assets/enemy_a.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load enemy_a.png - " + e.getMessage());
            }
            if (enemySpriteA == null) {
                enemySpriteA = solidSquare(Enemy.SIZE, new Color(155, 89, 182));
            }

            try {
                enemySpriteB = ImageIO.read(new File("assets/enemy_b.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load enemy_b.png - " + e.getMessage());
            }
            if (enemySpriteB == null) {
                enemySpriteB = solidSquare(Enemy.SIZE, new Color(120, 60, 160));
            }

            try {
                itemSprite = ImageIO.read(new File("assets/item.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load item.png - " + e.getMessage());
            }
            if (itemSprite == null) {
                itemSprite = solidSquare(GoalItem.SIZE, new Color(255, 200, 40));
            }

            // Spinner placeholder (a thin bar). If the PNG is missing, Spinner.draw
            // falls back to drawing a rotated rectangle, so no forced square here.
            try {
                spinnerSprite = ImageIO.read(new File("assets/spinner.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load spinner.png - " + e.getMessage());
            }

            // Checkpoint placeholder. Checkpoint.draw also has its own fallback, so
            // a missing PNG still shows a tile.
            try {
                checkpointSprite = ImageIO.read(new File("assets/checkpoint.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load checkpoint.png - " + e.getMessage());
            }
        }

        /** Loads a level's maze, enemies, and goal item, and resets the player. */
        private void loadLevel(int level) {
            this.levelNumber = Math.max(1, Math.min(MAX_LEVEL, level));

            // Each level starts at the maze's top-left corner, and the spawn
            // point resets to it (checkpoints are re-armed per level).
            spawnX = MazeCollision.START_X;
            spawnY = MazeCollision.START_Y;
            playerX = spawnX;
            playerY = spawnY;
            startTimeMs = System.currentTimeMillis();

            File levelFile = new File("assets/level" + this.levelNumber + ".png");
            try {
                collision = MazeCollision.fromLevel(
                        this.levelNumber, WINDOW_WIDTH, WINDOW_HEIGHT, playerSize);
                BufferedImage levelImage = ImageIO.read(levelFile);
                levelSprite = levelImage.getScaledInstance(
                        WINDOW_WIDTH, WINDOW_HEIGHT, Image.SCALE_SMOOTH);
            } catch (IOException e) {
                System.out.println("Warning: Could not load " + levelFile.getName()
                        + " - " + e.getMessage());
                collision = null;
                levelSprite = null;
            }

            enemies.clear();
            enemies.addAll(Enemy.loadFromLevel(this.levelNumber, "assets", 3.0));

            // Rotating hazards for this level (assets/spinners[number].txt).
            spinners.clear();
            spinners.addAll(Spinner.loadFromLevel(this.levelNumber, "assets"));

            // Checkpoints for this level (assets/checkpoints[number].txt).
            checkpoints.clear();
            checkpoints.addAll(Checkpoint.loadFromLevel(this.levelNumber, "assets"));

            // Goal item sits at the bottom-right corner of the screen.
            goal = GoalItem.bottomRight(WINDOW_WIDTH, WINDOW_HEIGHT);
        }

        /**
         * Collects the goal: advance to the next level (resetting the player) or,
         * after the final level, show the end screen.
         */
        private void advanceLevel() {
            int next = GoalItem.nextLevel(levelNumber, MAX_LEVEL);
            if (next == GoalItem.NO_MORE_LEVELS) {
                // Beat the final level: freeze the running clock and show the win.
                GameTimer.stop();
                timer.stop();
                dispose();
                new EndScreen().showEnd();
            } else {
                loadLevel(next);
            }
        }

        void start() {
            timer.start();
            requestFocusInWindow();
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            movePlayer();
            updateEnemies();
            updateSpinners();
            checkEnemyCollisions();
            checkSpinnerCollisions();
            activateCheckpoints();
            checkGoalPickup();
            repaint();
        }

        private void movePlayer() {
            int dx = 0;
            int dy = 0;

            if (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_W)) dy -= 1;
            if (pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S)) dy += 1;
            if (pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_A)) dx -= 1;
            if (pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D)) dx += 1;

            // Remember the direction so paintComponent can pick the frame.
            facingDx = dx;
            facingDy = dy;

            // Normalize the movement vector so diagonal movement isn't faster
            // than straight movement (multiply by 1/sqrt(2) when both axes move).
            double moveX = dx;
            double moveY = dy;
            if (dx != 0 && dy != 0) {
                final double diagonalFactor = 1.0 / Math.sqrt(2.0);
                moveX *= diagonalFactor;
                moveY *= diagonalFactor;
            }

            // Compute a candidate position without committing it yet, so the
            // player is stopped from moving into a wall instead of sliding through.
            double newX = playerX + moveX * speed;
            double newY = playerY + moveY * speed;

            // Keep the candidate inside the window bounds.
            if (newX < 0) newX = 0;
            if (newY < 0) newY = 0;
            if (newX > getWidth() - playerSize) newX = getWidth() - playerSize;
            if (newY > getHeight() - playerSize) newY = getHeight() - playerSize;

            // Touching the level (an opaque part of the background sprite) stops
            // the movement and sends the player back to the top-left corner.
            // Collision uses the level's alpha data, so it still applies once the
            // level is invisible.
            if (collision != null && collision.touchesWall(newX, newY)) {
                playerX = spawnX;
                playerY = spawnY;
            } else {
                playerX = newX;
                playerY = newY;
            }
        }

        /** Advances every enemy one tick along its patrol route. */
        private void updateEnemies() {
            for (Enemy enemy : enemies) {
                enemy.update();
            }
        }

        /** Rotates every spinner hazard one tick about its origin. */
        private void updateSpinners() {
            for (Spinner spinner : spinners) {
                spinner.update();
            }
        }

        /**
         * If the player's bounding box overlaps any enemy, the player is sent
         * back to the start position.
         */
        private void checkEnemyCollisions() {
            Rectangle2D playerBounds =
                    new Rectangle2D.Double(playerX, playerY, playerSize, playerSize);
            double[] resolved = Enemy.resolvePlayerCollision(
                    playerBounds, enemies, spawnX, spawnY);
            playerX = resolved[0];
            playerY = resolved[1];
        }

        /**
         * If the player's bounding box overlaps any spinning bar, the player is
         * sent back to the start position.
         */
        private void checkSpinnerCollisions() {
            Rectangle2D playerBounds =
                    new Rectangle2D.Double(playerX, playerY, playerSize, playerSize);
            double[] resolved = Spinner.resolvePlayerCollision(
                    playerBounds, spinners, spawnX, spawnY);
            playerX = resolved[0];
            playerY = resolved[1];
        }

        /**
         * If the player overlaps an untouched checkpoint, that checkpoint's
         * position becomes the new spawn point for subsequent resets.
         */
        private void activateCheckpoints() {
            Rectangle2D playerBounds =
                    new Rectangle2D.Double(playerX, playerY, playerSize, playerSize);
            double[] spawn = Checkpoint.applySpawn(playerBounds, checkpoints, spawnX, spawnY);
            spawnX = spawn[0];
            spawnY = spawn[1];
        }

        /** If the player touches the goal item, advance to the next level. */
        private void checkGoalPickup() {
            Rectangle2D playerBounds =
                    new Rectangle2D.Double(playerX, playerY, playerSize, playerSize);
            if (GoalItem.collects(playerBounds, goal)) {
                advanceLevel();
            }
        }

        /** True while the level sprite should still be drawn on screen. */
        private boolean isLevelVisible() {
            return System.currentTimeMillis() - startTimeMs < LEVEL_VISIBLE_DURATION_MS;
        }

        private static Image solidSquare(int size, Color color) {
            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setColor(color);
            g.fillRect(0, 0, size, size);
            g.dispose();
            return img;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (levelSprite != null && isLevelVisible()) {
                g.drawImage(levelSprite, 0, 0, getWidth(), getHeight(), this);
            }
            for (Checkpoint checkpoint : checkpoints) {
                checkpoint.draw(g, checkpointSprite);
            }
            if (goal != null) {
                goal.draw(g, itemSprite);
            }
            for (Spinner spinner : spinners) {
                spinner.draw(g, spinnerSprite);
            }
            for (Enemy enemy : enemies) {
                enemy.draw(g, enemySpriteA, enemySpriteB);
            }
            playerAnim.draw(g, facingDx, facingDy, (int) playerX, (int) playerY);

            // Running timer overlay (top-left), ticking every frame until the
            // player wins (it keeps counting across level transitions).
            drawTimer(g);
        }

        private void drawTimer(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setFont(new Font("Monospaced", Font.BOLD, 24));
            String text = "TIME  " + GameTimer.formattedElapsed();
            FontMetrics fm = g2.getFontMetrics();
            int tx = 12;
            int ty = 12 + fm.getAscent();
            // Subtle shadow for readability over any background.
            g2.setColor(new Color(0, 0, 0, 160));
            g2.fillRect(tx - 6, ty - fm.getAscent() - 4,
                    fm.stringWidth(text) + 12, fm.getHeight() + 4);
            g2.setColor(Color.WHITE);
            g2.drawString(text, tx, ty);
            g2.dispose();
        }
    }
}
