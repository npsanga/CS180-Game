import javax.swing.*;
import java.awt.*;

/**
 * Simple end screen shown after the player completes the final level.
 * Mirrors the menu's two-panel layout: a shadowed "You Win!" title on top and
 * text buttons below, both styled like the menu's Play button.
 */
public class EndScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    // How long the win screen stays up before the high-score prompt appears,
    // giving the player time to release the movement keys from the final level.
    private static final int HIGH_SCORE_PROMPT_DELAY_MS = 1200;

    private JComponent titleLabel;
    private JButton menuButton;
    private JButton highScoresButton;

    public EndScreen() {
        setTitle("You Win!");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        setLayout(new GridLayout(2, 1));

        // Top half - "You Win!" title (same shadowed-text tactic as the menu)
        // plus the final elapsed time from the running clock.
        JPanel topPanel = new JPanel();
        topPanel.setBackground(Color.WHITE);
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        titleLabel = new ShadowedTitle("You Win!");
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        // Render the elapsed time with the same shadowed-text style as the title.
        JComponent timeLabel = new ShadowedTitle("TIME  " + GameTimer.formattedElapsed());
        timeLabel.setAlignmentX(CENTER_ALIGNMENT);
        topPanel.add(timeLabel);
        add(topPanel);

        // Bottom half - two text buttons styled like the menu's Play button.
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 24, 0));

        highScoresButton = new JButton("View High Scores");
        styleLikePlayButton(highScoresButton);
        highScoresButton.addActionListener(e -> {
            // Hide (do not dispose) so returning from the scores screen does not
            // re-run the win-screen setup or re-record the score.
            setVisible(false);
            new HighScoresScreen(this).showScores();
        });

        menuButton = new JButton("Back to Menu");
        styleLikePlayButton(menuButton);
        menuButton.addActionListener(e -> {
            dispose();
            MenuScreen menu = new MenuScreen();
            menu.showMenu();
        });

        // Make both buttons the same size (match to the larger preferred size).
        Dimension hsSize = highScoresButton.getPreferredSize();
        Dimension mbSize = menuButton.getPreferredSize();
        int sharedWidth = Math.max(hsSize.width, mbSize.width);
        int sharedHeight = Math.max(hsSize.height, mbSize.height);
        Dimension equal = new Dimension(sharedWidth, sharedHeight);
        highScoresButton.setPreferredSize(equal);
        menuButton.setPreferredSize(equal);

        bottomPanel.add(highScoresButton);
        bottomPanel.add(menuButton);
        add(bottomPanel);
    }

    /**
     * Applies the same look as the menu's Play button: soft grey text on a light
     * background, bold Arial, no focus ring, hand cursor, generous padding.
     */
    private static void styleLikePlayButton(JButton button) {
        button.setForeground(new Color(220, 220, 220));
        button.setBackground(new Color(230, 230, 230));
        button.setFont(new Font("Arial", Font.BOLD, 40));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(18, 48, 18, 48));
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
