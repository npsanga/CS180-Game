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
     * Inner panel that draws the player sprite and updates its position
     * based on which arrow keys are currently held down.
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

        private final int levelNumber;
        private MazeCollision collision;
        private Image levelSprite;          // scaled to the window for drawing
        private long startTimeMs;           // when the game screen started

        private Image playerSprite;
        private Image enemySprite;
        private final List<Enemy> enemies = new ArrayList<>();
        private final Set<Integer> pressedKeys = new HashSet<>();
        private final Timer timer;

        GamePanel() {
            this(1);
        }

        GamePanel(int levelNumber) {
            this.levelNumber = Math.max(1, Math.min(MAX_LEVEL, levelNumber));

            setBackground(Color.WHITE);
            setFocusable(true);

            // Maze start position is the top-left corner of the screen.
            playerX = MazeCollision.START_X;
            playerY = MazeCollision.START_Y;
            startTimeMs = System.currentTimeMillis();

            // Load the level background from assets/level[number].png.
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

            // Load placeholder sprite; fall back to a drawn square if missing.
            try {
                BufferedImage img = ImageIO.read(new File("assets/player.png"));
                playerSprite = img;
            } catch (IOException e) {
                System.out.println("Warning: Could not load player.png - " + e.getMessage());
                BufferedImage fallback = new BufferedImage(playerSize, playerSize, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = fallback.createGraphics();
                g.setColor(new Color(220, 80, 80));
                g.fillRect(0, 0, playerSize, playerSize);
                g.dispose();
                playerSprite = fallback;
            }

            // Load placeholder enemy sprite; fall back to a purple square if missing.
            try {
                enemySprite = ImageIO.read(new File("assets/enemy.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load enemy.png - " + e.getMessage());
                BufferedImage fallback = new BufferedImage(Enemy.SIZE, Enemy.SIZE, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = fallback.createGraphics();
                g.setColor(new Color(155, 89, 182));
                g.fillRect(0, 0, Enemy.SIZE, Enemy.SIZE);
                g.dispose();
                enemySprite = fallback;
            }

            // Load all enemies placed for this level (assets/enemies[number].txt).
            enemies.addAll(Enemy.loadFromLevel(this.levelNumber, "assets", 3.0));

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

        void start() {
            timer.start();
            requestFocusInWindow();
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            movePlayer();
            updateEnemies();
            checkEnemyCollisions();
            repaint();
        }

        private void movePlayer() {
            int dx = 0;
            int dy = 0;

            if (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_W)) dy -= 1;
            if (pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S)) dy += 1;
            if (pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_A)) dx -= 1;
            if (pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D)) dx += 1;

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
                playerX = collision.getStartX();
                playerY = collision.getStartY();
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

        /**
         * If the player's bounding box overlaps any enemy, the player is sent
         * back to the start position.
         */
        private void checkEnemyCollisions() {
            Rectangle2D playerBounds =
                    new Rectangle2D.Double(playerX, playerY, playerSize, playerSize);
            double[] resolved = Enemy.resolvePlayerCollision(
                    playerBounds, enemies, MazeCollision.START_X, MazeCollision.START_Y);
            playerX = resolved[0];
            playerY = resolved[1];
        }

        /** True while the level sprite should still be drawn on screen. */
        private boolean isLevelVisible() {
            return System.currentTimeMillis() - startTimeMs < LEVEL_VISIBLE_DURATION_MS;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (levelSprite != null && isLevelVisible()) {
                g.drawImage(levelSprite, 0, 0, getWidth(), getHeight(), this);
            }
            for (Enemy enemy : enemies) {
                enemy.draw(g, enemySprite);
            }
            g.drawImage(playerSprite, (int) playerX, (int) playerY,
                    playerSize, playerSize, this);
        }
    }
}
