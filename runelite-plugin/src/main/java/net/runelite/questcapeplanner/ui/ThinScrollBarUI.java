package net.runelite.questcapeplanner.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Thin rounded scrollbar for the dark planner sidebar. */
public final class ThinScrollBarUI extends BasicScrollBarUI {
    private static final int WIDTH = 10;

    public static void install(javax.swing.JScrollBar bar) {
        bar.setUI(new ThinScrollBarUI());
        bar.setPreferredSize(new Dimension(WIDTH, 40));
        bar.setUnitIncrement(24);
        bar.setBlockIncrement(140);
        bar.setOpaque(false);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return zeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return zeroButton();
    }

    private static JButton zeroButton() {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        button.setMinimumSize(new Dimension(0, 0));
        button.setMaximumSize(new Dimension(0, 0));
        return button;
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return new Dimension(WIDTH, 40);
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
        g.setColor(Palette.BG);
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
        if (r.isEmpty() || !c.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isThumbRollover() ? Palette.SCROLL_THUMB_HOVER : Palette.SCROLL_THUMB);
        int w = Math.max(4, r.width - 4);
        int h = Math.max(8, r.height - 4);
        g2.fillRoundRect(r.x + 2, r.y + 2, w, h, 6, 6);
        g2.dispose();
    }
}
