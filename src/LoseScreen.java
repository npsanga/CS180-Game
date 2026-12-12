import javax.swing.*;
import java.awt.*;

/**
 * Shown when the player exceeds the maximum number of deaths. Mirrors the win
 * screen's layout: a shadowed "You Lose!" title on a white background with two
 * equally-sized buttons (Retry and Back to Menu) styled like the menu's Play
 * button.
 */
public class LoseScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    private JComponent titleLabel;
    private JButton retryButton;
    private JButton menuButton;

    public LoseScreen() {
        setTitle("You Lose");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        setLayout(new GridLayout(2, 1));

        // Top half - "You Lose!" title (same shadowed-text tactic as the menu).
        JPanel topPanel = new JPanel();
        topPanel.setBackground(Color.WHITE);
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        titleLabel = new ShadowedTitle("You Lose!",
                new Color(220, 50, 50), new Color(150, 20, 20));
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        JComponent livesLabel = new ShadowedTitle(
                "LIVES  0/" + GameScreen.MAX_LIVES,
                new Color(220, 50, 50), new Color(150, 20, 20));
        livesLabel.setAlignmentX(CENTER_ALIGNMENT);
        topPanel.add(livesLabel);
        add(topPanel);

        // Bottom half - two text buttons styled like the menu's Play button.
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 24, 0));

        retryButton = new JButton("Retry");
        styleLikePlayButton(retryButton);
        retryButton.addActionListener(e -> {
            dispose();
            GameTimer.start();
            GameScreen gameScreen = new GameScreen();
            gameScreen.showGame();
        });

        menuButton = new JButton("Back to Menu");
        styleLikePlayButton(menuButton);
        menuButton.addActionListener(e -> {
            dispose();
            MenuScreen menu = new MenuScreen();
            menu.showMenu();
        });

        // Make both buttons the same size (match to the larger preferred size).
        Dimension retrySize = retryButton.getPreferredSize();
        Dimension menuSize = menuButton.getPreferredSize();
        int sharedWidth = Math.max(retrySize.width, menuSize.width);
        int sharedHeight = Math.max(retrySize.height, menuSize.height);
        Dimension equal = new Dimension(sharedWidth, sharedHeight);
        retryButton.setPreferredSize(equal);
        menuButton.setPreferredSize(equal);

        bottomPanel.add(retryButton);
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

    public void showLose() {
        SwingUtilities.invokeLater(() -> setVisible(true));
    }
}
