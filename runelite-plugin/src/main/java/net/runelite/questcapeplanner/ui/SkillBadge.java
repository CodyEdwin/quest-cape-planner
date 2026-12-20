package net.runelite.questcapeplanner.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Circular skill badge with a 2-3 character abbreviation or Nerd glyph. */
public final class SkillBadge extends JComponent {
    private final String text;
    private final Color background;
    private final Color foreground;
    private final int size;
    private final float fontSize;

    public SkillBadge(String text, Color background, int size) {
        this(text, background, Palette.WHITE, size, defaultFontSize(size));
    }

    public SkillBadge(String text, Color background, Color foreground, int size, float fontSize) {
        this.text = text;
        this.background = background;
        this.foreground = foreground;
        this.size = size;
        this.fontSize = fontSize;
        setOpaque(false);
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    private static float defaultFontSize(int size) {
        if (size <= 30) {
            return 9.0f;
        }
        if (size <= 36) {
            return 10.0f;
        }
        return 11.0f;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(background);
        g2.fillOval(0, 0, size - 1, size - 1);
        Font font = QuestFonts.bold(fontSize);
        g2.setFont(font);
        g2.setColor(foreground);
        FontMetrics fm = g2.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        int x = Math.max(0, (size - textWidth) / 2);
        int y = (size - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, x, y);
        g2.dispose();
    }
}
