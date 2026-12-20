package net.runelite.questcapeplanner.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Custom rounded checkbox icon matching the gold/teal theme. */
public final class CheckIcon implements Icon {
    public static final int SIZE = 16;

    private final boolean checked;
    private final boolean hover;

    public CheckIcon(boolean checked, boolean hover) {
        this.checked = checked;
        this.hover = hover;
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = SIZE - 1;
        if (checked) {
            g2.setColor(hover ? Palette.GOLD_BRIGHT : Palette.GOLD);
            g2.fillRoundRect(x, y, s, s, 5, 5);
            g2.setColor(Palette.ON_GOLD);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 3, y + 8, x + 6, y + 11);
            g2.drawLine(x + 6, y + 11, x + 12, y + 4);
        } else {
            g2.setColor(hover ? Palette.ROW_HOVER : Palette.ELEVATED);
            g2.fillRoundRect(x, y, s, s, 5, 5);
            g2.setColor(hover ? Palette.TEXT2 : Palette.TEXT3);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(x, y, s, s, 5, 5);
        }
        g2.dispose();
    }
}
