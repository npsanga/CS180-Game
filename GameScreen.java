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

    private static final int WINDOW_WIDTH = 1600;
    private static final int WINDOW_HEIGHT = 1200;
    private static final int FRAME_DELAY = 16; // ~60 FPS

    // How many lives the player starts with; the run ends when they run out.
    public static final int MAX_LIVES = 20;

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
        private static final long LEVEL_VISIBLE_DURATION_MS = 3000L; // 100s for testing; change to 5000L for normal play

        // How long the maze briefly peeks back into view after the player touches
        // a checkpoint, so they can re-orient from the new spawn. Independent of
        // the base window: the level is shown while EITHER window is still open.
        private static final long CHECKPOINT_REVEAL_MS = 2500L;

        // How long the maze re-shows after the player dies (wall/enemy/spinner).
        // Deliberately shorter than the level's base reveal so repeated deaths
        // don't flood the screen with walls; just enough to re-orient from spawn.
        private static final long DEATH_REVEAL_MS = 1500L;

        // Penalty added to the running game clock each time the player dies, and
        // how long the "+0.5" flash indicator stays visible next to the timer.
        private static final long DEATH_TIME_PENALTY_MS = 500;
        private static final long PENALTY_FLASH_MS = 900;

        private final int playerSize = 40;
        private double playerX;
        private double playerY;
        private final int speed = 4;

        // Player's current movement direction, used to pick the animation frame.
        private int facingDx;
        private int facingDy;

        private int levelNumber;
        private MazeCollision collision;
        private Image levelSprite;          // scaled to the window for drawing (PNG path)
        private final List<Wall> walls = new ArrayList<>(); // rectangle path (walls{n}.txt)
        private long startTimeMs;           // when the current (re)reveal started
        private long visibleDurationMs;     // current visibility window length
        private long lastPenaltyMs;         // when the most recent death penalty was applied
        private int livesRemaining = MAX_LIVES; // lives left this run (starts at MAX_LIVES)

        private PlayerAnimation playerAnim;
        private Image enemySpriteA;   // right-facing; Enemy.draw rotates it to heading
        private Image itemSprite;
        private Image spinnerSprite;
        private Image checkpointSprite;
        private Image checkpointActivatedSprite;
        private final List<Enemy> enemies = new ArrayList<>();
        private final List<Spinner> spinners = new ArrayList<>();
        private final List<Checkpoint> checkpoints = new ArrayList<>();
        private GoalItem goal;

        // Current spawn point: where the player is sent back to after hitting a
        // wall, enemy, or spinner. Starts at the maze start and moves to a
        // checkpoint once the player touches it.
        private double spawnX;
        private double spawnY;

        // Wall-clock instant (ms) until which a checkpoint peek keeps the maze
        // visible. 0 means no active peek; reset whenever a level is (re)loaded.
        private long checkpointRevealUntilMs;

        private final Set<Integer> pressedKeys = new HashSet<>();
        private final Timer timer;

        // Diagonal movement scales both axes by 1/sqrt(2) so diagonals aren't
        // faster than straight lines; hoisted out of movePlayer() (called ~60x/s).
        private static final double DIAGONAL_FACTOR = 1.0 / Math.sqrt(2.0);

        // Reused player bounding box: each per-frame collision check updates it
        // in place via setRect, avoiding a new Rectangle2D allocation four times
        // per frame (enemy, spinner, checkpoint, goal checks).
        private final Rectangle2D playerBounds = new Rectangle2D.Double();

        // HUD styling is constant, so build it once instead of per frame.
        private static final Font HUD_FONT = new Font("Monospaced", Font.BOLD, 24);
        private static final Font PENALTY_FONT = new Font("Monospaced", Font.BOLD, 20);
        private static final Color HUD_SHADOW = new Color(0, 0, 0, 160);
        private static final Color PENALTY_COLOR = new Color(255, 120, 120);
        // Penalty flash text is fixed, so format it once.
        private static final String PENALTY_TEXT =
                "+" + String.format("%.1f", DEATH_TIME_PENALTY_MS / 1000.0);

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
                    // Discrete debug/flow keys (not held for movement).
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_R:
                            // Restart the whole run from level 1 (and reset clock).
                            GameTimer.start();
                            livesRemaining = MAX_LIVES;
                            loadLevel(1);
                            return;
                        case KeyEvent.VK_N:
                            // Skip to the next level (wins on the final level).
                            advanceLevel();
                            return;
                        default:
                            break;
                    }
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
                itemSprite = ImageIO.read(new File("assets/item.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load item.png - " + e.getMessage());
            }
            if (itemSprite == null) {
                itemSprite = solidSquare(GoalItem.SIZE, GoalItem.SOFT_GREEN);
            }

            // Spinner placeholder (a thin bar). If the PNG is missing, Spinner.draw
            // falls back to drawing a rotated rectangle, so no forced square here.
            try {
                spinnerSprite = ImageIO.read(new File("assets/spinner.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load spinner.png - " + e.getMessage());
            }

            // Checkpoint sprites: untouched (checkpoint.png) and activated
            // (checkpoint_activated.png). Checkpoint.draw also has its own fallback,
            // so a missing PNG still shows a tile.
            try {
                checkpointSprite = ImageIO.read(new File("assets/checkpoint.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load checkpoint.png - " + e.getMessage());
            }
            try {
                checkpointActivatedSprite = ImageIO.read(new File("assets/checkpoint_activated.png"));
            } catch (IOException e) {
                System.out.println("Warning: Could not load checkpoint_activated.png - " + e.getMessage());
            }
        }

        /** Loads a level's maze, enemies, and goal item, and resets the player. */
        private void loadLevel(int level) {
            this.levelNumber = Math.max(1, Math.min(MAX_LEVEL, level));

            // Each level has its own configurable spawn point (loaded from
            // assets/starts{n}.txt, defaulting to the top-left corner). Checkpoints
            // re-arm on every load, so the spawn resets with each level.
            double[] levelStart = MazeCollision.loadStart(this.levelNumber, "assets");
            spawnX = levelStart[0];
            spawnY = levelStart[1];
            playerX = spawnX;
            playerY = spawnY;
            startTimeMs = System.currentTimeMillis();
            // Each fresh level (and each death) reveals the maze for the same
            // base window, so the visible time stays consistent.
            visibleDurationMs = LEVEL_VISIBLE_DURATION_MS;
            lastPenaltyMs = 0L; // no "+0.5" flash until an actual death
            checkpointRevealUntilMs = 0L; // no pending checkpoint peek on a fresh level

            // Prefer the code-driven walls file when it exists; fall back to the
            // PNG level sprite otherwise. Both paths produce the same kind of
            // alpha-based MazeCollision so the "invisible but solid" rule holds.
            walls.clear();
            levelSprite = null;
            if (Wall.hasLevelFile(this.levelNumber, "assets")) {
                walls.addAll(Wall.loadFromLevel(this.levelNumber, "assets"));
                collision = MazeCollision.fromWalls(
                        walls, WINDOW_WIDTH, WINDOW_HEIGHT, playerSize);
            } else {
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
            }

            enemies.clear();
            enemies.addAll(Enemy.loadFromLevel(this.levelNumber, "assets", 3.0));

            // Rotating hazards for this level (assets/spinners[number].txt).
            spinners.clear();
            spinners.addAll(Spinner.loadFromLevel(this.levelNumber, "assets"));

            // Checkpoints for this level (assets/checkpoints[number].txt).
            checkpoints.clear();
            checkpoints.addAll(Checkpoint.loadFromLevel(this.levelNumber, "assets"));

            // Goal position is editable per-level (assets/goals[number].txt),
            // defaulting to the bottom-right corner when no file is present.
            goal = GoalItem.loadFromLevel(this.levelNumber, "assets",
                    WINDOW_WIDTH, WINDOW_HEIGHT);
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
                moveX *= DIAGONAL_FACTOR;
                moveY *= DIAGONAL_FACTOR;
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
                revealMazeAfterDeath();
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
            playerBounds.setRect(playerX, playerY, playerSize, playerSize);
            double[] resolved = Enemy.resolvePlayerCollision(
                    playerBounds, enemies, spawnX, spawnY);
            if (resolved[0] != playerX || resolved[1] != playerY) {
                revealMazeAfterDeath();
            }
            playerX = resolved[0];
            playerY = resolved[1];
        }

        /**
         * If the player's bounding box overlaps any spinning bar, the player is
         * sent back to the start position.
         */
        private void checkSpinnerCollisions() {
            playerBounds.setRect(playerX, playerY, playerSize, playerSize);
            double[] resolved = Spinner.resolvePlayerCollision(
                    playerBounds, spinners, spawnX, spawnY);
            if (resolved[0] != playerX || resolved[1] != playerY) {
                revealMazeAfterDeath();
            }
            playerX = resolved[0];
            playerY = resolved[1];
        }

        /**
         * If the player overlaps an untouched checkpoint, that checkpoint's
         * position becomes the new spawn point for subsequent resets.
         */
        private void activateCheckpoints() {
            playerBounds.setRect(playerX, playerY, playerSize, playerSize);
            double[] spawn = Checkpoint.applySpawn(playerBounds, checkpoints, spawnX, spawnY);
            // A newly activated checkpoint moves the spawn point; that change is
            // our signal to peek the maze briefly (standing on an already-active
            // checkpoint re-activates it without moving the spawn, so it won't re-fire).
            if (spawn[0] != spawnX || spawn[1] != spawnY) {
                checkpointRevealUntilMs = System.currentTimeMillis() + CHECKPOINT_REVEAL_MS;
            }
            spawnX = spawn[0];
            spawnY = spawn[1];
        }

        /** If the player touches the goal item, advance to the next level. */
        private void checkGoalPickup() {
            playerBounds.setRect(playerX, playerY, playerSize, playerSize);
            if (GoalItem.collects(playerBounds, goal)) {
                advanceLevel();
            }
        }

        /** True while the level sprite should still be drawn on screen. */
        private boolean isLevelVisible() {
            long now = System.currentTimeMillis();
            // Visible during the base window OR a brief checkpoint peek.
            return (now - startTimeMs < visibleDurationMs) || (now < checkpointRevealUntilMs);
        }

        /**
         * Called whenever the player dies (wall, enemy, or spinner reset): briefly
         * re-shows the maze for the short death-reveal window so the player can
         * re-orient from the spawn, without a long wall flash.
         */
        private void revealMazeAfterDeath() {
            livesRemaining--;
            visibleDurationMs = DEATH_REVEAL_MS;
            startTimeMs = System.currentTimeMillis();
            // Add 0.5s to the running game clock and flash the "+0.5" indicator.
            GameTimer.addPenalty(DEATH_TIME_PENALTY_MS);
            lastPenaltyMs = System.currentTimeMillis();

            // Out of lives: end the run with a loss.
            if (livesRemaining <= 0) {
                GameTimer.stop();
                timer.stop();
                dispose();
                new LoseScreen().showLose();
            }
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
            // Single system-clock read per frame instead of one per visibility test.
            final boolean visible = isLevelVisible();
            // Rectangle-wall path: paint the walls directly, only while visible.
            if (visible && !walls.isEmpty()) {
                Wall.drawAll(g, walls, Wall.DRAW_COLOR);
            }
            // PNG path: draw the pre-scaled level sprite while visible.
            if (visible && levelSprite != null) {
                g.drawImage(levelSprite, 0, 0, getWidth(), getHeight(), this);
            }
            for (Checkpoint checkpoint : checkpoints) {
                checkpoint.draw(g, checkpointSprite, checkpointActivatedSprite);
            }
            if (goal != null) {
                goal.draw(g, itemSprite);
            }
            for (Spinner spinner : spinners) {
                spinner.draw(g, spinnerSprite);
            }
            for (Enemy enemy : enemies) {
                // enemy_a faces right; Enemy.draw rotates it to the travel heading,
                // so a single skin works for horizontal, vertical, and diagonal patrols.
                enemy.draw(g, enemySpriteA);
            }
            playerAnim.draw(g, facingDx, facingDy, (int) playerX, (int) playerY);

            // Running timer overlay (top-middle), ticking every frame until the
            // player wins (it keeps counting across level transitions).
            drawTimer(g);

            // Lives counter overlay (top-right), same styling as the timer.
            drawLivesCount(g);
        }

        /** Draws the lives count in the top-right corner, styled like the timer. */
        private void drawLivesCount(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setFont(HUD_FONT);
            String text = "LIVES  " + livesRemaining + "/" + MAX_LIVES;
            FontMetrics fm = g2.getFontMetrics();
            int textWidth = fm.stringWidth(text);
            // Right-align near the top edge, mirroring the timer's vertical placement.
            int tx = getWidth() - textWidth - 12;
            int ty = 12 + fm.getAscent();
            // Subtle shadow for readability over any background.
            g2.setColor(HUD_SHADOW);
            g2.fillRect(tx - 6, ty - fm.getAscent() - 4,
                    textWidth + 12, fm.getHeight() + 4);
            g2.setColor(Color.WHITE);
            g2.drawString(text, tx, ty);
            g2.dispose();
        }

        private void drawTimer(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setFont(HUD_FONT);
            String text = "TIME  " + GameTimer.formattedElapsed();
            FontMetrics fm = g2.getFontMetrics();
            int textWidth = fm.stringWidth(text);
            // Center horizontally, near the top edge.
            int tx = (getWidth() - textWidth) / 2;
            int ty = 12 + fm.getAscent();
            // Subtle shadow for readability over any background.
            g2.setColor(HUD_SHADOW);
            g2.fillRect(tx - 6, ty - fm.getAscent() - 4,
                    textWidth + 12, fm.getHeight() + 4);
            g2.setColor(Color.WHITE);
            g2.drawString(text, tx, ty);

            // Blink a "+0.5" flash next to the timer for a moment after each death.
            long sincePenalty = System.currentTimeMillis() - lastPenaltyMs;
            if (sincePenalty < PENALTY_FLASH_MS) {
                boolean on = (sincePenalty / 150L) % 2L == 0L;
                if (on) {
                    g2.setFont(PENALTY_FONT);
                    FontMetrics pfm = g2.getFontMetrics();
                    final String bonus = PENALTY_TEXT;
                    int bonusX = tx + textWidth + 12;
                    int bonusY = ty - (fm.getHeight() - pfm.getHeight()) / 2;
                    g2.setColor(HUD_SHADOW);
                    g2.fillRect(bonusX - 4, bonusY - pfm.getAscent() - 2,
                            pfm.stringWidth(bonus) + 8, pfm.getHeight() + 2);
                    g2.setColor(PENALTY_COLOR);
                    g2.drawString(bonus, bonusX, bonusY);
                }
            }
            g2.dispose();
        }
    }
}
