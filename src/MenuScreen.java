import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class MenuScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    private JLabel titleLabel;
    private JButton playButton;

    public MenuScreen() {
        setTitle("Game Menu");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        setLayout(new GridLayout(2, 1));

        // Top half - Title
        JPanel topPanel = new JPanel();
        topPanel.setBackground(new Color(30, 30, 46));
        topPanel.setLayout(new GridBagLayout());

        titleLabel = new JLabel();
        try {
            BufferedImage titleImg = ImageIO.read(new File("assets/title.png"));
            titleLabel.setIcon(new ImageIcon(titleImg));
        } catch (IOException e) {
            System.out.println("Warning: Could not load title.png - " + e.getMessage());
            titleLabel.setText("GAME TITLE");
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setFont(new Font("Arial", Font.BOLD, 48));
        }

        topPanel.add(titleLabel);
        add(topPanel);

        // Bottom half - Play Button
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(30, 30, 46));
        bottomPanel.setLayout(new GridBagLayout());

        playButton = new JButton();
        playButton.setBorderPainted(false);
        playButton.setContentAreaFilled(false);
        playButton.setFocusPainted(false);
        playButton.setOpaque(false);
        playButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        try {
            BufferedImage playImg = ImageIO.read(new File("assets/play_button.png"));
            playButton.setIcon(new ImageIcon(playImg));
        } catch (IOException e) {
            System.out.println("Warning: Could not load play_button.png - " + e.getMessage());
            playButton.setText("PLAY");
            playButton.setForeground(Color.WHITE);
            playButton.setFont(new Font("Arial", Font.BOLD, 28));
        }

        playButton.addActionListener(e -> {
            dispose();
            // Start the running clock when the player presses Play; it keeps
            // ticking across levels until the player wins.
            GameTimer.start();
            GameScreen gameScreen = new GameScreen();
            gameScreen.showGame();
        });

        bottomPanel.add(playButton);
        add(bottomPanel);
    }

    public void showMenu() {
        SwingUtilities.invokeLater(() -> setVisible(true));
    }
}
