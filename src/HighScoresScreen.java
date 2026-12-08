import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Screen that displays the top-10 high scores (fastest times first). Reached
 * from the win screen's "View High Scores" button. A back-arrow button in the
 * top-left returns to the win screen without recreating it, so the player's
 * score is only recorded once.
 */
public class HighScoresScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    /** The win screen to return to when the back arrow is pressed. */
    private final EndScreen parent;

    public HighScoresScreen(EndScreen parent) {
        this.parent = parent;

        setTitle("High Scores");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(new Color(30, 30, 46));
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);
        add(buildScoreList(), BorderLayout.CENTER);
    }

    /** Top bar: back-arrow button (left) and the screen title (center). */
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(30, 30, 46));
        header.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));

        JButton backButton = new JButton();
        backButton.setBorderPainted(false);
        backButton.setContentAreaFilled(false);
        backButton.setFocusPainted(false);
        backButton.setOpaque(false);
        backButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        try {
            BufferedImage arrow = ImageIO.read(new File("assets/back_arrow.png"));
            backButton.setIcon(new ImageIcon(arrow));
        } catch (IOException e) {
            System.out.println("Warning: Could not load back_arrow.png - " + e.getMessage());
            backButton.setText("<");
            backButton.setForeground(Color.WHITE);
            backButton.setFont(new Font("Arial", Font.BOLD, 32));
        }
        backButton.addActionListener(e -> {
            dispose();
            if (parent != null) {
                parent.setVisible(true);
            }
        });
        header.add(backButton, BorderLayout.WEST);

        JLabel title = new JLabel("HIGH SCORES", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Arial", Font.BOLD, 40));
        header.add(title, BorderLayout.CENTER);

        return header;
    }

    /** The ranked list of scores, fastest first. */
    private JComponent buildScoreList() {
        JPanel list = new JPanel();
        list.setBackground(new Color(30, 30, 46));
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBorder(BorderFactory.createEmptyBorder(16, 120, 16, 120));

        List<HighScoreTable.Score> scores = HighScoreTable.getScores();
        if (scores.isEmpty()) {
            JLabel empty = new JLabel("No scores yet");
            styleRow(empty, new Color(200, 200, 200));
            list.add(empty);
            return list;
        }

        int rank = 1;
        for (HighScoreTable.Score score : scores) {
            String line = String.format("%2d.  %-16s %s",
                    rank, score.name, GameTimer.format(score.timeMs));
            JLabel row = new JLabel(line);
            styleRow(row, rank <= 3 ? new Color(255, 210, 90) : Color.WHITE);
            list.add(row);
            list.add(Box.createVerticalStrut(8));
            rank++;
        }
        return list;
    }

    private void styleRow(JLabel label, Color color) {
        label.setForeground(color);
        label.setFont(new Font("Monospaced", Font.BOLD, 22));
        label.setAlignmentX(CENTER_ALIGNMENT);
    }

    public void showScores() {
        SwingUtilities.invokeLater(() -> setVisible(true));
    }
}
