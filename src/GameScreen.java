import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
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

        private final int playerSize = 40;
        private double playerX;
        private double playerY;
        private final int speed = 4;

        private Image playerSprite;
        private final Set<Integer> pressedKeys = new HashSet<>();
        private final Timer timer;

        GamePanel() {
            setBackground(Color.WHITE);
            setFocusable(true);

            playerX = (WINDOW_WIDTH - playerSize) / 2.0;
            playerY = (WINDOW_HEIGHT - playerSize) / 2.0;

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
            repaint();
        }

        private void movePlayer() {
            if (pressedKeys.contains(KeyEvent.VK_UP)) playerY -= speed;
            if (pressedKeys.contains(KeyEvent.VK_DOWN)) playerY += speed;
            if (pressedKeys.contains(KeyEvent.VK_LEFT)) playerX -= speed;
            if (pressedKeys.contains(KeyEvent.VK_RIGHT)) playerX += speed;

            // Keep the player inside the window bounds.
            if (playerX < 0) playerX = 0;
            if (playerY < 0) playerY = 0;
            if (playerX > getWidth() - playerSize) playerX = getWidth() - playerSize;
            if (playerY > getHeight() - playerSize) playerY = getHeight() - playerSize;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.drawImage(playerSprite, (int) playerX, (int) playerY,
                    playerSize, playerSize, this);
        }
    }
}
