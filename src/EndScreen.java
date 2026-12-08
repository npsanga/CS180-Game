import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Simple end screen shown after the player completes the final level.
 * Mirrors the menu's two-panel layout: a (PNG-based) title on top and a
 * (PNG-based) button below that returns to the main menu.
 */
public class EndScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    // How long the win screen stays up before the high-score prompt appears,
    // giving the player time to release the movement keys from the final level.
    private static final int HIGH_SCORE_PROMPT_DELAY_MS = 1200;

    private JLabel titleLabel;
    private JButton menuButton;
    private JButton highScoresButton;

    public EndScreen() {
        setTitle("You Win!");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        setLayout(new GridLayout(2, 1));

        // Top half - title (editable placeholder at assets/end_title.png) plus
        // the final elapsed time from the running clock.
        JPanel topPanel = new JPanel();
        topPanel.setBackground(new Color(30, 30, 46));
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        titleLabel = new JLabel();
        try {
            BufferedImage titleImg = ImageIO.read(new File("assets/end_title.png"));
            titleLabel.setIcon(new ImageIcon(titleImg));
        } catch (IOException e) {
            System.out.println("Warning: Could not load end_title.png - " + e.getMessage());
            titleLabel.setText("YOU WIN!");
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setFont(new Font("Arial", Font.BOLD, 64));
        }
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        JLabel timeLabel = new JLabel("TIME  " + GameTimer.formattedElapsed());
        timeLabel.setForeground(Color.WHITE);
        timeLabel.setFont(new Font("Monospaced", Font.BOLD, 28));
        timeLabel.setAlignmentX(CENTER_ALIGNMENT);
        timeLabel.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        topPanel.add(timeLabel);
        add(topPanel);

        // Bottom half - two buttons: view high scores and return to menu, both
        // editable PNG placeholders styled like the play button.
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(30, 30, 46));
        bottomPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 24, 0));

        highScoresButton = new JButton();
        highScoresButton.setBorderPainted(false);
        highScoresButton.setContentAreaFilled(false);
        highScoresButton.setFocusPainted(false);
        highScoresButton.setOpaque(false);
        highScoresButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        try {
            BufferedImage hsImg = ImageIO.read(new File("assets/highscores_button.png"));
            highScoresButton.setIcon(new ImageIcon(hsImg));
        } catch (IOException e) {
            System.out.println("Warning: Could not load highscores_button.png - " + e.getMessage());
            highScoresButton.setText("View High Scores");
            highScoresButton.setForeground(Color.WHITE);
            highScoresButton.setFont(new Font("Arial", Font.BOLD, 24));
        }

        highScoresButton.addActionListener(e -> {
            // Hide (do not dispose) so returning from the scores screen does not
            // re-run the win-screen setup or re-record the score.
            setVisible(false);
            new HighScoresScreen(this).showScores();
        });

        menuButton = new JButton();
        menuButton.setBorderPainted(false);
        menuButton.setContentAreaFilled(false);
        menuButton.setFocusPainted(false);
        menuButton.setOpaque(false);
        menuButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        try {
            BufferedImage btnImg = ImageIO.read(new File("assets/menu_button.png"));
            menuButton.setIcon(new ImageIcon(btnImg));
        } catch (IOException e) {
            System.out.println("Warning: Could not load menu_button.png - " + e.getMessage());
            menuButton.setText("Back to Menu");
            menuButton.setForeground(Color.WHITE);
            menuButton.setFont(new Font("Arial", Font.BOLD, 28));
        }

        menuButton.addActionListener(e -> {
            dispose();
            MenuScreen menu = new MenuScreen();
            menu.showMenu();
        });

        bottomPanel.add(highScoresButton);
        bottomPanel.add(menuButton);
        add(bottomPanel);
    }

    public void showEnd() {
        SwingUtilities.invokeLater(() -> {
            setVisible(true);
            // Wait a moment before prompting so the player has released the
            // movement keys from the final goal pickup before the dialog appears.
            Timer promptDelay = new Timer(HIGH_SCORE_PROMPT_DELAY_MS, e -> {
                ((Timer) e.getSource()).stop();
                recordScoreIfQualifying();
            });
            promptDelay.setRepeats(false);
            promptDelay.start();
        });
    }

    /**
     * If the frozen win time would rank in the top 10, prompt the player for a
     * username and add it to the high-score table. No leaderboard display is
     * shown yet (that comes later); this just records the qualifying score.
     */
    private void recordScoreIfQualifying() {
        long timeMs = GameTimer.elapsedMs();
        if (!HighScoreTable.qualifies(timeMs)) {
            return;
        }
        String name = JOptionPane.showInputDialog(
                this,
                "New top-10 time! Enter your name:",
                "High Score",
                JOptionPane.PLAIN_MESSAGE);
        if (name == null) {
            return; // Cancelled.
        }
        name = name.trim();
        if (name.isEmpty()) {
            name = "Anonymous";
        }
        HighScoreTable.add(name, timeMs);
    }
}
