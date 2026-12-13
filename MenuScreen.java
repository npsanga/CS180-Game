import javax.swing.*;
import java.awt.*;

public class MenuScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    private JComponent titleLabel;
    private JButton playButton;
    private JButton instructionsButton;

    public MenuScreen() {
        setTitle("Game Menu");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        setLayout(new GridLayout(2, 1));

        // Top half - Title (text placeholder).
        JPanel topPanel = new JPanel();
        topPanel.setBackground(Color.WHITE);
        topPanel.setLayout(new GridBagLayout());

        titleLabel = new ShadowedTitle("Invisible Maze");

        topPanel.add(titleLabel);
        add(topPanel);

        // Bottom half - Play and Instructions buttons, styled the same and sized
        // identically so they line up as a matching pair.
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 24, 0));

        playButton = new JButton("Play");
        styleMenuButton(playButton);
        playButton.addActionListener(e -> {
            dispose();
            // Start the running clock when the player presses Play; it keeps
            // ticking across levels until the player wins.
            GameTimer.start();
            GameScreen gameScreen = new GameScreen();
            gameScreen.showGame();
        });

        instructionsButton = new JButton("Instructions");
        styleMenuButton(instructionsButton);
        instructionsButton.addActionListener(e -> {
            setVisible(false);
            new InstructionsScreen(this).showInstructions();
        });

        // Make both buttons the same size (match to the larger preferred size).
        Dimension playSize = playButton.getPreferredSize();
        Dimension instrSize = instructionsButton.getPreferredSize();
        Dimension equal = new Dimension(
                Math.max(playSize.width, instrSize.width),
                Math.max(playSize.height, instrSize.height));
        playButton.setPreferredSize(equal);
        instructionsButton.setPreferredSize(equal);

        bottomPanel.add(playButton);
        bottomPanel.add(instructionsButton);
        add(bottomPanel);
    }

    /**
     * Shared look for the menu's buttons: soft grey text on a light background,
     * bold Arial, no focus ring, hand cursor, generous padding.
     */
    private static void styleMenuButton(JButton button) {
        button.setForeground(new Color(220, 220, 220));
        button.setBackground(new Color(230, 230, 230));
        button.setFont(new Font("Arial", Font.BOLD, 40));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(18, 48, 18, 48));
    }

    public void showMenu() {
        SwingUtilities.invokeLater(() -> setVisible(true));
    }
}
