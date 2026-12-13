import javax.swing.*;
import java.awt.*;

/**
 * Reusable title text with a simple 3D effect: a single darker copy of the same
 * text is painted straight below the main text. Shared between the menu and the
 * end screen so both use the exact same title "tactic".
 *
 * <p>The default colors are tuned for a light background (soft grey text with a
 * slightly darker grey shadow). Pass explicit colors to read well on darker
 * backgrounds.
 */
public class ShadowedTitle extends JComponent {

    private static final Font FONT = new Font("Arial", Font.BOLD, 72);
    private static final int SHADOW_OFFSET = 5; // straight-down px

    private final String text;
    private final Color foreground;
    private final Color shadow;

    /** Uses the default light-background palette. */
    public ShadowedTitle(String text) {
        this(text, new Color(220, 220, 220), new Color(200, 200, 200));
    }

    public ShadowedTitle(String text, Color foreground, Color shadow) {
        this.text = text;
        this.foreground = foreground;
        this.shadow = shadow;
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(FONT);
        return new Dimension(fm.stringWidth(text), fm.getHeight() + SHADOW_OFFSET);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(FONT);

        FontMetrics fm = g2.getFontMetrics();
        int ascent = fm.getAscent();
        // Center the text horizontally within this component's width.
        int x = (getWidth() - fm.stringWidth(text)) / 2;

        // Single shadow painted straight down, behind the main text.
        g2.setColor(shadow);
        g2.drawString(text, x, ascent + SHADOW_OFFSET);
        // Foreground text on top.
        g2.setColor(foreground);
        g2.drawString(text, x, ascent);

        g2.dispose();
    }
}
