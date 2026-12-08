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

    private JLabel titleLabel;
    private JButton menuButton;

    public EndScreen() {
        setTitle("You Win!");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        setLayout(new GridLayout(2, 1));

        // Top half - title (editable placeholder at assets/end_title.png).
        JPanel topPanel = new JPanel();
        topPanel.setBackground(new Color(30, 30, 46));
        topPanel.setLayout(new GridBagLayout());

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
        topPanel.add(titleLabel);
        add(topPanel);

        // Bottom half - return-to-menu button (editable placeholder at
        // assets/menu_button.png), styled like the play button.
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(30, 30, 46));
        bottomPanel.setLayout(new GridBagLayout());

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

        bottomPanel.add(menuButton);
        add(bottomPanel);
    }

    public void showEnd() {
        SwingUtilities.invokeLater(() -> setVisible(true));
    }
}
