import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Simple instructions screen reachable from the main menu. Shows the control
 * scheme and a back arrow (assets/back_arrow.png) that returns to the menu
 * without recreating it.
 */
public class InstructionsScreen extends JFrame {

    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    /** The menu to return to when the back arrow is pressed. */
    private final MenuScreen parent;

    public InstructionsScreen(MenuScreen parent) {
        this.parent = parent;

        setTitle("Instructions");
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(Color.WHITE);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
    }

    /** Top bar: back-arrow button (left) and the screen title (center). */
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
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
            backButton.setForeground(new Color(30, 30, 46));
            backButton.setFont(new Font("Arial", Font.BOLD, 32));
        }
        backButton.addActionListener(e -> {
            dispose();
            if (parent != null) {
                parent.setVisible(true);
            }
        });
        header.add(backButton, BorderLayout.WEST);

        JLabel title = new JLabel("HOW TO PLAY", SwingConstants.CENTER);
        title.setForeground(new Color(30, 30, 46));
        title.setFont(new Font("Arial", Font.BOLD, 40));
        header.add(title, BorderLayout.CENTER);

        return header;
    }

    /** The control instructions and legend. */
    private JComponent buildBody() {
        JPanel body = new JPanel();
        body.setBackground(Color.WHITE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(24, 40, 18, 40));

        body.add(row("Move with  WASD  or the  Arrow Keys"));
        body.add(Box.createVerticalStrut(14));
        body.add(row("Reach the green goal to clear a level"));
        body.add(Box.createVerticalStrut(14));
        body.add(row("Avoid walls, patrolling enemies, and spinning bars"));
        body.add(Box.createVerticalStrut(14));
        body.add(row("Touch checkpoints to save your progress"));
        body.add(Box.createVerticalStrut(14));
        body.add(row("Press  \"N\"  to advance to the next level"));
        body.add(Box.createVerticalStrut(14));
        body.add(row("Press  \"R\"  to restart the run"));

        // --- Legend section ---
        body.add(Box.createVerticalStrut(32));

        body.add(legendRow("Avoid:", "enemy_a.png", "spinner.png"));
        body.add(Box.createVerticalStrut(16));
        body.add(legendRow("Checkpoints:", "checkpoint.png", "checkpoint_activated.png"));
        body.add(Box.createVerticalStrut(16));
        body.add(legendRow("Goal:", "item.png"));

        return body;
    }

    /**
     * Builds a horizontal row: bold label text followed by one or more
     * icon images loaded from assets/.
     */
    private JComponent legendRow(String labelText, String... imageFiles) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        row.setBackground(Color.WHITE);
        row.setAlignmentX(CENTER_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setForeground(new Color(30, 30, 46));
        label.setFont(new Font("Monospaced", Font.BOLD, 20));
        row.add(label);

        for (String file : imageFiles) {
            JLabel icon = new JLabel();
            icon.setAlignmentY(CENTER_ALIGNMENT);
            try {
                BufferedImage img = ImageIO.read(new File("assets/" + file));
                int sw;
                int sh;
                if (img.getWidth() > img.getHeight() * 2) {
                    // Elongated rod (e.g. the spinner): render as a legible bar
                    // instead of aspect-fitting, which would leave a thin sliver.
                    sw = 96;
                    sh = 18;
                } else {
                    // Square-ish icon: fit inside a 48x48 box, preserving aspect.
                    final int box = 48;
                    double ratio = Math.min((double) box / img.getWidth(),
                                            (double) box / img.getHeight());
                    sw = Math.max(1, (int) Math.round(img.getWidth() * ratio));
                    sh = Math.max(1, (int) Math.round(img.getHeight() * ratio));
                }
                Image scaled = img.getScaledInstance(sw, sh, Image.SCALE_SMOOTH);
                icon.setIcon(new ImageIcon(scaled));
            } catch (IOException e) {
                System.out.println("Warning: Could not load " + file + " for instructions - " + e.getMessage());
                icon.setText("[" + file + "]");
                icon.setForeground(new Color(180, 60, 60));
                icon.setFont(new Font("Monospaced", Font.PLAIN, 14));
            }
            row.add(icon);
        }

        return row;
    }

    /** Builds a single centered instruction line. */
    private JLabel row(String text) {
        JLabel label = new JLabel(text);
        styleRow(label);
        return label;
    }

    private void styleRow(JLabel label) {
        label.setForeground(new Color(30, 30, 46));
        label.setFont(new Font("Monospaced", Font.BOLD, 22));
        label.setAlignmentX(CENTER_ALIGNMENT);
    }

    public void showInstructions() {
        SwingUtilities.invokeLater(() -> setVisible(true));
    }
}
